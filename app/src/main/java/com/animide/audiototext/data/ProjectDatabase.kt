package com.animide.audiototext.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.animide.audiototext.asr.TimedWord
import com.animide.audiototext.asr.TinyAsrNative
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.UUID

enum class SourceType(val value: String) {
    AUDIO("audio"),
    VIDEO("video"),
    RECORDING("recording");

    companion object {
        fun from(raw: String?): SourceType = entries.firstOrNull { it.value == raw } ?: AUDIO
    }
}

data class TranscriptionProject(
    val id: String,
    val title: String,
    val transcript: String,
    val words: List<TimedWord>,
    val languageCode: String,
    val languageName: String,
    val sourceType: SourceType,
    val audioFilePath: String,
    val durationMs: Long,
    val fileSizeBytes: Long,
    val createdAtMs: Long,
    val updatedAtMs: Long,
)

class ProjectRepository(private val context: Context) {
    private val dbHelper = ProjectDbHelper(context)
    private val _projects = MutableStateFlow<List<TranscriptionProject>>(emptyList())
    val projects: StateFlow<List<TranscriptionProject>> = _projects.asStateFlow()

    init {
        reload()
    }

    fun reload() {
        val list = mutableListOf<TranscriptionProject>()
        val db = dbHelper.readableDatabase
        db.query(
            TABLE,
            null,
            null,
            null,
            null,
            null,
            "created_at DESC",
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    TranscriptionProject(
                        id = c.getString(c.getColumnIndexOrThrow("id")),
                        title = c.getString(c.getColumnIndexOrThrow("title")),
                        transcript = c.getString(c.getColumnIndexOrThrow("transcript")),
                        words = TinyAsrNative.deserializeWords(c.getString(c.getColumnIndexOrThrow("words_json"))),
                        languageCode = c.getString(c.getColumnIndexOrThrow("lang_code")),
                        languageName = c.getString(c.getColumnIndexOrThrow("lang_name")),
                        sourceType = SourceType.from(c.getString(c.getColumnIndexOrThrow("source_type"))),
                        audioFilePath = c.getString(c.getColumnIndexOrThrow("audio_path")),
                        durationMs = c.getLong(c.getColumnIndexOrThrow("duration_ms")),
                        fileSizeBytes = c.getLong(c.getColumnIndexOrThrow("file_size")),
                        createdAtMs = c.getLong(c.getColumnIndexOrThrow("created_at")),
                        updatedAtMs = c.getLong(c.getColumnIndexOrThrow("updated_at")),
                    )
                )
            }
        }
        _projects.value = list
    }

    fun getById(id: String): TranscriptionProject? = _projects.value.firstOrNull { it.id == id }

    fun createProject(
        title: String,
        transcript: String,
        words: List<TimedWord>,
        languageCode: String,
        languageName: String,
        sourceType: SourceType,
        audioFilePath: String,
        durationMs: Long,
        fileSizeBytes: Long,
    ): TranscriptionProject {
        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        val project = TranscriptionProject(
            id = id,
            title = title.ifBlank { "Untitled_Recording" },
            transcript = transcript,
            words = words,
            languageCode = languageCode,
            languageName = languageName,
            sourceType = sourceType,
            audioFilePath = audioFilePath,
            durationMs = durationMs,
            fileSizeBytes = fileSizeBytes,
            createdAtMs = now,
            updatedAtMs = now,
        )

        val values = ContentValues().apply {
            put("id", project.id)
            put("title", project.title)
            put("transcript", project.transcript)
            put("words_json", TinyAsrNative.serializeWords(project.words))
            put("lang_code", project.languageCode)
            put("lang_name", project.languageName)
            put("source_type", project.sourceType.value)
            put("audio_path", project.audioFilePath)
            put("duration_ms", project.durationMs)
            put("file_size", project.fileSizeBytes)
            put("created_at", project.createdAtMs)
            put("updated_at", project.updatedAtMs)
        }
        dbHelper.writableDatabase.insertOrThrow(TABLE, null, values)
        reload()
        return project
    }

    fun updateTranscript(id: String, newTranscript: String) {
        val values = ContentValues().apply {
            put("transcript", newTranscript)
            put("updated_at", System.currentTimeMillis())
        }
        dbHelper.writableDatabase.update(TABLE, values, "id = ?", arrayOf(id))
        reload()
    }

    fun updateTranscriptionResult(
        id: String,
        newTranscript: String,
        newWords: List<TimedWord>,
        newLanguageCode: String,
        newLanguageName: String,
    ) {
        val values = ContentValues().apply {
            put("transcript", newTranscript)
            put("words_json", TinyAsrNative.serializeWords(newWords))
            put("lang_code", newLanguageCode)
            put("lang_name", newLanguageName)
            put("updated_at", System.currentTimeMillis())
        }
        dbHelper.writableDatabase.update(TABLE, values, "id = ?", arrayOf(id))
        reload()
    }

    fun renameProject(id: String, newTitle: String) {
        val clean = newTitle.trim()
        if (clean.isEmpty()) return
        val values = ContentValues().apply {
            put("title", clean)
            put("updated_at", System.currentTimeMillis())
        }
        dbHelper.writableDatabase.update(TABLE, values, "id = ?", arrayOf(id))
        reload()
    }

    fun deleteProject(id: String) {
        val existing = getById(id)
        dbHelper.writableDatabase.delete(TABLE, "id = ?", arrayOf(id))
        if (existing != null && existing.audioFilePath.startsWith(context.filesDir.absolutePath)) {
            runCatching { File(existing.audioFilePath).delete() }
        }
        reload()
    }

    companion object {
        private const val TABLE = "projects"
    }

    private class ProjectDbHelper(context: Context) :
        SQLiteOpenHelper(context, "audio_to_text.db", null, 1) {
        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE $TABLE (
                    id TEXT PRIMARY KEY,
                    title TEXT NOT NULL,
                    transcript TEXT NOT NULL,
                    words_json TEXT NOT NULL,
                    lang_code TEXT NOT NULL,
                    lang_name TEXT NOT NULL,
                    source_type TEXT NOT NULL,
                    audio_path TEXT NOT NULL,
                    duration_ms INTEGER NOT NULL,
                    file_size INTEGER NOT NULL,
                    created_at INTEGER NOT NULL,
                    updated_at INTEGER NOT NULL
                )
                """.trimIndent()
            )
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
    }
}
