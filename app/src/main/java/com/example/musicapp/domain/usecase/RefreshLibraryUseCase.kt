/** MusicApp: mô tả ngắn vai trò của file. */
package com.example.musicapp.domain.usecase

import com.example.musicapp.domain.repository.MusicRepository

// RefreshLibraryUseCase: nạp lại dữ liệu thư viện.
class RefreshLibraryUseCase(
    private val repository: MusicRepository
) {

    // invoke: yêu cầu repository đọc lại nguồn dữ liệu.
    suspend operator fun invoke() {
        repository.refreshLibrary()
    }
}
