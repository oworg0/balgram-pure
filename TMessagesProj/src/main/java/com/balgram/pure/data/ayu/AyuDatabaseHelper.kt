package com.balgram.pure.data.ayu

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.telegram.messenger.FileLog

/**
 * Isolated SQLite database for AyuGram features (balgram_ayu.db).
 * Never alters stock Telegram SQLite databases.
 */
class AyuDatabaseHelper private constructor(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

    data class DeletedMessageRecord(
        val id: Long,
        val account: Int,
        val dialogId: Long,
        val msgId: Int,
        val fromId: Long,
        val text: String,
        val caption: String,
        val mediaPath: String,
        val mediaMime: String,
        val mediaSize: Long,
        val originalDate: Int,
        val deletedAt: Long,
        val rawTl: ByteArray? = null
    )

    data class EditRevisionRecord(
        val id: Long,
        val account: Int,
        val dialogId: Long,
        val msgId: Int,
        val fromId: Long,
        val text: String,
        val revisionDate: Int,
        val savedAt: Long
    )

    data class DbStats(
        val deletedCount: Long,
        val editedCount: Long,
        val activityCount: Long,
        val readDatesCount: Long
    )

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_DELETED (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                account INTEGER NOT NULL,
                dialog_id INTEGER NOT NULL,
                msg_id INTEGER NOT NULL,
                from_id INTEGER NOT NULL DEFAULT 0,
                text TEXT NOT NULL DEFAULT '',
                caption TEXT NOT NULL DEFAULT '',
                media_path TEXT NOT NULL DEFAULT '',
                media_mime TEXT NOT NULL DEFAULT '',
                media_size INTEGER NOT NULL DEFAULT 0,
                original_date INTEGER NOT NULL DEFAULT 0,
                deleted_at INTEGER NOT NULL,
                raw_tl BLOB,
                UNIQUE(account, dialog_id, msg_id) ON CONFLICT REPLACE
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_deleted_lookup ON $TABLE_DELETED(account, dialog_id, msg_id)")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_EDITED (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                account INTEGER NOT NULL,
                dialog_id INTEGER NOT NULL,
                msg_id INTEGER NOT NULL,
                from_id INTEGER NOT NULL DEFAULT 0,
                revision_text TEXT NOT NULL DEFAULT '',
                revision_date INTEGER NOT NULL DEFAULT 0,
                saved_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_edited_lookup ON $TABLE_EDITED(account, dialog_id, msg_id)")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_ACTIVITY (
                account INTEGER NOT NULL,
                user_id INTEGER NOT NULL,
                last_seen INTEGER NOT NULL,
                updated_at INTEGER NOT NULL,
                PRIMARY KEY(account, user_id)
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_READ_DATES (
                account INTEGER NOT NULL,
                dialog_id INTEGER NOT NULL,
                msg_id INTEGER NOT NULL,
                read_date INTEGER NOT NULL,
                PRIMARY KEY(account, dialog_id, msg_id)
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        onCreate(db)
    }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        try {
            db.enableWriteAheadLogging()
        } catch (t: Throwable) {
            FileLog.e("AyuDB enableWAL failed", t)
        }
    }

    // --- Deleted messages ---

    fun saveDeletedMessage(
        account: Int,
        dialogId: Long,
        msgId: Int,
        fromId: Long,
        text: String,
        caption: String,
        mediaPath: String,
        mediaMime: String,
        mediaSize: Long,
        originalDate: Int,
        deletedAt: Long = System.currentTimeMillis() / 1000L,
        rawTl: ByteArray? = null
    ) {
        try {
            val cv = ContentValues().apply {
                put("account", account)
                put("dialog_id", dialogId)
                put("msg_id", msgId)
                put("from_id", fromId)
                put("text", text)
                put("caption", caption)
                put("media_path", mediaPath)
                put("media_mime", mediaMime)
                put("media_size", mediaSize)
                put("original_date", originalDate)
                put("deleted_at", deletedAt)
                if (rawTl != null) put("raw_tl", rawTl)
            }
            writableDatabase.insertWithOnConflict(TABLE_DELETED, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        } catch (t: Throwable) {
            FileLog.e("AyuDB saveDeletedMessage error", t)
        }
    }

    fun getDeletedMessage(account: Int, dialogId: Long, msgId: Int): DeletedMessageRecord? {
        var cursor: Cursor? = null
        return try {
            cursor = readableDatabase.rawQuery(
                "SELECT id, account, dialog_id, msg_id, from_id, text, caption, media_path, media_mime, media_size, original_date, deleted_at FROM $TABLE_DELETED WHERE account=? AND dialog_id=? AND msg_id=? LIMIT 1",
                arrayOf(account.toString(), dialogId.toString(), msgId.toString())
            )
            if (cursor.moveToFirst()) readDeletedRecord(cursor) else null
        } catch (t: Throwable) {
            FileLog.e("AyuDB getDeletedMessage error", t)
            null
        } finally {
            cursor?.close()
        }
    }

    fun getDeletedMessageIdsForDialog(account: Int, dialogId: Long): Set<Int> {
        val result = HashSet<Int>()
        var cursor: Cursor? = null
        try {
            cursor = readableDatabase.rawQuery(
                "SELECT msg_id FROM $TABLE_DELETED WHERE account=? AND dialog_id=?",
                arrayOf(account.toString(), dialogId.toString())
            )
            while (cursor.moveToNext()) {
                result.add(cursor.getInt(0))
            }
        } catch (t: Throwable) {
            FileLog.e("AyuDB getDeletedMessageIdsForDialog error", t)
        } finally {
            cursor?.close()
        }
        return result
    }

    fun getDeletedMessageRawTl(account: Int, dialogId: Long, msgId: Int): ByteArray? {
        var cursor: Cursor? = null
        return try {
            cursor = readableDatabase.rawQuery(
                "SELECT raw_tl FROM $TABLE_DELETED WHERE account=? AND dialog_id=? AND msg_id=? LIMIT 1",
                arrayOf(account.toString(), dialogId.toString(), msgId.toString())
            )
            if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getBlob(0) else null
        } catch (t: Throwable) {
            FileLog.e("AyuDB getDeletedMessageRawTl error", t)
            null
        } finally {
            cursor?.close()
        }
    }

    fun getDeletedMessagesForDialog(account: Int, dialogId: Long): List<DeletedMessageRecord> {
        val result = ArrayList<DeletedMessageRecord>()
        var cursor: Cursor? = null
        try {
            cursor = readableDatabase.rawQuery(
                "SELECT id, account, dialog_id, msg_id, from_id, text, caption, media_path, media_mime, media_size, original_date, deleted_at, raw_tl FROM $TABLE_DELETED WHERE account=? AND dialog_id=? ORDER BY msg_id DESC",
                arrayOf(account.toString(), dialogId.toString())
            )
            while (cursor.moveToNext()) {
                result.add(readDeletedRecord(cursor, includeRawTl = true))
            }
        } catch (t: Throwable) {
            FileLog.e("AyuDB getDeletedMessagesForDialog error", t)
        } finally {
            cursor?.close()
        }
        return result
    }

    private fun readDeletedRecord(c: Cursor, includeRawTl: Boolean = false): DeletedMessageRecord {
        val rawTl = if (includeRawTl && c.columnCount > 12 && !c.isNull(12)) {
            try {
                c.getBlob(12)
            } catch (_: Throwable) {
                null
            }
        } else {
            null
        }
        return DeletedMessageRecord(
            id = c.getLong(0),
            account = c.getInt(1),
            dialogId = c.getLong(2),
            msgId = c.getInt(3),
            fromId = c.getLong(4),
            text = c.getString(5) ?: "",
            caption = c.getString(6) ?: "",
            mediaPath = c.getString(7) ?: "",
            mediaMime = c.getString(8) ?: "",
            mediaSize = c.getLong(9),
            originalDate = c.getInt(10),
            deletedAt = c.getLong(11),
            rawTl = rawTl
        )
    }

    // --- Edited messages ---

    fun getLatestEditText(account: Int, dialogId: Long, msgId: Int): String? {
        var cursor: Cursor? = null
        return try {
            cursor = readableDatabase.rawQuery(
                "SELECT revision_text FROM $TABLE_EDITED WHERE account=? AND dialog_id=? AND msg_id=? ORDER BY id DESC LIMIT 1",
                arrayOf(account.toString(), dialogId.toString(), msgId.toString())
            )
            if (cursor.moveToFirst()) cursor.getString(0) else null
        } catch (t: Throwable) {
            FileLog.e("AyuDB getLatestEditText error", t)
            null
        } finally {
            cursor?.close()
        }
    }

    fun getEditHistoryCount(account: Int, dialogId: Long, msgId: Int): Int {
        var cursor: Cursor? = null
        return try {
            cursor = readableDatabase.rawQuery(
                "SELECT COUNT(*) FROM $TABLE_EDITED WHERE account=? AND dialog_id=? AND msg_id=?",
                arrayOf(account.toString(), dialogId.toString(), msgId.toString())
            )
            if (cursor.moveToFirst()) cursor.getInt(0) else 0
        } catch (t: Throwable) {
            0
        } finally {
            cursor?.close()
        }
    }

    fun saveEditRevision(
        account: Int,
        dialogId: Long,
        msgId: Int,
        fromId: Long,
        revisionText: String,
        revisionDate: Int,
        savedAt: Long = System.currentTimeMillis() / 1000L
    ) {
        try {
            val latest = getLatestEditText(account, dialogId, msgId)
            if (latest != null && latest == revisionText) {
                return
            }
            val cv = ContentValues().apply {
                put("account", account)
                put("dialog_id", dialogId)
                put("msg_id", msgId)
                put("from_id", fromId)
                put("revision_text", revisionText)
                put("revision_date", revisionDate)
                put("saved_at", savedAt)
            }
            writableDatabase.insert(TABLE_EDITED, null, cv)
        } catch (t: Throwable) {
            FileLog.e("AyuDB saveEditRevision error", t)
        }
    }

    fun getEditHistory(account: Int, dialogId: Long, msgId: Int): List<EditRevisionRecord> {
        val list = ArrayList<EditRevisionRecord>()
        var cursor: Cursor? = null
        try {
            cursor = readableDatabase.rawQuery(
                "SELECT id, account, dialog_id, msg_id, from_id, revision_text, revision_date, saved_at FROM $TABLE_EDITED WHERE account=? AND dialog_id=? AND msg_id=? ORDER BY id ASC",
                arrayOf(account.toString(), dialogId.toString(), msgId.toString())
            )
            while (cursor.moveToNext()) {
                list.add(
                    EditRevisionRecord(
                        id = cursor.getLong(0),
                        account = cursor.getInt(1),
                        dialogId = cursor.getLong(2),
                        msgId = cursor.getInt(3),
                        fromId = cursor.getLong(4),
                        text = cursor.getString(5) ?: "",
                        revisionDate = cursor.getInt(6),
                        savedAt = cursor.getLong(7)
                    )
                )
            }
        } catch (t: Throwable) {
            FileLog.e("AyuDB getEditHistory error", t)
        } finally {
            cursor?.close()
        }
        return list
    }

    // --- User activity (last seen) ---

    fun saveLastSeen(account: Int, userId: Long, lastSeen: Int) {
        if (userId <= 0 || lastSeen <= 0) return
        try {
            val cv = ContentValues().apply {
                put("account", account)
                put("user_id", userId)
                put("last_seen", lastSeen)
                put("updated_at", System.currentTimeMillis() / 1000L)
            }
            writableDatabase.insertWithOnConflict(TABLE_ACTIVITY, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        } catch (t: Throwable) {
            FileLog.e("AyuDB saveLastSeen error", t)
        }
    }

    fun getLastSeen(account: Int, userId: Long): Int {
        var cursor: Cursor? = null
        return try {
            cursor = readableDatabase.rawQuery(
                "SELECT last_seen FROM $TABLE_ACTIVITY WHERE account=? AND user_id=? LIMIT 1",
                arrayOf(account.toString(), userId.toString())
            )
            if (cursor.moveToFirst()) cursor.getInt(0) else 0
        } catch (t: Throwable) {
            0
        } finally {
            cursor?.close()
        }
    }

    // --- Read dates ---

    fun saveReadDate(account: Int, dialogId: Long, msgId: Int, readDate: Int) {
        if (msgId <= 0 || readDate <= 0) return
        try {
            val cv = ContentValues().apply {
                put("account", account)
                put("dialog_id", dialogId)
                put("msg_id", msgId)
                put("read_date", readDate)
            }
            writableDatabase.insertWithOnConflict(TABLE_READ_DATES, null, cv, SQLiteDatabase.CONFLICT_IGNORE)
        } catch (t: Throwable) {
            FileLog.e("AyuDB saveReadDate error", t)
        }
    }

    fun getReadDate(account: Int, dialogId: Long, msgId: Int): Int {
        var cursor: Cursor? = null
        return try {
            cursor = readableDatabase.rawQuery(
                "SELECT read_date FROM $TABLE_READ_DATES WHERE account=? AND dialog_id=? AND msg_id=? LIMIT 1",
                arrayOf(account.toString(), dialogId.toString(), msgId.toString())
            )
            if (cursor.moveToFirst()) cursor.getInt(0) else 0
        } catch (t: Throwable) {
            0
        } finally {
            cursor?.close()
        }
    }

    // --- Stats & maintenance ---

    fun getStats(): DbStats {
        return DbStats(
            deletedCount = countTable(TABLE_DELETED),
            editedCount = countTable(TABLE_EDITED),
            activityCount = countTable(TABLE_ACTIVITY),
            readDatesCount = countTable(TABLE_READ_DATES)
        )
    }

    private fun countTable(table: String): Long {
        var cursor: Cursor? = null
        return try {
            cursor = readableDatabase.rawQuery("SELECT COUNT(*) FROM $table", null)
            if (cursor.moveToFirst()) cursor.getLong(0) else 0L
        } catch (t: Throwable) {
            0L
        } finally {
            cursor?.close()
        }
    }

    fun clearAll() {
        try {
            val db = writableDatabase
            db.delete(TABLE_DELETED, null, null)
            db.delete(TABLE_EDITED, null, null)
            db.delete(TABLE_ACTIVITY, null, null)
            db.delete(TABLE_READ_DATES, null, null)
        } catch (t: Throwable) {
            FileLog.e("AyuDB clearAll error", t)
        }
    }

    fun clearDeleted() {
        try {
            writableDatabase.delete(TABLE_DELETED, null, null)
        } catch (t: Throwable) {
            FileLog.e("AyuDB clearDeleted error", t)
        }
    }

    fun clearEdited() {
        try {
            writableDatabase.delete(TABLE_EDITED, null, null)
        } catch (t: Throwable) {
            FileLog.e("AyuDB clearEdited error", t)
        }
    }

    companion object {
        const val DB_NAME = "balgram_ayu.db"
        private const val DB_VERSION = 1

        private const val TABLE_DELETED = "deleted_messages"
        private const val TABLE_EDITED = "edited_messages"
        private const val TABLE_ACTIVITY = "user_activity"
        private const val TABLE_READ_DATES = "read_dates"

        @Volatile
        private var instance: AyuDatabaseHelper? = null

        @JvmStatic
        fun getInstance(context: Context): AyuDatabaseHelper {
            val current = instance
            if (current != null) return current
            return synchronized(this) {
                instance ?: AyuDatabaseHelper(context).also { instance = it }
            }
        }
    }
}
