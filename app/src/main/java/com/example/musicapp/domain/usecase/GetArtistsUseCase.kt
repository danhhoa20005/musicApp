package com.example.musicapp.domain.usecase

import com.example.musicapp.domain.repository.MusicRepository

// GetArtistsUseCase: lấy danh sách nghệ sĩ cho màn thư viện.
class GetArtistsUseCase(
    private val repository: MusicRepository
) {

    // invoke: trả về flow nghệ sĩ đã tổng hợp.
    operator fun invoke() = repository.observeArtists()
}
