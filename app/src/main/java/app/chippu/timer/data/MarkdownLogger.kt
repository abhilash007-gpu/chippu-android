package app.chippu.timer.data

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object MarkdownLogger {
    const val DEFAULT_FILENAME = "pomodoro-log.md"
    private val DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US)

    fun formatElapsed(elapsedSeconds: Int): String {
        val safe = elapsedSeconds.coerceAtLeast(0)
        val mins = safe / 60
        val secs = safe % 60
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    fun sanitizeTask(task: String): String =
        task.replace(Regex("[\\r\\n\\t]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(24)

    fun formatLine(
        completed: Boolean,
        plannedMinutes: Int,
        elapsedSeconds: Int,
        task: String,
        timestamp: LocalDateTime = LocalDateTime.now()
    ): String {
        val checkbox = if (completed) "[x]" else "[ ]"
        val outcome = if (completed) "completed" else "abandoned"
        val planned = plannedMinutes.coerceIn(1, 180)
        val dateStr = timestamp.format(DATE_FMT)
        val elapsedStr = formatElapsed(elapsedSeconds)
        val cleanTask = sanitizeTask(task)

        return if (cleanTask.isNotEmpty()) {
            "- $checkbox $dateStr \u2014 $planned min planned, $elapsedStr elapsed \u2014 \"$cleanTask\" \u2014 $outcome"
        } else {
            "- $checkbox $dateStr \u2014 $planned min planned, $elapsedStr elapsed \u2014 $outcome"
        }
    }

    fun appendEntry(
        context: Context,
        settings: ChippuSettings,
        completed: Boolean,
        plannedMinutes: Int,
        elapsedSeconds: Int,
        task: String
    ): Result<String> = runCatching {
        val line = formatLine(completed, plannedMinutes, elapsedSeconds, task) + "\n"
        val uriStr = settings.logUri

        if (uriStr != null && settings.logMode != LogMode.DEFAULT) {
            val uri = Uri.parse(uriStr)
            when (settings.logMode) {
                LogMode.FILE -> appendToDocumentUri(context.contentResolver, uri, line)
                LogMode.FOLDER -> {
                    val fileUri = findOrCreateLogInTree(context.contentResolver, uri)
                    appendToDocumentUri(context.contentResolver, fileUri, line)
                }
                LogMode.DEFAULT -> Unit
            }
            return@runCatching settings.logLabel
        }

        val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.filesDir
        if (!dir.exists()) dir.mkdirs()
        val file = File(dir, DEFAULT_FILENAME)
        if (file.exists() && file.length() > 0) {
            val lastByte = file.inputStream().use {
                it.skip(file.length() - 1)
                it.read()
            }
            if (lastByte != '\n'.code) {
                file.appendText("\n")
            }
        }
        file.appendText(line)
        file.name
    }

    private fun appendToDocumentUri(resolver: ContentResolver, docUri: Uri, line: String) {
        resolver.openOutputStream(docUri, "wa")?.use { out ->
            out.write(line.toByteArray(Charsets.UTF_8))
            out.flush()
        } ?: error("Unable to open selected log file for writing")
    }

    private fun findOrCreateLogInTree(resolver: ContentResolver, treeUri: Uri): Uri {
        val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME
        )

        resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            while (cursor.moveToNext()) {
                if (cursor.getString(nameCol) == DEFAULT_FILENAME) {
                    return DocumentsContract.buildDocumentUriUsingTree(treeUri, cursor.getString(idCol))
                }
            }
        }

        val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)
        return DocumentsContract.createDocument(resolver, parentUri, "text/markdown", DEFAULT_FILENAME)
            ?: error("Could not create $DEFAULT_FILENAME in selected folder")
    }
}
