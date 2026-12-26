package io.nexusclone.data

import android.content.Context
import io.nexusclone.recovery.DiscordAlertSender
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object ActivityLogStore {
    private const val MAX_ENTRIES = 100

    private lateinit var prefs: NexusPrefs
    private val _logs = MutableStateFlow<List<ActivityLogEntry>>(emptyList())
    val logs: StateFlow<List<ActivityLogEntry>> = _logs.asStateFlow()

    fun init(context: Context) {
        if (::prefs.isInitialized) return
        prefs = NexusPrefs(context.applicationContext)
        _logs.value = prefs.loadLogs()
    }

    fun log(
        type: LogEventType,
        message: String,
        instanceKey: String = "system",
        instanceLabel: String = "System",
        isError: Boolean = false,
        dispatchDiscord: Boolean = true
    ) {
        val entry = ActivityLogEntry(
            instanceKey = instanceKey,
            instanceLabel = instanceLabel,
            type = type,
            message = message,
            isError = isError
        )
        val updated = (listOf(entry) + _logs.value).take(MAX_ENTRIES)
        _logs.value = updated
        if (::prefs.isInitialized) {
            prefs.saveLogs(updated)
            if (dispatchDiscord) {
                DiscordAlertSender.dispatchIfEnabled(prefs.loadDiscordConfig(), entry)
            }
        }
    }

    fun clear() {
        _logs.value = emptyList()
        if (::prefs.isInitialized) {
            prefs.saveLogs(emptyList())
        }
    }
}
