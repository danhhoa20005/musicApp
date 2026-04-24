/** MusicApp: mô tả ngắn vai trò của file. */
package com.example.musicapp.domain.usecase

import com.example.musicapp.domain.repository.MusicRepository

// UpdateLastPlayedUseCase: lưu thời điểm phát gần nhất.
class UpdateLastPlayedUseCase(
    private val repository: MusicRepository
) {

    // invoke: ghi thời gian phát gần nhất.
    operator fun invoke(songId: String, playedAt: Long) {
        repository.updateLastPlayed(songId, playedAt)
    }
}
