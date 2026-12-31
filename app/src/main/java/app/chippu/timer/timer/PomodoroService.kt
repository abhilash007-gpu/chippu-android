package app.chippu.timer.timer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import app.chippu.timer.MainActivity
import app.chippu.timer.R
import app.chippu.timer.data.MarkdownLogger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class TimerPhase {
    SETUP,
    TIMER,
    ALARM,
    LOG
}

data class TimerSnapshot(
    val phase: TimerPhase = TimerPhase.SETUP,
    val plannedMinutes: Int = 25,
    val task: String = "",
    val remainingSeconds: Int = 25 * 60,
    val elapsedSeconds: Int = 0,
    val progress: Float = 0f,
    val outcomeCompleted: Boolean = true
)

class PomodoroService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var alarm: AudioAlarm

    private var startElapsedMs: Long = 0L
    private var endElapsedMs: Long = 0L
    private var plannedMs: Long = 25L * 60_000L
    private var plannedMinutes: Int = 25
    private var currentTask: String = ""
    private var endChimeEnabled: Boolean = true

    private val tickRunnable = object : Runnable {
        override fun run() {
            val current = _state.value
            if (current.phase != TimerPhase.TIMER) return

            val now = SystemClock.elapsedRealtime()
            val remainingMs = (endElapsedMs - now).coerceAtLeast(0L)
            val elapsedMs = (now - startElapsedMs).coerceIn(0L, plannedMs)
            val remSec = ((remainingMs + 999L) / 1000L).toInt()
            val elSec = (elapsedMs / 1000L).toInt()
            val prog = (elapsedMs.toFloat() / plannedMs.toFloat()).coerceIn(0f, 1f)

            _state.value = current.copy(
                remainingSeconds = remSec,
                elapsedSeconds = elSec,
                progress = prog
            )

            updateNotification(remSec)

            if (remainingMs <= 0L) {
                triggerAlarm()
                return
            }
            handler.postDelayed(this, 200L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        alarm = AudioAlarm(this)
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val mins = intent.getIntExtra(EXTRA_MINUTES, 25).coerceIn(1, 180)
                val task = intent.getStringExtra(EXTRA_TASK).orEmpty().take(24)
                endChimeEnabled = intent.getBooleanExtra(EXTRA_END_CHIME, true)
                startTimer(mins, task)
            }
            ACTION_SET_END_CHIME -> {
                endChimeEnabled = intent.getBooleanExtra(EXTRA_END_CHIME, true)
            }
            ACTION_STOP -> abandonTimer()
            ACTION_ACK_ALARM -> acknowledgeAlarm()
            ACTION_RESET -> resetToSetup()
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        handler.removeCallbacks(tickRunnable)
        alarm.stop()
        super.onDestroy()
    }

    private fun startTimer(minutes: Int, task: String) {
        alarm.stop()
        handler.removeCallbacks(tickRunnable)

        plannedMinutes = minutes
        plannedMs = minutes * 60_000L
        currentTask = task.trim().take(24)
        startElapsedMs = SystemClock.elapsedRealtime()
        endElapsedMs = startElapsedMs + plannedMs

        _state.value = TimerSnapshot(
            phase = TimerPhase.TIMER,
            plannedMinutes = plannedMinutes,
            task = currentTask,
            remainingSeconds = minutes * 60,
            elapsedSeconds = 0,
            progress = 0f,
            outcomeCompleted = true
        )

        startForeground(NOTIF_ID, buildNotification(minutes * 60, done = false))
        handler.post(tickRunnable)
    }

    private fun triggerAlarm() {
        handler.removeCallbacks(tickRunnable)
        _state.value = TimerSnapshot(
            phase = TimerPhase.ALARM,
            plannedMinutes = plannedMinutes,
            task = currentTask,
            remainingSeconds = 0,
            elapsedSeconds = plannedMinutes * 60,
            progress = 1f,
            outcomeCompleted = true
        )
        alarm.start(playSound = currentEndChime)
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIF_ID, buildNotification(0, done = true))
    }

    private fun abandonTimer() {
        handler.removeCallbacks(tickRunnable)
        alarm.stop()
        val now = SystemClock.elapsedRealtime()
        val elapsedMs = (now - startElapsedMs).coerceIn(0L, plannedMs)
        val elSec = (elapsedMs / 1000L).toInt()
        val prog = (elapsedMs.toFloat() / plannedMs.toFloat()).coerceIn(0f, 1f)

        _state.value = TimerSnapshot(
            phase = TimerPhase.LOG,
            plannedMinutes = plannedMinutes,
            task = currentTask,
            remainingSeconds = 0,
            elapsedSeconds = elSec,
            progress = prog,
            outcomeCompleted = false
        )
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun acknowledgeAlarm() {
        handler.removeCallbacks(tickRunnable)
        alarm.stop()
        _state.value = TimerSnapshot(
            phase = TimerPhase.LOG,
            plannedMinutes = plannedMinutes,
            task = currentTask,
            remainingSeconds = 0,
            elapsedSeconds = plannedMinutes * 60,
            progress = 1f,
            outcomeCompleted = true
        )
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun resetToSetup() {
        handler.removeCallbacks(tickRunnable)
        alarm.stop()
        _state.value = TimerSnapshot(
            phase = TimerPhase.SETUP,
            plannedMinutes = plannedMinutes,
            task = "",
            remainingSeconds = plannedMinutes * 60,
            elapsedSeconds = 0,
            progress = 0f,
            outcomeCompleted = true
        )
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun ensureChannel() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "chippu timer",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Keeps your Pomodoro timer accurate in the background"
            setShowBadge(false)
        }
        nm.createNotificationChannel(channel)
    }

    private fun updateNotification(remainingSeconds: Int) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIF_ID, buildNotification(remainingSeconds, done = false))
    }

    private fun buildNotification(remainingSeconds: Int, done: Boolean): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (done) {
            "chippu — DONE!"
        } else {
            val timeStr = MarkdownLogger.formatElapsed(remainingSeconds)
            if (currentTask.isNotEmpty()) "$timeStr · ${currentTask.uppercase()}" else "$timeStr · focus"
        }

        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_chippu)
            .setContentTitle(title)
            .setContentText(if (done) "Tap to log your session" else "Pomodoro running")
            .setContentIntent(openIntent)
            .setOngoing(!done)
            .setOnlyAlertOnce(true)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "chippu_timer"
        private const val NOTIF_ID = 1001

        private const val ACTION_START = "app.chippu.timer.START"
        const val ACTION_STOP = "app.chippu.timer.STOP"
        const val ACTION_ACK_ALARM = "app.chippu.timer.ACK_ALARM"
        const val ACTION_RESET = "app.chippu.timer.RESET"
        const val EXTRA_MINUTES = "minutes"
        const val EXTRA_TASK = "task"
        const val EXTRA_END_CHIME = "end_chime"

        @Volatile
        private var currentEndChime: Boolean = true

        private val _state = MutableStateFlow(TimerSnapshot())
        val state: StateFlow<TimerSnapshot> = _state.asStateFlow()

        fun start(context: Context, minutes: Int, task: String, endChime: Boolean = true) {
            currentEndChime = endChime
            val intent = Intent(context, PomodoroService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_MINUTES, minutes)
                putExtra(EXTRA_TASK, task)
                putExtra(EXTRA_END_CHIME, endChime)
            }
            context.startForegroundService(intent)
        }

        fun setEndChime(enabled: Boolean) {
            currentEndChime = enabled
        }

        fun stop(context: Context) {
            context.startService(Intent(context, PomodoroService::class.java).apply {
                action = ACTION_STOP
            })
        }

        fun acknowledgeAlarm(context: Context) {
            context.startService(Intent(context, PomodoroService::class.java).apply {
                action = ACTION_ACK_ALARM
            })
        }

        fun reset(context: Context) {
            _state.value = TimerSnapshot(
                phase = TimerPhase.SETUP,
                plannedMinutes = _state.value.plannedMinutes
            )
            context.startService(Intent(context, PomodoroService::class.java).apply {
                action = ACTION_RESET
            })
        }
    }
}
