/** MusicApp: mô tả ngắn vai trò của file. */
package com.example.musicapp.data.repository

import com.example.musicapp.data.artist.ArtistCoverProvider
import com.example.musicapp.data.local.MediaStoreSongDataSource
import com.example.musicapp.data.local.SongPreferencesDataSource
import com.example.musicapp.domain.model.Artist
import com.example.musicapp.domain.model.Song
import com.example.musicapp.domain.model.SongFilter
import com.example.musicapp.domain.repository.MusicRepository
import java.text.Normalizer
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

// MusicRepositoryImpl: implementation của MusicRepository cho nguồn local.
class MusicRepositoryImpl(
    private val songDataSource: MediaStoreSongDataSource,
    private val metaDataSource: SongPreferencesDataSource,
    private val artistCoverProvider: ArtistCoverProvider
) : MusicRepository {

    private val songsState = MutableStateFlow<List<Song>>(emptyList())

    // observeSongs: trả về flow bài hát đã lọc và sắp xếp.
    override fun observeSongs(filter: SongFilter): Flow<List<Song>> = songsState.map { songs ->
        when (filter) {
            SongFilter.ALL -> songs.sortedByDescending { it.dateAddedSec }
            SongFilter.FAVORITE -> songs
                .filter { it.isFavorite }
                .sortedByDescending { it.dateAddedSec }
            SongFilter.RECENT -> songs
                .filter { it.lastPlayedAt > 0L }
                .sortedByDescending { it.lastPlayedAt }
        }
    }

    // observeSongsByArtist: lọc bài hát theo nghệ sĩ từ cache hiện tại.
    override fun observeSongsByArtist(artistName: String): Flow<List<Song>> = songsState.map { songs ->
        songs
            .filter { song -> song.artist == artistName }
            .sortedByDescending { it.dateAddedSec }
    }

    // observeArtists: trả về flow nghệ sĩ đã gom nhóm từ danh sách bài hát.
    override fun observeArtists(): Flow<List<Artist>> = songsState.map(::buildArtists)

    // refreshLibrary: nạp lại danh sách bài hát và ghép meta đã lưu.
    override suspend fun refreshLibrary() {
        val songs = songDataSource.loadSongs()
        val meta = metaDataSource.loadAllMeta()
        songsState.value = songs.map { song ->
            val info = meta[song.id]
            if (info == null) {
                song
            } else {
                song.copy(
                    isFavorite = info.first,
                    lastPlayedAt = info.second
                )
            }
        }
    }

    // updateFavorite: cập nhật cache và lưu cục bộ trạng thái yêu thích.
    override fun updateFavorite(songId: String, isFavorite: Boolean) {
        songsState.update { songs ->
            songs.map { song ->
                if (song.id == songId) song.copy(isFavorite = isFavorite) else song
            }
        }
        metaDataSource.setFavorite(songId, isFavorite)
    }

    // updateLastPlayed: cập nhật cache và lưu cục bộ thời điểm phát.
    override fun updateLastPlayed(songId: String, playedAt: Long) {
        songsState.update { songs ->
            songs.map { song ->
                if (song.id == songId) song.copy(lastPlayedAt = playedAt) else song
            }
        }
        metaDataSource.setLastPlayed(songId, playedAt)
    }

    // buildArtists: gom nhóm bài hát thành danh sách nghệ sĩ hiển thị.
    private fun buildArtists(songs: List<Song>): List<Artist> {
        val invalidNames = setOf("unknown", "<unknown>")

        return songs
            .mapNotNull { song ->
                song.artist?.trim()?.takeIf { it.isNotEmpty() }
            }
            .groupBy(::normalizeName)
            .mapNotNull { (_, names) ->
                val displayName = names.groupingBy { it }.eachCount()
                    .maxByOrNull { it.value }
                    ?.key
                    ?: return@mapNotNull null

                if (displayName.lowercase(Locale.ROOT) in invalidNames) {
                    return@mapNotNull null
                }

                Artist(
                    name = displayName,
                    count = names.size,
                    coverUrl = artistCoverProvider.getCoverUrl(displayName)
                )
            }
            .sortedByDescending { it.count }
            .take(12)
    }

    // normalizeName: chuẩn hóa tên nghệ sĩ để gom nhóm ổn định hơn.
    private fun normalizeName(name: String): String {
        val lowered = name.trim().lowercase(Locale.ROOT)
        val nfd = Normalizer.normalize(lowered, Normalizer.Form.NFD)
        return nfd
            .replace("\\p{M}+".toRegex(), "")
            .replace("\\s+".toRegex(), " ")
    }
}
