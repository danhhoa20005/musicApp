/** MusicApp: mô tả ngắn vai trò của file. */
package com.example.musicapp.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.musicapp.domain.model.Song
import com.example.musicapp.domain.model.SongFilter
import com.example.musicapp.domain.repository.MusicRepository
import com.example.musicapp.domain.usecase.RefreshLibraryUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// SongListViewModel: quản lý danh sách bài hát theo từng tab.
@OptIn(ExperimentalCoroutinesApi::class)
class SongListViewModel : ViewModel() {

    private var refreshLibraryUseCase: RefreshLibraryUseCase? = null
    private val repositorySource = MutableStateFlow<MusicRepository?>(null)
    private val currentFilter = MutableStateFlow(SongFilter.ALL)

    val songs: StateFlow<List<Song>> = repositorySource
        .flatMapLatest { repository ->
            if (repository == null) MutableStateFlow(emptyList())
            else currentFilter.flatMapLatest(repository::observeSongs)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // bindDependencies: nhận dependency thủ công từ UI một lần.
    fun bindDependencies(
        refreshLibraryUseCase: RefreshLibraryUseCase,
        musicRepository: MusicRepository
    ) {
        this.refreshLibraryUseCase = refreshLibraryUseCase
        if (repositorySource.value == null) {
            repositorySource.value = musicRepository
        }
    }

    // setFilter: đổi bộ lọc đang hiển thị cho tab hiện tại.
    fun setFilter(filter: SongFilter) {
        currentFilter.value = filter
    }

    // refresh: đọc lại thư viện và tự cập nhật flow bài hát.
    fun refresh() {
        viewModelScope.launch {
            refreshLibraryUseCase?.invoke()
        }
    }
}
