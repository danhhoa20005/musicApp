/** MusicApp: mô tả ngắn vai trò của file. */
package com.example.musicapp.domain.repository

import com.example.musicapp.domain.model.Artist
import com.example.musicapp.domain.model.Song
import com.example.musicapp.domain.model.SongFilter
import kotlinx.coroutines.flow.Flow

// MusicRepository: hợp đồng giữa domain và data.
interface MusicRepository {

    // observeSongs: trả về luồng bài hát theo filter.
    fun observeSongs(filter: SongFilter): Flow<List<Song>>

    // observeSongsByArtist: trả về luồng bài hát của một nghệ sĩ cụ thể.
    fun observeSongsByArtist(artistName: String): Flow<List<Song>>

    // observeArtists: trả về luồng nghệ sĩ đã tổng hợp.
    fun observeArtists(): Flow<List<Artist>>

    // refreshLibrary: đọc lại thư viện từ nguồn cục bộ.
    suspend fun refreshLibrary()

    // updateFavorite: lưu trạng thái yêu thích.
    fun updateFavorite(songId: String, isFavorite: Boolean)

    // updateLastPlayed: lưu thời điểm phát gần nhất.
    fun updateLastPlayed(songId: String, playedAt: Long)
}
