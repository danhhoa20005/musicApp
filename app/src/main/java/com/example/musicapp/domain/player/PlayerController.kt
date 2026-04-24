/** MusicApp: mô tả ngắn vai trò của file. */
package com.example.musicapp.domain.player

import com.example.musicapp.domain.model.Song
import kotlinx.coroutines.flow.StateFlow

// PlayerController: contract điều khiển player để presentation không biết Android service.
interface PlayerController {

    // playbackState: luồng trạng thái phát nhạc dùng chung cho UI.
    val playbackState: StateFlow<PlaybackState>

    // setPlaylist: nạp playlist mới vào player.
    fun setPlaylist(list: List<Song>, startIndex: Int = 0, playNow: Boolean = false)

    // play: tiếp tục phát nhạc.
    fun play()

    // pause: tạm dừng nhạc.
    fun pause()

    // toggle: đổi giữa phát và dừng.
    fun toggle()

    // next: chuyển sang bài tiếp theo.
    fun next()

    // previous: chuyển về bài trước.
    fun previous()

    // seekTo: tua tới vị trí mili giây chỉ định.
    fun seekTo(ms: Int)

    // toggleShuffle: bật hoặc tắt shuffle.
    fun toggleShuffle()

    // toggleRepeatOne: bật hoặc tắt repeat một bài.
    fun toggleRepeatOne()
}
