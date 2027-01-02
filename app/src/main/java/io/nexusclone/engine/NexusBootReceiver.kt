package io.nexusclone.engine

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.nexusclone.data.NexusPrefs
import io.nexusclone.ui.NexusActivity

/**
 * Optional Axiom-style "Start after a reboot" receiver for unattended farming / cloud phones.
 */
class NexusBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_LOCKED_BOOT_COMPLETED) return
        val prefs = NexusPrefs(context)
        if (!prefs.startAfterReboot) return
        runCatching {
            val launch = Intent(context, NexusActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra("extra_auto_start_all", true)
            }
            context.startActivity(launch)
        }
    }
}
