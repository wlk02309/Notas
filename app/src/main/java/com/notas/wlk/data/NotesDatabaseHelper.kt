package com.notas.wlk.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class NotesDatabaseHelper(
    context: Context,
    private val json: Json
) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    companion object {
        const val DB_NAME = "notas.db"
        private const val DB_VERSION = 1

        private const val TABLE_METADATA = "metadata"
        private const val COL_META_KEY = "key"
        private const val COL_META_VALUE = "value"

        const val META_SCHEMA_VERSION = "schema_version"
        const val META_UPDATED_AT = "updated_at"
        const val META_MIGRATION_DONE = "migration_done"

        private const val TABLE_LABELS = "labels"
        private const val COL_LABEL_POSITION = "position"
        private const val COL_LABEL_NAME = "name"

        private const val TABLE_NOTES = "notes"
        private const val COL_NOTE_ID = "id"
        private const val COL_NOTE_POSITION = "position"
        private const val COL_NOTE_TITLE = "title"
        private const val COL_NOTE_CONTENT = "content"
        private const val COL_NOTE_TYPE = "type"
        private const val COL_NOTE_CHECKLIST = "checklist_json"
        private const val COL_NOTE_COLOR = "color"
        private const val COL_NOTE_LABELS = "labels_json"
        private const val COL_NOTE_IS_PINNED = "is_pinned"
        private const val COL_NOTE_IS_ARCHIVED = "is_archived"
        private const val COL_NOTE_IS_TRASHED = "is_trashed"
        private const val COL_NOTE_TRASHED_AT = "trashed_at"
        private const val COL_NOTE_CREATED_AT = "created_at"
        private const val COL_NOTE_UPDATED_AT = "updated_at"
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_METADATA (
                $COL_META_KEY TEXT PRIMARY KEY,
                $COL_META_VALUE TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_LABELS (
                $COL_LABEL_POSITION INTEGER NOT NULL,
                $COL_LABEL_NAME TEXT PRIMARY KEY COLLATE NOCASE
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_NOTES (
                $COL_NOTE_ID TEXT PRIMARY KEY,
                $COL_NOTE_POSITION INTEGER NOT NULL,
                $COL_NOTE_TITLE TEXT NOT NULL,
                $COL_NOTE_CONTENT TEXT NOT NULL,
                $COL_NOTE_TYPE TEXT NOT NULL,
                $COL_NOTE_CHECKLIST TEXT NOT NULL,
                $COL_NOTE_COLOR TEXT NOT NULL,
                $COL_NOTE_LABELS TEXT NOT NULL,
                $COL_NOTE_IS_PINNED INTEGER NOT NULL DEFAULT 0,
                $COL_NOTE_IS_ARCHIVED INTEGER NOT NULL DEFAULT 0,
                $COL_NOTE_IS_TRASHED INTEGER NOT NULL DEFAULT 0,
                $COL_NOTE_TRASHED_AT TEXT,
                $COL_NOTE_CREATED_AT TEXT NOT NULL,
                $COL_NOTE_UPDATED_AT TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS idx_notes_position ON $TABLE_NOTES($COL_NOTE_POSITION)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Future schema migrations go here without dropping user notes
        onCreate(db)
    }

    fun isMigrationDone(): Boolean {
        val db = readableDatabase
        return db.query(
            TABLE_METADATA,
            arrayOf(COL_META_VALUE),
            "$COL_META_KEY = ?",
            arrayOf(META_MIGRATION_DONE),
            null,
            null,
            null
        ).use { cursor ->
            cursor.moveToFirst() && cursor.getString(0) == "1"
        }
    }

    fun markMigrationDone() {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_META_KEY, META_MIGRATION_DONE)
            put(COL_META_VALUE, "1")
        }
        db.insertWithOnConflict(TABLE_METADATA, null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun hasAnyNotes(): Boolean {
        val db = readableDatabase
        return db.rawQuery("SELECT 1 FROM $TABLE_NOTES LIMIT 1", null).use { cursor ->
            cursor.moveToFirst()
        }
    }

    fun readDatabase(): NotesDatabase {
        val db = readableDatabase

        var schemaVersion = 1
        var updatedAt = DateUtils.nowIso()
        db.query(TABLE_METADATA, arrayOf(COL_META_KEY, COL_META_VALUE), null, null, null, null, null)
            .use { cursor ->
                while (cursor.moveToNext()) {
                    when (cursor.getString(0)) {
                        META_SCHEMA_VERSION -> schemaVersion = cursor.getString(1).toIntOrNull() ?: 1
                        META_UPDATED_AT -> updatedAt = cursor.getString(1).ifBlank { updatedAt }
                    }
                }
            }

        val labels = ArrayList<String>()
        db.query(
            TABLE_LABELS,
            arrayOf(COL_LABEL_NAME),
            null,
            null,
            null,
            null,
            "$COL_LABEL_POSITION ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val name = cursor.getString(0)
                if (!name.isNullOrBlank()) labels.add(name)
            }
        }

        val notes = ArrayList<Note>()
        db.query(
            TABLE_NOTES,
            arrayOf(
                COL_NOTE_ID,
                COL_NOTE_TITLE,
                COL_NOTE_CONTENT,
                COL_NOTE_TYPE,
                COL_NOTE_CHECKLIST,
                COL_NOTE_COLOR,
                COL_NOTE_LABELS,
                COL_NOTE_IS_PINNED,
                COL_NOTE_IS_ARCHIVED,
                COL_NOTE_IS_TRASHED,
                COL_NOTE_TRASHED_AT,
                COL_NOTE_CREATED_AT,
                COL_NOTE_UPDATED_AT
            ),
            null,
            null,
            null,
            null,
            "$COL_NOTE_POSITION ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getString(0)
                val title = cursor.getString(1)
                val content = cursor.getString(2)
                val typeRaw = cursor.getString(3)
                val checklistRaw = cursor.getString(4)
                val colorRaw = cursor.getString(5)
                val labelsRaw = cursor.getString(6)
                val isPinned = cursor.getInt(7) != 0
                val isArchived = cursor.getInt(8) != 0
                val isTrashed = cursor.getInt(9) != 0
                val trashedAt = if (cursor.isNull(10)) null else cursor.getString(10)
                val createdAt = cursor.getString(11)
                val noteUpdatedAt = cursor.getString(12)

                val type = runCatching { NoteType.valueOf(typeRaw) }.getOrDefault(NoteType.TEXT)
                val color = runCatching { NoteColor.valueOf(colorRaw) }.getOrDefault(NoteColor.DEFAULT)
                val checklist = runCatching {
                    json.decodeFromString<List<ChecklistItem>>(checklistRaw)
                }.getOrDefault(emptyList())
                val noteLabels = runCatching {
                    json.decodeFromString<List<String>>(labelsRaw)
                }.getOrDefault(emptyList())

                notes.add(
                    Note(
                        id = id,
                        title = title,
                        content = content,
                        type = type,
                        checklist = checklist,
                        color = color,
                        labels = noteLabels,
                        isPinned = isPinned,
                        isArchived = isArchived,
                        isTrashed = isTrashed,
                        trashedAt = trashedAt,
                        createdAt = createdAt,
                        updatedAt = noteUpdatedAt
                    )
                )
            }
        }

        return NotesDatabase(
            schemaVersion = schemaVersion,
            updatedAt = updatedAt,
            labels = labels,
            notes = notes
        )
    }

    fun writeDatabase(database: NotesDatabase, markMigrated: Boolean = false) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            putMeta(db, META_SCHEMA_VERSION, database.schemaVersion.toString())
            putMeta(db, META_UPDATED_AT, database.updatedAt)
            if (markMigrated) {
                putMeta(db, META_MIGRATION_DONE, "1")
            }

            db.delete(TABLE_LABELS, null, null)
            database.labels.forEachIndexed { index, label ->
                val lv = ContentValues().apply {
                    put(COL_LABEL_POSITION, index)
                    put(COL_LABEL_NAME, label)
                }
                db.insertWithOnConflict(TABLE_LABELS, null, lv, SQLiteDatabase.CONFLICT_REPLACE)
            }

            db.delete(TABLE_NOTES, null, null)
            database.notes.forEachIndexed { index, note ->
                db.insertWithOnConflict(
                    TABLE_NOTES,
                    null,
                    noteToContentValues(note, index),
                    SQLiteDatabase.CONFLICT_REPLACE
                )
            }

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun upsertMergedDatabase(incoming: NotesDatabase): NotesDatabase {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val existingNotesById = LinkedHashMap<String, Pair<Int, String>>()
            var maxPosition = -1
            db.query(
                TABLE_NOTES,
                arrayOf(COL_NOTE_ID, COL_NOTE_POSITION, COL_NOTE_UPDATED_AT),
                null,
                null,
                null,
                null,
                "$COL_NOTE_POSITION ASC"
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getString(0)
                    val pos = cursor.getInt(1)
                    val upd = cursor.getString(2)
                    existingNotesById[id] = pos to upd
                    if (pos > maxPosition) maxPosition = pos
                }
            }

            incoming.notes.forEach { note ->
                val existing = existingNotesById[note.id]
                if (existing == null) {
                    maxPosition += 1
                    db.insertWithOnConflict(
                        TABLE_NOTES,
                        null,
                        noteToContentValues(note, maxPosition),
                        SQLiteDatabase.CONFLICT_REPLACE
                    )
                    existingNotesById[note.id] = maxPosition to note.updatedAt
                } else {
                    val (existingPos, existingUpdatedAt) = existing
                    if (DateUtils.parseIsoMillis(note.updatedAt) >= DateUtils.parseIsoMillis(existingUpdatedAt)) {
                        db.insertWithOnConflict(
                            TABLE_NOTES,
                            null,
                            noteToContentValues(note, existingPos),
                            SQLiteDatabase.CONFLICT_REPLACE
                        )
                    }
                }
            }

            val existingLabels = ArrayList<String>()
            db.query(TABLE_LABELS, arrayOf(COL_LABEL_NAME), null, null, null, null, "$COL_LABEL_POSITION ASC")
                .use { cursor ->
                    while (cursor.moveToNext()) {
                        existingLabels.add(cursor.getString(0))
                    }
                }
            val mergedLabels = (existingLabels + incoming.labels + incoming.notes.flatMap { it.labels })
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinctBy { it.lowercase() }

            db.delete(TABLE_LABELS, null, null)
            mergedLabels.forEachIndexed { index, label ->
                val lv = ContentValues().apply {
                    put(COL_LABEL_POSITION, index)
                    put(COL_LABEL_NAME, label)
                }
                db.insertWithOnConflict(TABLE_LABELS, null, lv, SQLiteDatabase.CONFLICT_REPLACE)
            }

            putMeta(db, META_UPDATED_AT, DateUtils.nowIso())
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return readDatabase()
    }

    private fun putMeta(db: SQLiteDatabase, key: String, value: String) {
        val values = ContentValues().apply {
            put(COL_META_KEY, key)
            put(COL_META_VALUE, value)
        }
        db.insertWithOnConflict(TABLE_METADATA, null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    private fun noteToContentValues(note: Note, position: Int): ContentValues =
        ContentValues().apply {
            put(COL_NOTE_ID, note.id)
            put(COL_NOTE_POSITION, position)
            put(COL_NOTE_TITLE, note.title)
            put(COL_NOTE_CONTENT, note.content)
            put(COL_NOTE_TYPE, note.type.name)
            put(COL_NOTE_CHECKLIST, json.encodeToString(note.checklist))
            put(COL_NOTE_COLOR, note.color.name)
            put(COL_NOTE_LABELS, json.encodeToString(note.labels))
            put(COL_NOTE_IS_PINNED, if (note.isPinned) 1 else 0)
            put(COL_NOTE_IS_ARCHIVED, if (note.isArchived) 1 else 0)
            put(COL_NOTE_IS_TRASHED, if (note.isTrashed) 1 else 0)
            if (note.trashedAt != null) put(COL_NOTE_TRASHED_AT, note.trashedAt) else putNull(COL_NOTE_TRASHED_AT)
            put(COL_NOTE_CREATED_AT, note.createdAt)
            put(COL_NOTE_UPDATED_AT, note.updatedAt)
        }
}
