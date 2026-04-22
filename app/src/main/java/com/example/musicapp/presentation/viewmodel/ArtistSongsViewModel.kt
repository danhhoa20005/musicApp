package com.example.musicapp.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.musicapp.domain.model.Song
import com.example.musicapp.domain.usecase.GetSongsByArtistUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

// ArtistSongsViewModel: giữ danh sách bài của một nghệ sĩ.
@OptIn(ExperimentalCoroutinesApi::class)
class ArtistSongsViewModel : ViewModel() {

    private val artistName = MutableStateFlow("")
    private val songsByArtistUseCase = MutableStateFlow<GetSongsByArtistUseCase?>(null)

    val songs: StateFlow<List<Song>> = songsByArtistUseCase
        .flatMapLatest { useCase ->
            if (useCase == null) MutableStateFlow(emptyList())
            else artistName.flatMapLatest(useCase::invoke)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // bindDependencies: nhận dependency thủ công từ UI một lần.
    fun bindDependencies(getSongsByArtistUseCase: GetSongsByArtistUseCase) {
        if (songsByArtistUseCase.value == null) {
            songsByArtistUseCase.value = getSongsByArtistUseCase
        }
    }

    // setArtistName: chọn nghệ sĩ cần theo dõi.
    fun setArtistName(value: String) {
        artistName.value = value
    }
}
