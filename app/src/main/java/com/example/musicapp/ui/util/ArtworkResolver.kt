/** MusicApp: mô tả ngắn vai trò của file. */
package com.example.musicapp.ui.util

import android.net.Uri
import com.example.musicapp.data.artist.ArtistCoverProvider
import com.example.musicapp.domain.model.Song

// ArtworkResolver: contract chọn ảnh bìa cho UI.
interface ArtworkResolver {

    // resolveArtwork: chọn nguồn ảnh phù hợp nhất cho UI.
    fun resolveArtwork(song: Song?, defaultCoverUrl: String? = null): Any?
}

// DefaultArtworkResolver: triển khai mặc định dùng ArtistCoverProvider.
data class DefaultArtworkResolver(
    private val artistCoverProvider: ArtistCoverProvider
) : ArtworkResolver {

    // resolveArtwork: ưu tiên ảnh nghệ sĩ rồi tới artwork bài hát.
    override fun resolveArtwork(song: Song?, defaultCoverUrl: String?): Any? {
        if (song == null) return defaultCoverUrl
        song.artist
            ?.let(artistCoverProvider::getCoverUrl)
            ?.let(Uri::parse)
            ?.let { return it }
        song.artworkUri
            ?.let(Uri::parse)
            ?.let { return it }
        return defaultCoverUrl
    }
}
