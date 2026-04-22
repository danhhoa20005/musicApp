package com.example.musicapp.domain.usecase

import com.example.musicapp.domain.model.SongFilter
import com.example.musicapp.domain.repository.MusicRepository

// GetSongsUseCase: lấy danh sách bài hát theo bộ lọc.
class GetSongsUseCase(
    private val repository: MusicRepository
) {

    // invoke: trả về flow cho màn danh sách bài hát.
    operator fun invoke(filter: SongFilter) = repository.observeSongs(filter)
}
