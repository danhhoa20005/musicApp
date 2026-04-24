/** MusicApp: mô tả ngắn vai trò của file. */
package com.example.musicapp.data.local

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import com.example.musicapp.data.provider.COLUMN_IS_FAVORITE
import com.example.musicapp.data.provider.COLUMN_LAST_PLAYED_AT
import com.example.musicapp.data.provider.COLUMN_SONG_ID
import com.example.musicapp.data.provider.songMetaContentUri

// SongPreferencesDataSource: truy cập metadata bài hát qua ContentProvider.
class SongPreferencesDataSource(
    context: Context
) {

    private val contentResolver = context.contentResolver

    // loadAllMeta: đọc toàn bộ meta đã lưu cho bài hát.
    fun loadAllMeta(): Map<String, Pair<Boolean, Long>> {
        val result = mutableMapOf<String, Pair<Boolean, Long>>()
        contentResolver.query(
            songMetaContentUri,
            arrayOf(COLUMN_SONG_ID, COLUMN_IS_FAVORITE, COLUMN_LAST_PLAYED_AT),
            null,
            null,
            null
        )?.use { cursor ->
            val songIdIndex = cursor.getColumnIndexOrThrow(COLUMN_SONG_ID)
            val favoriteIndex = cursor.getColumnIndexOrThrow(COLUMN_IS_FAVORITE)
            val lastPlayedIndex = cursor.getColumnIndexOrThrow(COLUMN_LAST_PLAYED_AT)

            while (cursor.moveToNext()) {
                val songId = cursor.getString(songIdIndex)
                val isFavorite = cursor.getInt(favoriteIndex) == 1
                val lastPlayedAt = cursor.getLong(lastPlayedIndex)
                result[songId] = isFavorite to lastPlayedAt
            }
        }
        return result
    }

    // setFavorite: lưu cờ yêu thích cho một bài hát.
    fun setFavorite(songId: String, isFavorite: Boolean) {
        upsertMeta(
            songId = songId,
            values = ContentValues().apply {
                put(COLUMN_IS_FAVORITE, if (isFavorite) 1 else 0)
            }
        )
    }

    // setLastPlayed: lưu thời điểm phát gần nhất cho một bài hát.
    fun setLastPlayed(songId: String, playedAt: Long) {
        upsertMeta(
            songId = songId,
            values = ContentValues().apply {
                put(COLUMN_LAST_PLAYED_AT, playedAt)
            }
        )
    }

    // upsertMeta: cập nhật record hiện có hoặc tạo mới nếu chưa tồn tại.
    private fun upsertMeta(songId: String, values: ContentValues) {
        val itemUri = Uri.withAppendedPath(songMetaContentUri, songId)
        val updated = contentResolver.update(itemUri, values, null, null)
        if (updated == 0) {
            val insertValues = ContentValues(values).apply {
                put(COLUMN_SONG_ID, songId)
            }
            contentResolver.insert(songMetaContentUri, insertValues)
        }
    }
}
