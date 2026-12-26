package io.nexusclone.vault

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import top.niunaijun.blackboxa.BuildConfig
import java.util.concurrent.TimeUnit

data class ReleaseUpdateInfo(
    val latestTag: String,
    val currentVersion: String,
    val hasUpdate: Boolean,
    val releaseUrl: String,
    val apkDownloadUrl: String?,
    val notes: String
)

object GithubUpdateChecker {
    const val REPO_SLUG = "iFanzio/NexusClone"
    private const val LATEST_RELEASE_API = "https://api.github.com/repos/$REPO_SLUG/releases/latest"

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    suspend fun checkLatest(): Result<ReleaseUpdateInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url(LATEST_RELEASE_API)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "NexusClone/${BuildConfig.VERSION_NAME}")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("GitHub HTTP ${resp.code}")
                val body = resp.body?.string() ?: error("Empty response")
                val json = JSONObject(body)
                val tag = json.optString("tag_name", "").trim()
                val htmlUrl = json.optString("html_url", "https://github.com/$REPO_SLUG/releases")
                val notes = json.optString("body", "")
                val assets = json.optJSONArray("assets")

                val preferArm64 = Build.SUPPORTED_ABIS.any { it.contains("arm64") }
                var arm64Url: String? = null
                var universalUrl: String? = null
                var anyApkUrl: String? = null

                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val a = assets.getJSONObject(i)
                        val name = a.optString("name", "").lowercase()
                        val dl = a.optString("browser_download_url", "")
                        if (name.endsWith(".apk") && dl.isNotBlank()) {
                            if (anyApkUrl == null) anyApkUrl = dl
                            if (name.contains("arm64")) arm64Url = dl
                            if (name.contains("universal")) universalUrl = dl
                        }
                    }
                }

                val bestApk = if (preferArm64) {
                    arm64Url ?: universalUrl ?: anyApkUrl
                } else {
                    universalUrl ?: anyApkUrl
                }

                val current = BuildConfig.VERSION_NAME
                val normalizedTag = tag.removePrefix("v").removePrefix("V")
                val hasUpdate = normalizedTag.isNotBlank() && normalizedTag != current

                ReleaseUpdateInfo(
                    latestTag = tag.ifBlank { "v$current" },
                    currentVersion = current,
                    hasUpdate = hasUpdate,
                    releaseUrl = htmlUrl,
                    apkDownloadUrl = bestApk,
                    notes = notes
                )
            }
        }
    }

    fun openDownloadUrl(context: Context, url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
