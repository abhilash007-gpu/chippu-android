package app.chippu.timer.data

import android.content.Context

enum class LogMode(val value: String) {
    DEFAULT("default"),
    FOLDER("folder"),
    FILE("file");

    companion object {
        fun from(raw: String?): LogMode = entries.firstOrNull { it.value == raw } ?: DEFAULT
    }
}

data class ChippuSettings(
    val avatarId: String = "avocado",
    val logUri: String? = null,
    val logMode: LogMode = LogMode.DEFAULT,
    val logLabel: String = "pomodoro-log.md",
    val lastMinutes: Int = 25
)

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("chippu_prefs", Context.MODE_PRIVATE)

    fun load(): ChippuSettings = ChippuSettings(
        avatarId = prefs.getString(KEY_AVATAR_ID, "avocado") ?: "avocado",
        logUri = prefs.getString(KEY_LOG_URI, null),
        logMode = LogMode.from(prefs.getString(KEY_LOG_MODE, LogMode.DEFAULT.value)),
        logLabel = prefs.getString(KEY_LOG_LABEL, "pomodoro-log.md") ?: "pomodoro-log.md",
        lastMinutes = prefs.getInt(KEY_LAST_MINUTES, 25).coerceIn(1, 180)
    )

    fun setAvatar(avatarId: String) {
        prefs.edit().putString(KEY_AVATAR_ID, avatarId).apply()
    }

    fun setLastMinutes(minutes: Int) {
        prefs.edit().putInt(KEY_LAST_MINUTES, minutes.coerceIn(1, 180)).apply()
    }

    fun setLogDestination(uri: String, mode: LogMode, label: String) {
        prefs.edit()
            .putString(KEY_LOG_URI, uri)
            .putString(KEY_LOG_MODE, mode.value)
            .putString(KEY_LOG_LABEL, label)
            .apply()
    }

    private companion object {
        const val KEY_AVATAR_ID = "avatar_id"
        const val KEY_LOG_URI = "log_uri"
        const val KEY_LOG_MODE = "log_mode"
        const val KEY_LOG_LABEL = "log_label"
        const val KEY_LAST_MINUTES = "last_minutes"
    }
}
