package app.chippu.timer.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

enum class LogMode(val value: String) {
    DEFAULT("default"),
    FOLDER("folder"),
    FILE("file");

    companion object {
        fun from(raw: String?): LogMode = entries.firstOrNull { it.value == raw } ?: DEFAULT
    }
}

data class TodoItem(
    val id: String,
    val text: String,
    val done: Boolean = false
)

data class ChippuSettings(
    val avatarId: String = "octopus",
    val logUri: String? = null,
    val logMode: LogMode = LogMode.DEFAULT,
    val logLabel: String = "pomodoro-log.md",
    val lastMinutes: Int = 25,
    val endChime: Boolean = true,
    val keepScreenOn: Boolean = true,
    val widgetScale: Float = 1.0f,
    val todos: List<TodoItem> = emptyList()
)

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("chippu_prefs", Context.MODE_PRIVATE)

    fun load(): ChippuSettings = ChippuSettings(
        avatarId = prefs.getString(KEY_AVATAR_ID, "octopus") ?: "octopus",
        logUri = prefs.getString(KEY_LOG_URI, null),
        logMode = LogMode.from(prefs.getString(KEY_LOG_MODE, LogMode.DEFAULT.value)),
        logLabel = prefs.getString(KEY_LOG_LABEL, "pomodoro-log.md") ?: "pomodoro-log.md",
        lastMinutes = prefs.getInt(KEY_LAST_MINUTES, 25).coerceIn(1, 180),
        endChime = prefs.getBoolean(KEY_END_CHIME, true),
        keepScreenOn = prefs.getBoolean(KEY_KEEP_SCREEN_ON, true),
        widgetScale = clampScale(prefs.getFloat(KEY_WIDGET_SCALE, 1.0f)),
        todos = decodeTodos(prefs.getString(KEY_TODOS, null))
    )

    fun setAvatar(avatarId: String) {
        prefs.edit().putString(KEY_AVATAR_ID, avatarId).apply()
    }

    fun setLastMinutes(minutes: Int) {
        prefs.edit().putInt(KEY_LAST_MINUTES, minutes.coerceIn(1, 180)).apply()
    }

    fun setEndChime(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_END_CHIME, enabled).apply()
    }

    fun setKeepScreenOn(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_KEEP_SCREEN_ON, enabled).apply()
    }

    fun setWidgetScale(scale: Float) {
        prefs.edit().putFloat(KEY_WIDGET_SCALE, clampScale(scale)).apply()
    }

    fun setTodos(todos: List<TodoItem>) {
        val sanitized = sanitizeTodos(todos)
        prefs.edit().putString(KEY_TODOS, encodeTodos(sanitized)).apply()
    }

    fun setLogDestination(uri: String, mode: LogMode, label: String) {
        prefs.edit()
            .putString(KEY_LOG_URI, uri)
            .putString(KEY_LOG_MODE, mode.value)
            .putString(KEY_LOG_LABEL, label)
            .apply()
    }

    fun resetLogDestination() {
        prefs.edit()
            .remove(KEY_LOG_URI)
            .putString(KEY_LOG_MODE, LogMode.DEFAULT.value)
            .putString(KEY_LOG_LABEL, "pomodoro-log.md")
            .apply()
    }

    companion object {
        const val MIN_SCALE = 0.65f
        const val MAX_SCALE = 1.35f

        fun clampScale(raw: Float): Float {
            if (raw.isNaN() || raw.isInfinite()) return 1.0f
            return (raw.coerceIn(MIN_SCALE, MAX_SCALE) * 100f).roundToInt() / 100f
        }

        private fun sanitizeTodos(raw: List<TodoItem>): List<TodoItem> =
            raw.asSequence()
                .mapNotNull { item ->
                    val clean = item.text.trim().take(48)
                    if (clean.isEmpty()) null else item.copy(text = clean)
                }
                .take(50)
                .toList()

        private fun encodeTodos(todos: List<TodoItem>): String {
            val arr = JSONArray()
            todos.forEach { todo ->
                arr.put(
                    JSONObject().apply {
                        put("id", todo.id)
                        put("text", todo.text)
                        put("done", todo.done)
                    }
                )
            }
            return arr.toString()
        }

        private fun decodeTodos(raw: String?): List<TodoItem> {
            if (raw.isNullOrBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                val list = ArrayList<TodoItem>(arr.length())
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val text = obj.optString("text", "").trim().take(48)
                    if (text.isEmpty()) continue
                    val id = obj.optString("id", "").ifEmpty { "todo_$i" }
                    list.add(TodoItem(id = id, text = text, done = obj.optBoolean("done", false)))
                }
                list.take(50)
            }.getOrDefault(emptyList())
        }

        private const val KEY_AVATAR_ID = "avatar_id"
        private const val KEY_LOG_URI = "log_uri"
        private const val KEY_LOG_MODE = "log_mode"
        private const val KEY_LOG_LABEL = "log_label"
        private const val KEY_LAST_MINUTES = "last_minutes"
        private const val KEY_END_CHIME = "end_chime"
        private const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
        private const val KEY_WIDGET_SCALE = "widget_scale"
        private const val KEY_TODOS = "todos_json"
    }
}
