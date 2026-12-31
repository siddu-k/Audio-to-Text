package com.animide.audiototext.export

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.animide.audiototext.asr.TimedWord
import com.animide.audiototext.data.ExportFormat
import com.animide.audiototext.data.TranscriptionProject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object TranscriptExporter {

    fun buildSrt(project: TranscriptionProject): String {
        val words = project.words.filter { it.text.isNotBlank() && it.text != "\n" && it.text != "\n\n" }
        if (words.isEmpty()) {
            val endSec = (project.durationMs / 1000f).coerceAtLeast(3f)
            return "1\n00:00:00,000 --> ${formatSrtTime(endSec)}\n${project.transcript.trim()}\n"
        }

        val cues = mutableListOf<Triple<Float, Float, String>>()
        val currentWords = mutableListOf<TimedWord>()

        fun flushCue() {
            if (currentWords.isEmpty()) return
            val start = currentWords.first().startSec
            val end = currentWords.last().endSec.coerceAtLeast(start + 0.4f)
            val sb = StringBuilder()
            currentWords.forEachIndexed { idx, w ->
                if (idx > 0 && !w.join) sb.append(' ')
                sb.append(w.text)
            }
            cues.add(Triple(start, end, sb.toString().trim()))
            currentWords.clear()
        }

        for (w in words) {
            currentWords.add(w)
            val span = w.endSec - currentWords.first().startSec
            val endsSentence = w.text.endsWith(".") || w.text.endsWith("?") || w.text.endsWith("!") || w.text.endsWith("।")
            if (currentWords.size >= 9 || span >= 4.2f || (endsSentence && currentWords.size >= 3)) {
                flushCue()
            }
        }
        flushCue()

        return buildString {
            cues.forEachIndexed { idx, (start, end, text) ->
                append(idx + 1).append('\n')
                append(formatSrtTime(start)).append(" --> ").append(formatSrtTime(end)).append('\n')
                append(text).append("\n\n")
            }
        }.trimEnd() + "\n"
    }

    fun buildPdfBytes(project: TranscriptionProject): ByteArray {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 48f
        val maxLineWidth = pageWidth - margin * 2

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 20f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 11f
            typeface = Typeface.SANS_SERIF
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 12.5f
            typeface = Typeface.SANS_SERIF
        }
        val dividerPaint = Paint().apply {
            color = Color.BLACK
            strokeWidth = 1.5f
        }

        val lines = wrapText(project.transcript.ifBlank { "(Empty transcript)" }, bodyPaint, maxLineWidth)
        val dateStr = SimpleDateFormat("MMM d, yyyy • HH:mm", Locale.getDefault()).format(Date(project.createdAtMs))
        val metaLine = "${project.languageName}  •  ${formatDurationShort(project.durationMs)}  •  $dateStr"

        var pageNum = 1
        var lineIndex = 0
        while (lineIndex < lines.size || pageNum == 1) {
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas
            var y = margin + 16f

            if (pageNum == 1) {
                canvas.drawText(project.title, margin, y, titlePaint)
                y += 20f
                canvas.drawText(metaLine, margin, y, metaPaint)
                y += 14f
                canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
                y += 24f
            }

            while (lineIndex < lines.size && y < pageHeight - margin) {
                canvas.drawText(lines[lineIndex], margin, y, bodyPaint)
                y += 19f
                lineIndex++
            }

            doc.finishPage(page)
            pageNum++
            if (lineIndex >= lines.size) break
        }

        val out = ByteArrayOutputStream()
        doc.writeTo(out)
        doc.close()
        return out.toByteArray()
    }

    suspend fun exportToDownloads(
        context: Context,
        project: TranscriptionProject,
        format: ExportFormat,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val safeTitle = project.title.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "transcript" }
            val fileName = "${safeTitle}.${format.extension}"
            val bytes = when (format) {
                ExportFormat.TXT -> project.transcript.toByteArray(Charsets.UTF_8)
                ExportFormat.SRT -> buildSrt(project).toByteArray(Charsets.UTF_8)
                ExportFormat.PDF -> buildPdfBytes(project)
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, format.mimeType)
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Audio to Text")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("Unable to create export file")
                resolver.openOutputStream(uri)?.use { it.write(bytes) }
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                "Downloads/Audio to Text/$fileName"
            } else {
                val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "Audio to Text").apply { mkdirs() }
                val file = File(dir, fileName)
                FileOutputStream(file).use { it.write(bytes) }
                file.absolutePath
            }
        }
    }

    suspend fun shareFile(
        context: Context,
        project: TranscriptionProject,
        format: ExportFormat,
    ) {
        val shareUri: Uri = withContext(Dispatchers.IO) {
            val safeTitle = project.title.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "transcript" }
            val cacheDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val outFile = File(cacheDir, "${safeTitle}.${format.extension}")
            val bytes = when (format) {
                ExportFormat.TXT -> project.transcript.toByteArray(Charsets.UTF_8)
                ExportFormat.SRT -> buildSrt(project).toByteArray(Charsets.UTF_8)
                ExportFormat.PDF -> buildPdfBytes(project)
            }
            outFile.writeBytes(bytes)
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        }

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = format.mimeType
            putExtra(Intent.EXTRA_SUBJECT, project.title)
            putExtra(Intent.EXTRA_STREAM, shareUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Share ${format.extension.uppercase()}"))
    }

    fun sharePlainText(context: Context, project: TranscriptionProject) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, project.title)
            putExtra(Intent.EXTRA_TEXT, project.transcript)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Share Transcription"))
    }

    private fun formatSrtTime(seconds: Float): String {
        val totalMs = (seconds.coerceAtLeast(0f) * 1000f).toLong()
        val hrs = totalMs / 3_600_000
        val mins = (totalMs % 3_600_000) / 60_000
        val secs = (totalMs % 60_000) / 1_000
        val ms = totalMs % 1_000
        return "%02d:%02d:%02d,%03d".format(hrs, mins, secs, ms)
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val result = mutableListOf<String>()
        for (paragraph in text.split('\n')) {
            if (paragraph.isBlank()) {
                result.add("")
                continue
            }
            val words = paragraph.split(' ')
            var line = StringBuilder()
            for (word in words) {
                val candidate = if (line.isEmpty()) word else "$line $word"
                if (paint.measureText(candidate) <= maxWidth) {
                    line = StringBuilder(candidate)
                } else {
                    if (line.isNotEmpty()) result.add(line.toString())
                    line = StringBuilder(word)
                }
            }
            if (line.isNotEmpty()) result.add(line.toString())
        }
        return result
    }
}

fun formatDurationClock(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hrs = totalSec / 3600
    val mins = (totalSec % 3600) / 60
    val secs = totalSec % 60
    return if (hrs > 0) "%02d:%02d:%02d".format(hrs, mins, secs) else "%02d:%02d".format(mins, secs)
}

fun formatDurationHms(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hrs = totalSec / 3600
    val mins = (totalSec % 3600) / 60
    val secs = totalSec % 60
    return "%02d:%02d:%02d".format(hrs, mins, secs)
}

fun formatDurationShort(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60
    val secs = totalSec % 60
    return when {
        mins > 0 -> "$mins min ${secs} sec"
        else -> "$secs sec"
    }
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) "%.1f MB".format(mb) else "${(bytes / 1024L).coerceAtLeast(1L)} KB"
}

fun formatRelativeDate(timestampMs: Long): String {
    val now = System.currentTimeMillis()
    val diffDays = ((now - timestampMs) / 86_400_000L).toInt()
    return when {
        diffDays <= 0 -> "Today"
        diffDays == 1 -> "Yesterday"
        else -> SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(timestampMs))
    }
}
