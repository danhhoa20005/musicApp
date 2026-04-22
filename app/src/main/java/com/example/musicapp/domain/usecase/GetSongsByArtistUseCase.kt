package com.example.musicapp.domain.usecase

import com.example.musicapp.domain.repository.MusicRepository
import kotlinx.coroutines.flow.map

// GetSongsByArtistUseCase: lọc bài hát theo tên nghệ sĩ.
class GetSongsByArtistUseCase(
    private val repository: MusicRepository
) {

    // invoke: trả về flow bài hát của một nghệ sĩ.
    operator fun invoke(artistName: String) = repository.observeSongs(
        com.example.musicapp.domain.model.SongFilter.ALL
    ).map { songs ->
        songs.filter { it.artist == artistName }
    }
}
