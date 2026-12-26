package io.nexusclone.display

import android.app.Activity
import android.os.Bundle
import io.nexusclone.engine.CloneEngineManager

/**
 * Transparent gateway activity launched onto a target VirtualDisplay via ControlsBridge
 * (`am start --display <id>`) so the virtualized clone opens directly inside that display.
 */
class DisplayGatewayActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pkg = intent.getStringExtra("target_pkg")
        val userId = intent.getIntExtra("target_user", 0)
        val displayId = intent.getIntExtra("display_id", -1)
        val deepLink = intent.getStringExtra("deep_link")
        if (!pkg.isNullOrBlank()) {
            CloneEngineManager.launchOnDisplay(pkg, userId, displayId, deepLink)
        }
        finish()
    }
}
