package io.nexusclone.controls

import android.content.Context
import android.graphics.Bitmap
import io.nexusclone.display.LiveDisplayManager
import io.nexusclone.engine.CloneEngineManager
import io.nexusclone.engine.SystemTelemetry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.InputStreamReader
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder

/**
 * Lightweight built-in LAN HTTP server ("Control from your browser").
 * Lets the user view live JPEG frames, tap previews, and Start/Restart/Stop clones
 * from any PC or phone browser on the same Wi-Fi network.
 */
object RemoteControlServer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null

    private val _runningUrl = MutableStateFlow<String?>(null)
    val runningUrl: StateFlow<String?> = _runningUrl.asStateFlow()

    fun start(context: Context, port: Int = 8765): Result<String> {
        stop()
        val appCtx = context.applicationContext
        return runCatching {
            val sock = ServerSocket(port)
            serverSocket = sock
            val ip = getLanIpAddress() ?: "127.0.0.1"
            val url = "http://$ip:$port"
            _runningUrl.value = url

            acceptJob = scope.launch {
                while (isActive && !sock.isClosed) {
                    val client = runCatching { sock.accept() }.getOrNull() ?: break
                    launch { handleClient(appCtx, client) }
                }
            }
            url
        }
    }

    fun stop() {
        acceptJob?.cancel()
        acceptJob = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        _runningUrl.value = null
    }

    private suspend fun handleClient(context: Context, socket: Socket) {
        socket.use { s ->
            s.soTimeout = 5000
            val reader = BufferedReader(InputStreamReader(s.getInputStream()))
            val reqLine = reader.readLine() ?: return
            val parts = reqLine.split(" ")
            if (parts.size < 2) return
            val rawPath = parts[1]
            val qIdx = rawPath.indexOf('?')
            val path = if (qIdx >= 0) rawPath.substring(0, qIdx) else rawPath
            val query = if (qIdx >= 0) parseQuery(rawPath.substring(qIdx + 1)) else emptyMap()

            // Drain remaining request headers
            while (true) {
                val h = reader.readLine() ?: break
                if (h.isEmpty()) break
            }

            val out = s.getOutputStream()
            when (path) {
                "/" -> writeResponse(out, "200 OK", "text/html; charset=utf-8", DASHBOARD_HTML.toByteArray())
                "/api/status" -> {
                    val tel = SystemTelemetry.sample(context)
                    val clones = CloneEngineManager.getClonedInstances(context)
                    val sessions = LiveDisplayManager.sessions.value
                    val arr = JSONArray()
                    clones.forEach { c ->
                        val live = sessions[c.instanceKey]
                        arr.put(JSONObject().apply {
                            put("key", c.instanceKey)
                            put("label", c.displayLabel)
                            put("running", live != null)
                            put("status", live?.instanceStatus?.label ?: "Stopped")
                            put("ramMb", live?.memoryMb ?: 0)
                            put("displayId", live?.displayId ?: -1)
                        })
                    }
                    val json = JSONObject().apply {
                        put("cpu", tel.cpuPercent)
                        put("ram", tel.ramPercent)
                        put("usedGb", String.format("%.1f", tel.usedRamGb))
                        put("totalGb", String.format("%.1f", tel.totalRamGb))
                        put("online", sessions.size)
                        put("total", clones.size)
                        put("instances", arr)
                    }.toString()
                    writeResponse(out, "200 OK", "application/json", json.toByteArray())
                }
                "/frame" -> {
                    val key = query["key"].orEmpty()
                    val bmp = LiveDisplayManager.sessions.value[key]?.lastFrame
                    if (bmp != null && !bmp.isRecycled) {
                        val baos = ByteArrayOutputStream()
                        bmp.compress(Bitmap.CompressFormat.JPEG, 70, baos)
                        writeResponse(out, "200 OK", "image/jpeg", baos.toByteArray())
                    } else {
                        writeResponse(out, "404 Not Found", "text/plain", "No frame".toByteArray())
                    }
                }
                "/api/start_all" -> {
                    val clones = CloneEngineManager.getClonedInstances(context)
                    LiveDisplayManager.startAllStaggered(context, clones)
                    writeResponse(out, "200 OK", "application/json", """{"ok":true}""".toByteArray())
                }
                "/api/stop_all" -> {
                    LiveDisplayManager.stopAllSessions(context)
                    writeResponse(out, "200 OK", "application/json", """{"ok":true}""".toByteArray())
                }
                "/api/start" -> {
                    val key = query["key"].orEmpty()
                    val inst = CloneEngineManager.getClonedInstances(context).find { it.instanceKey == key }
                    if (inst != null) scope.launch { LiveDisplayManager.startSession(context, inst) }
                    writeResponse(out, "200 OK", "application/json", """{"ok":true}""".toByteArray())
                }
                "/api/stop" -> {
                    val key = query["key"].orEmpty()
                    LiveDisplayManager.stopSession(context, key)
                    writeResponse(out, "200 OK", "application/json", """{"ok":true}""".toByteArray())
                }
                "/api/restart" -> {
                    val key = query["key"].orEmpty()
                    scope.launch { LiveDisplayManager.retryPreview(context, key) }
                    writeResponse(out, "200 OK", "application/json", """{"ok":true}""".toByteArray())
                }
                "/api/tap" -> {
                    val key = query["key"].orEmpty()
                    val x = query["x"]?.toFloatOrNull() ?: 0.5f
                    val y = query["y"]?.toFloatOrNull() ?: 0.5f
                    LiveDisplayManager.sendTap(key, x, y)
                    writeResponse(out, "200 OK", "application/json", """{"ok":true}""".toByteArray())
                }
                else -> writeResponse(out, "404 Not Found", "text/plain", "Not found".toByteArray())
            }
        }
    }

    private fun writeResponse(out: java.io.OutputStream, status: String, contentType: String, body: ByteArray) {
        val headers = "HTTP/1.1 $status\r\n" +
            "Content-Type: $contentType\r\n" +
            "Content-Length: ${body.size}\r\n" +
            "Cache-Control: no-store\r\n" +
            "Connection: close\r\n\r\n"
        out.write(headers.toByteArray())
        out.write(body)
        out.flush()
    }

    private fun parseQuery(q: String): Map<String, String> {
        val map = mutableMapOf<String, String>()
        q.split("&").forEach { pair ->
            val idx = pair.indexOf('=')
            if (idx > 0) {
                val k = runCatching { URLDecoder.decode(pair.substring(0, idx), "UTF-8") }.getOrDefault("")
                val v = runCatching { URLDecoder.decode(pair.substring(idx + 1), "UTF-8") }.getOrDefault("")
                if (k.isNotEmpty()) map[k] = v
            }
        }
        return map
    }

    fun getLanIpAddress(): String? {
        return runCatching {
            val ifaces = NetworkInterface.getNetworkInterfaces() ?: return null
            while (ifaces.hasMoreElements()) {
                val iface = ifaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress ?: continue
                        if (ip.startsWith("192.168.") || ip.startsWith("10.") || ip.startsWith("172.")) {
                            return ip
                        }
                    }
                }
            }
            null
        }.getOrNull()
    }

    private const val DASHBOARD_HTML = """<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>NexusClone · Remote Control</title>
<style>
  :root{--bg:#0a0a0a;--panel:#151515;--raised:#1c1c1c;--line:#292929;--text:#f5f5f5;--muted:#a7a7a7;--ok:#58d7a1;--sky:#75baf5;--amber:#e6ca75;--danger:#c9453d}
  *{box-sizing:border-box;font-family:system-ui,-apple-system,sans-serif}
  body{margin:0;background:var(--bg);color:var(--text);padding:16px}
  .top{display:flex;flex-wrap:wrap;justify-content:space-between;align-items:center;gap:12px;margin-bottom:16px;padding-bottom:12px;border-bottom:1px solid var(--line)}
  .title{font-size:18px;font-weight:700}
  .stats{display:flex;gap:16px;font-size:13px;color:var(--muted)}
  .stats b{color:var(--text)}
  .btns{display:flex;gap:8px}
  button{background:var(--raised);color:var(--text);border:1px solid #393939;border-radius:10px;padding:7px 13px;font-size:12px;font-weight:600;cursor:pointer}
  button.primary{background:#f5f5f5;color:#151515;border-color:#f5f5f5}
  button.danger{color:var(--danger)}
  .grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(260px,1fr));gap:12px}
  .card{background:var(--panel);border:1px solid var(--line);border-radius:12px;padding:12px;display:flex;flex-direction:column;gap:8px}
  .row{display:flex;justify-content:space-between;align-items:center;gap:8px}
  .badge{font-size:11px;padding:2px 8px;border-radius:99px;background:var(--raised);color:var(--muted)}
  .badge.on{color:var(--ok)}
  .preview{width:100%;aspect-ratio:16/10;background:#000;border-radius:8px;overflow:hidden;display:flex;align-items:center;justify-content:center;cursor:crosshair}
  .preview img{width:100%;height:100%;object-fit:contain}
</style>
</head>
<body>
<div class="top">
  <div><div class="title">NexusClone Remote</div><div class="stats" id="stats">Loading...</div></div>
  <div class="btns">
    <button class="primary" onclick="act('/api/start_all')">Start All</button>
    <button class="danger" onclick="act('/api/stop_all')">Stop All</button>
  </div>
</div>
<div class="grid" id="grid"></div>
<script>
async function act(u){await fetch(u); refresh();}
function tap(ev,key){
  const r=ev.currentTarget.getBoundingClientRect();
  const x=((ev.clientX-r.left)/r.width).toFixed(3);
  const y=((ev.clientY-r.top)/r.height).toFixed(3);
  fetch('/api/tap?key='+encodeURIComponent(key)+'&x='+x+'&y='+y);
}
async function refresh(){
  try{
    const d=await (await fetch('/api/status')).json();
    document.getElementById('stats').innerHTML=
      '<span>Online <b style="color:var(--ok)">'+d.online+'/'+d.total+'</b></span>'+
      '<span>CPU <b style="color:var(--sky)">'+d.cpu+'%</b></span>'+
      '<span>RAM <b style="color:var(--amber)">'+d.ram+'% ('+d.usedGb+'/'+d.totalGb+' GB)</b></span>';
    const g=document.getElementById('grid');
    g.innerHTML=d.instances.map(i=>
      '<div class="card">'+
        '<div class="row"><b>'+i.label+'</b><span class="badge '+(i.running?'on':'')+'">'+(i.running?i.status+' · '+i.ramMb+'MB':'Stopped')+'</span></div>'+
        '<div class="preview" onclick="tap(event,\''+i.key+'\')">'+(i.running?'<img src="/frame?key='+encodeURIComponent(i.key)+'&t='+Date.now()+'">':'<span style="color:#555;font-size:12px">Offline</span>')+'</div>'+
        '<div class="btns">'+
          (i.running
            ? '<button onclick="act(\'/api/restart?key='+encodeURIComponent(i.key)+'\')">Restart</button><button class="danger" onclick="act(\'/api/stop?key='+encodeURIComponent(i.key)+'\')">Stop</button>'
            : '<button class="primary" onclick="act(\'/api/start?key='+encodeURIComponent(i.key)+'\')">Start</button>')+
        '</div>'+
      '</div>'
    ).join('');
  }catch(e){}
}
refresh(); setInterval(refresh, 2000);
</script>
</body>
</html>"""
}
