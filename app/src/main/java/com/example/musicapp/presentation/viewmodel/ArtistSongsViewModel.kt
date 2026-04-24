/** MusicApp: mô tả ngắn vai trò của file. */
package com.example.musicapp.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.musicapp.domain.model.Song
import com.example.musicapp.domain.repository.MusicRepository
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
    private val repositorySource = MutableStateFlow<MusicRepository?>(null)

    val songs: StateFlow<List<Song>> = repositorySource
        .flatMapLatest { repository ->
            if (repository == null) MutableStateFlow(emptyList())
            else artistName.flatMapLatest(repository::observeSongsByArtist)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // bindDependencies: nhận dependency thủ công từ UI một lần.
    fun bindDependencies(musicRepository: MusicRepository) {
        if (repositorySource.value == null) {
            repositorySource.value = musicRepository
        }
    }

    // setArtistName: chọn nghệ sĩ cần theo dõi.
    fun setArtistName(value: String) {
        artistName.value = value
    }
}
