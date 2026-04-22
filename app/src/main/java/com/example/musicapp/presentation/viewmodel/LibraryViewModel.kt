package com.example.musicapp.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.musicapp.domain.model.Artist
import com.example.musicapp.domain.usecase.GetArtistsUseCase
import com.example.musicapp.domain.usecase.RefreshLibraryUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// LibraryViewModel: giữ dữ liệu phần thư viện tổng quát.
@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModel : ViewModel() {

    private var refreshLibraryUseCase: RefreshLibraryUseCase? = null
    private val artistsSource = MutableStateFlow<GetArtistsUseCase?>(null)

    val artists: StateFlow<List<Artist>> = artistsSource
        .flatMapLatest { useCase -> useCase?.invoke() ?: MutableStateFlow(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // bindDependencies: nhận dependency thủ công từ UI một lần.
    fun bindDependencies(
        refreshLibraryUseCase: RefreshLibraryUseCase,
        getArtistsUseCase: GetArtistsUseCase
    ) {
        this.refreshLibraryUseCase = refreshLibraryUseCase
        if (artistsSource.value == null) {
            artistsSource.value = getArtistsUseCase
        }
    }

    // refresh: nạp lại dữ liệu thư viện cho các màn liên quan.
    fun refresh() {
        viewModelScope.launch {
            refreshLibraryUseCase?.invoke()
        }
    }
}
