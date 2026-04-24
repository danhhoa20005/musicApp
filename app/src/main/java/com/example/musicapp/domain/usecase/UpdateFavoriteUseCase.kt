/** MusicApp: mô tả ngắn vai trò của file. */
package com.example.musicapp.domain.usecase

import com.example.musicapp.domain.repository.MusicRepository

// UpdateFavoriteUseCase: cập nhật trạng thái yêu thích cho bài hát.
class UpdateFavoriteUseCase(
    private val repository: MusicRepository
) {

    // invoke: đổi trạng thái yêu thích trong repository.
    operator fun invoke(songId: String, isFavorite: Boolean) {
        repository.updateFavorite(songId, isFavorite)
    }
}
