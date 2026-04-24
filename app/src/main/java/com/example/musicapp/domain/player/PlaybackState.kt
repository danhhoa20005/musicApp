/** MusicApp: mô tả ngắn vai trò của file. */
package com.example.musicapp.domain.player

import androidx.media3.common.Player
import com.example.musicapp.domain.model.Song

// PlaybackState: trạng thái phát nhạc thuần cho presentation quan sát.
data class PlaybackState(
    val currentSong: Song? = null,
    val isPlaying: Boolean = false,
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val shuffleOn: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val hasPrevious: Boolean = false,
    val hasNext: Boolean = false
)
