/** MusicApp: mô tả ngắn vai trò của file. */
package com.example.musicapp.domain.model

// Artist: model nghiệp vụ cho hàng nghệ sĩ thuần Kotlin.
data class Artist(
    val name: String,
    val count: Int,
    val coverUrl: String? = null
)
