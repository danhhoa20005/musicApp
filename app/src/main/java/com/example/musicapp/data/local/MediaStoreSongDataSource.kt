/** MusicApp: mô tả ngắn vai trò của file. */
package com.example.musicapp.data.local

import android.content.ContentUris
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import com.example.musicapp.domain.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val MIN_DURATION_MS = 5_000

// MediaStoreSongDataSource: đọc danh sách nhạc từ MediaStore.
class MediaStoreSongDataSource(
    private val context: Context
) {

    // loadSongs: lấy toàn bộ bài hát hợp lệ từ bộ nhớ máy.
    suspend fun loadSongs(): List<Song> = withContext(Dispatchers.IO) {
        val songs = mutableListOf<Song>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.DATE_ADDED
        )
        val selection =
            "${MediaStore.Audio.Media.IS_MUSIC}=1 AND ${MediaStore.Audio.Media.DURATION}>=?"
        val selectionArgs = arrayOf(MIN_DURATION_MS.toString())

        context.contentResolver.query(
            collection,
            projection,
            selection,
            selectionArgs,
            null
        )?.use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val durationIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val mimeIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
            val dateAddedIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idIndex)
                songs += Song(
                    id = id.toString(),
                    title = cursor.getString(titleIndex) ?: "Unknown",
                    artist = cursor.getString(artistIndex),
                    album = cursor.getString(albumIndex),
                    mediaUri = ContentUris.withAppendedId(collection, id).toString(),
                    durationMs = cursor.getLong(durationIndex),
                    mimeType = cursor.getString(mimeIndex),
                    dateAddedSec = cursor.getLong(dateAddedIndex)
                )
            }
        }

        songs
    }
}
