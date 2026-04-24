/** MusicApp: mô tả ngắn vai trò của file. */
package com.example.musicapp.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.Player
import com.example.musicapp.domain.model.Song
import com.example.musicapp.domain.player.PlaybackState
import com.example.musicapp.domain.player.PlayerController
import com.example.musicapp.domain.usecase.UpdateFavoriteUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// NowPlayingViewModel: đồng bộ trạng thái bài đang phát cho UI.
class NowPlayingViewModel : ViewModel() {

    private var updateFavoriteUseCase: UpdateFavoriteUseCase? = null
    private var controllerJob: Job? = null

    private val _currentSong = MutableStateFlow<Song?>(null)
    val currentSong: StateFlow<Song?> = _currentSong.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _positionMs = MutableStateFlow(0)
    val positionMs: StateFlow<Int> = _positionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0)
    val durationMs: StateFlow<Int> = _durationMs.asStateFlow()

    private val _shuffleOn = MutableStateFlow(false)
    val shuffleOn: StateFlow<Boolean> = _shuffleOn.asStateFlow()

    private val _repeatMode = MutableStateFlow(Player.REPEAT_MODE_OFF)
    val repeatMode: StateFlow<Int> = _repeatMode.asStateFlow()

    private val _hasPrevious = MutableStateFlow(false)
    val hasPrevious: StateFlow<Boolean> = _hasPrevious.asStateFlow()

    private val _hasNext = MutableStateFlow(false)
    val hasNext: StateFlow<Boolean> = _hasNext.asStateFlow()

    // bindDependencies: nhận dependency thủ công từ UI một lần.
    fun bindDependencies(updateFavoriteUseCase: UpdateFavoriteUseCase) {
        this.updateFavoriteUseCase = updateFavoriteUseCase
    }

    // attachController: gắn hoặc tháo player controller để cập nhật trạng thái player.
    fun attachController(controller: PlayerController?) {
        controllerJob?.cancel()
        if (controller == null) {
            resetState()
            return
        }

        controllerJob = viewModelScope.launch {
            controller.playbackState.collect(::syncState)
        }
    }

    // toggleFavorite: đổi trạng thái yêu thích của bài hiện tại.
    fun toggleFavorite() {
        val song = _currentSong.value ?: return
        val newFavorite = !song.isFavorite
        updateFavoriteUseCase?.invoke(song.id, newFavorite)
        _currentSong.value = song.copy(isFavorite = newFavorite)
    }

    // onCleared: dọn collector khi ViewModel bị hủy.
    override fun onCleared() {
        controllerJob?.cancel()
        super.onCleared()
    }

    // resetState: đưa player state về trạng thái rỗng.
    private fun resetState() {
        syncState(PlaybackState())
    }

    // syncState: cập nhật lại toàn bộ state từ PlayerController.
    private fun syncState(state: PlaybackState) {
        _currentSong.value = state.currentSong
        _isPlaying.value = state.isPlaying
        _positionMs.value = state.positionMs
        _durationMs.value = state.durationMs
        _shuffleOn.value = state.shuffleOn
        _repeatMode.value = state.repeatMode
        _hasPrevious.value = state.hasPrevious
        _hasNext.value = state.hasNext
    }
}
