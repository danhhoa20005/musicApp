/** MusicApp: mô tả ngắn vai trò của file. */
package com.example.musicapp.domain.model

// Song: model nghiệp vụ đại diện cho một bài hát thuần Kotlin.
data class Song(
    val id: String,
    val title: String,
    val artist: String?,
    val album: String?,
    val mediaUri: String,
    val artworkUri: String? = null,
    val durationMs: Long = 0L,
    val mimeType: String? = null,
    val dateAddedSec: Long = 0L,
    val isFavorite: Boolean = false,
    val lastPlayedAt: Long = 0L
)
