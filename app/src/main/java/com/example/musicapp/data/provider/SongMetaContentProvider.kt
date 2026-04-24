/** MusicApp: mô tả ngắn vai trò của file. */
package com.example.musicapp.data.provider

import android.content.ContentProvider
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.UriMatcher
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.net.Uri

const val SONG_META_AUTHORITY = "com.example.musicapp.songmeta.provider"
const val SONG_META_PATH = "song_meta"
const val SONG_META_TABLE = "song_meta"
const val SONG_META_DIR = 1
const val SONG_META_ITEM = 2
const val COLUMN_SONG_ID = "song_id"
const val COLUMN_IS_FAVORITE = "is_favorite"
const val COLUMN_LAST_PLAYED_AT = "last_played_at"

val songMetaContentUri: Uri = Uri.parse("content://$SONG_META_AUTHORITY/$SONG_META_PATH")

private val songMetaUriMatcher = UriMatcher(UriMatcher.NO_MATCH).apply {
    addURI(SONG_META_AUTHORITY, SONG_META_PATH, SONG_META_DIR)
    addURI(SONG_META_AUTHORITY, "$SONG_META_PATH/*", SONG_META_ITEM)
}

// SongMetaDatabaseHelper: quản lý SQLite cho metadata bài hát.
class SongMetaDatabaseHelper(context: Context) : SQLiteOpenHelper(
    context,
    "song_meta.db",
    null,
    1
) {

    // onCreate: tạo bảng metadata cho bài hát.
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $SONG_META_TABLE (
                $COLUMN_SONG_ID TEXT PRIMARY KEY,
                $COLUMN_IS_FAVORITE INTEGER NOT NULL DEFAULT 0,
                $COLUMN_LAST_PLAYED_AT INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
    }

    // onUpgrade: chưa cần migration vì DB mới chỉ có 1 version.
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
}

// SongMetaContentProvider: cung cấp CRUD metadata bài hát qua ContentResolver.
class SongMetaContentProvider : ContentProvider() {

    private var databaseHelper: SongMetaDatabaseHelper? = null

    // onCreate: khởi tạo database helper cho provider.
    override fun onCreate(): Boolean {
        val appContext = context?.applicationContext ?: return false
        databaseHelper = SongMetaDatabaseHelper(appContext)
        return true
    }

    // query: đọc một hoặc nhiều record metadata.
    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor {
        val database = databaseHelper?.readableDatabase ?: error("Provider not ready")
        val (resolvedSelection, resolvedArgs) = resolveSelection(uri, selection, selectionArgs)
        return database.query(
            SONG_META_TABLE,
            projection,
            resolvedSelection,
            resolvedArgs,
            null,
            null,
            sortOrder
        ).apply {
            setNotificationUri(context?.contentResolver, songMetaContentUri)
        }
    }

    // insert: thêm mới hoặc upsert metadata cho bài hát.
    override fun insert(uri: Uri, values: ContentValues?): Uri {
        require(songMetaUriMatcher.match(uri) == SONG_META_DIR) { "Unsupported uri: $uri" }
        val safeValues = ContentValues(values ?: ContentValues())
        val songId = safeValues.getAsString(COLUMN_SONG_ID)
            ?: error("Missing $COLUMN_SONG_ID")

        if (!safeValues.containsKey(COLUMN_IS_FAVORITE)) {
            safeValues.put(COLUMN_IS_FAVORITE, 0)
        }
        if (!safeValues.containsKey(COLUMN_LAST_PLAYED_AT)) {
            safeValues.put(COLUMN_LAST_PLAYED_AT, 0L)
        }

        val database = databaseHelper?.writableDatabase ?: error("Provider not ready")
        database.insertWithOnConflict(
            SONG_META_TABLE,
            null,
            safeValues,
            SQLiteDatabase.CONFLICT_REPLACE
        )
        notifyChange()
        return Uri.withAppendedPath(songMetaContentUri, songId)
    }

    // update: cập nhật metadata theo uri tổng hoặc uri item.
    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?
    ): Int {
        val database = databaseHelper?.writableDatabase ?: error("Provider not ready")
        val (resolvedSelection, resolvedArgs) = resolveSelection(uri, selection, selectionArgs)
        val updated = database.update(
            SONG_META_TABLE,
            values,
            resolvedSelection,
            resolvedArgs
        )
        if (updated > 0) notifyChange()
        return updated
    }

    // delete: xóa metadata theo uri tổng hoặc uri item.
    override fun delete(
        uri: Uri,
        selection: String?,
        selectionArgs: Array<out String>?
    ): Int {
        val database = databaseHelper?.writableDatabase ?: error("Provider not ready")
        val (resolvedSelection, resolvedArgs) = resolveSelection(uri, selection, selectionArgs)
        val deleted = database.delete(
            SONG_META_TABLE,
            resolvedSelection,
            resolvedArgs
        )
        if (deleted > 0) notifyChange()
        return deleted
    }

    // getType: trả MIME type theo kiểu uri đang truy cập.
    override fun getType(uri: Uri): String {
        return when (songMetaUriMatcher.match(uri)) {
            SONG_META_DIR -> "vnd.android.cursor.dir/vnd.$SONG_META_AUTHORITY.$SONG_META_PATH"
            SONG_META_ITEM -> "vnd.android.cursor.item/vnd.$SONG_META_AUTHORITY.$SONG_META_PATH"
            else -> error("Unsupported uri: $uri")
        }
    }

    // resolveSelection: ghép điều kiện cho uri item nếu cần.
    private fun resolveSelection(
        uri: Uri,
        selection: String?,
        selectionArgs: Array<out String>?
    ): Pair<String?, Array<String>?> {
        return when (songMetaUriMatcher.match(uri)) {
            SONG_META_DIR -> selection to selectionArgs?.let { arrayOf(*it) }
            SONG_META_ITEM -> {
                val songId = uri.lastPathSegment ?: ""
                val itemSelection = buildString {
                    append("$COLUMN_SONG_ID=?")
                    if (!selection.isNullOrBlank()) {
                        append(" AND ($selection)")
                    }
                }
                val itemArgs = mutableListOf<String>(songId).apply {
                    selectionArgs?.forEach { add(it) }
                }.toTypedArray()
                itemSelection to itemArgs
            }
            else -> error("Unsupported uri: $uri")
        }
    }

    // notifyChange: báo cho ContentResolver biết dữ liệu đã đổi.
    private fun notifyChange() {
        context?.contentResolver?.notifyChange(songMetaContentUri, null)
    }
}
