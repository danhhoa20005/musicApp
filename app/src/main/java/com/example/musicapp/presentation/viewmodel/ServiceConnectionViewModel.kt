/** MusicApp: mô tả ngắn vai trò của file. */
package com.example.musicapp.presentation.viewmodel

import androidx.lifecycle.ViewModel
import com.example.musicapp.domain.player.PlayerController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// ServiceConnectionViewModel: giữ PlayerController dùng chung giữa các màn.
class ServiceConnectionViewModel : ViewModel() {

    private val _controller = MutableStateFlow<PlayerController?>(null)
    val controller: StateFlow<PlayerController?> = _controller.asStateFlow()

    // set: cập nhật controller hiện đang bind.
    fun set(controller: PlayerController?) {
        _controller.value = controller
    }
}
