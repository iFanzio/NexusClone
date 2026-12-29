package io.nexusclone.display

import android.app.Activity
import android.os.Bundle
import android.view.WindowManager
import io.nexusclone.engine.CloneEngineManager

/**
 * Transparent gateway activity launched onto a target VirtualDisplay via ControlsBridge
 * (`am start --display <id>`) so the virtualized clone opens directly inside that display.
 *
 * Keeps the VirtualDisplay awake and focused for 600ms during handoff so Android 12–16
 * ActivityTaskManager never pauses the spawned Roblox 3D SurfaceView after the white splash.
 */
class DisplayGatewayActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val pkg = intent.getStringExtra("target_pkg")
        val userId = intent.getIntExtra("target_user", 0)
        val displayId = intent.getIntExtra("display_id", -1)
        val deepLink = intent.getStringExtra("deep_link")
        if (!pkg.isNullOrBlank()) {
            CloneEngineManager.launchOnDisplay(pkg, userId, displayId, deepLink)
        }
        window.decorView.postDelayed({
            if (!isFinishing && !isDestroyed) finish()
        }, 600L)
    }
}
