package app.chippu.timer

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.DocumentsContract
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.dp
import app.chippu.timer.data.ChippuSettings
import app.chippu.timer.data.LogMode
import app.chippu.timer.data.MarkdownLogger
import app.chippu.timer.data.SettingsStore
import app.chippu.timer.timer.PomodoroService
import app.chippu.timer.ui.BuddyCatalog
import app.chippu.timer.ui.BuddyPickerDialog
import app.chippu.timer.ui.ChippuColors
import app.chippu.timer.ui.PitTimer
import app.chippu.timer.ui.PixelAvocado
import app.chippu.timer.ui.PixelButton

class MainActivity : ComponentActivity() {
    private lateinit var store: SettingsStore
    private var settingsState = mutableStateOf(ChippuSettings())

    private val notifPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    private val folderPickerLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            persistTreePermission(uri)
            val folderName = DocumentsContract.getTreeDocumentId(uri).substringAfterLast('/').ifEmpty { "vault" }
            val label = "$folderName/${MarkdownLogger.DEFAULT_FILENAME}"
            store.setLogDestination(uri.toString(), LogMode.FOLDER, label)
            settingsState.value = store.load()
        }
    }

    private val filePickerLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri: Uri? ->
        if (uri != null) {
            persistFilePermission(uri)
            val label = uri.lastPathSegment?.substringAfterLast('/') ?: MarkdownLogger.DEFAULT_FILENAME
            store.setLogDestination(uri.toString(), LogMode.FILE, label)
            settingsState.value = store.load()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = SettingsStore(this)
        settingsState.value = store.load()

        setContent {
            ChippuScreen(
                settings = settingsState.value,
                onSelectAvatar = { id ->
                    store.setAvatar(id)
                    settingsState.value = store.load()
                },
                onPickFolder = { folderPickerLauncher.launch(null) },
                onPickFile = { filePickerLauncher.launch(MarkdownLogger.DEFAULT_FILENAME) },
                onStartTimer = { mins, task ->
                    ensureNotificationPermission()
                    store.setLastMinutes(mins)
                    settingsState.value = store.load()
                    PomodoroService.start(this, mins, task)
                },
                onStopTimer = { PomodoroService.stop(this) },
                onAckAlarm = { PomodoroService.acknowledgeAlarm(this) },
                onLogSession = { completed, plannedMins, elapsedSec, task ->
                    val res = MarkdownLogger.appendEntry(
                        context = this,
                        settings = settingsState.value,
                        completed = completed,
                        plannedMinutes = plannedMins,
                        elapsedSeconds = elapsedSec,
                        task = task
                    )
                    res.onSuccess { dest ->
                        Toast.makeText(this, "Logged to $dest", Toast.LENGTH_SHORT).show()
                    }.onFailure { err ->
                        Toast.makeText(this, "Log failed: ${err.message}", Toast.LENGTH_LONG).show()
                    }
                    PomodoroService.reset(this)
                },
                onSkipSession = { PomodoroService.reset(this) }
            )
        }
    }

    private fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun persistTreePermission(uri: Uri) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching { contentResolver.takePersistableUriPermission(uri, flags) }
    }

    private fun persistFilePermission(uri: Uri) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching { contentResolver.takePersistableUriPermission(uri, flags) }
    }
}

@Composable
private fun ChippuScreen(
    settings: ChippuSettings,
    onSelectAvatar: (String) -> Unit,
    onPickFolder: () -> Unit,
    onPickFile: () -> Unit,
    onStartTimer: (Int, String) -> Unit,
    onStopTimer: () -> Unit,
    onAckAlarm: () -> Unit,
    onLogSession: (Boolean, Int, Int, String) -> Unit,
    onSkipSession: () -> Unit
) {
    val snapshot by PomodoroService.state.collectAsState()
    var showPicker by remember { mutableStateOf(false) }
    var minutesText by remember(settings.lastMinutes) { mutableStateOf(settings.lastMinutes.toString()) }
    var taskText by remember { mutableStateOf("") }

    val buddy = BuddyCatalog.byId(settings.avatarId)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ChippuColors.BgCream)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        // Centered 310x368dp scaled stage (keeps exact 224:266 aspect & 104:224 pit ratio)
        Box(
            modifier = Modifier
                .width(310.dp)
                .height(368.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            if (buddy.drawableRes == null) {
                PixelAvocado(
                    modifier = Modifier
                        .width(310.dp)
                        .height(368.dp)
                )
            } else {
                Image(
                    bitmap = ImageBitmap.imageResource(buddy.drawableRes),
                    contentDescription = buddy.label,
                    filterQuality = FilterQuality.None,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .width(310.dp)
                        .height(332.dp)
                )
            }

            PitTimer(
                snapshot = snapshot,
                minutesText = minutesText,
                taskText = taskText,
                onMinutesChange = { minutesText = it },
                onTaskChange = { taskText = it },
                onStart = {
                    val parsed = minutesText.toIntOrNull()?.coerceIn(1, 180) ?: 25
                    minutesText = parsed.toString()
                    onStartTimer(parsed, taskText)
                },
                onStop = onStopTimer,
                onAckAlarm = onAckAlarm,
                onLog = {
                    onLogSession(
                        snapshot.outcomeCompleted,
                        snapshot.plannedMinutes,
                        snapshot.elapsedSeconds,
                        snapshot.task
                    )
                    taskText = ""
                },
                onSkip = {
                    taskText = ""
                    onSkipSession()
                },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = 188.dp)
            )

            PixelButton(
                label = "•••",
                fill = ChippuColors.Flesh,
                onClick = { showPicker = true },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 0.dp, y = 4.dp)
            )
        }
    }

    if (showPicker) {
        BuddyPickerDialog(
            selectedAvatarId = settings.avatarId,
            logLabel = settings.logLabel,
            onSelectAvatar = onSelectAvatar,
            onPickFolder = onPickFolder,
            onPickFile = onPickFile,
            onDismiss = { showPicker = false }
        )
    }
}
