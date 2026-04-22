package com.example.musicapp.di

import android.content.Context
import com.example.musicapp.data.artist.ArtistCoverProvider
import com.example.musicapp.data.artist.StaticArtistCoverProvider
import com.example.musicapp.data.local.MediaStoreSongDataSource
import com.example.musicapp.data.local.SongPreferencesDataSource
import com.example.musicapp.data.repository.MusicRepositoryImpl
import com.example.musicapp.domain.repository.MusicRepository
import com.example.musicapp.domain.usecase.GetArtistsUseCase
import com.example.musicapp.domain.usecase.GetSongsByArtistUseCase
import com.example.musicapp.domain.usecase.GetSongsUseCase
import com.example.musicapp.domain.usecase.RefreshLibraryUseCase
import com.example.musicapp.domain.usecase.UpdateFavoriteUseCase
import com.example.musicapp.domain.usecase.UpdateLastPlayedUseCase
import com.example.musicapp.player.DefaultPlaybackNotificationProvider
import com.example.musicapp.player.PlaybackNotificationProvider
import com.example.musicapp.ui.util.ArtworkResolver
import com.example.musicapp.ui.util.DefaultArtworkResolver

@Volatile
private var appContainerHolder: AppContainer? = null

// appContainerInstance: tạo một AppContainer duy nhất cho toàn app.
fun appContainerInstance(context: Context): AppContainer {
    return appContainerHolder ?: synchronized(AppContainer::class.java) {
        appContainerHolder ?: AppContainer(context.applicationContext).also {
            appContainerHolder = it
        }
    }
}

// AppContainer: gom dependency để presentation không tạo data source trực tiếp.
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    private val mediaStoreSongDataSource = MediaStoreSongDataSource(appContext)
    private val songPreferencesDataSource = SongPreferencesDataSource(appContext)

    val artistCoverProvider: ArtistCoverProvider = StaticArtistCoverProvider(
        defaultCoverUrl = "https://scontent.fhan5-11.fna.fbcdn.net/v/t39.30808-6/556039321_1421154148960264_6473840734220042421_n.jpg?_nc_cat=103&ccb=1-7&_nc_sid=6ee11a&_nc_eui2=AeFP1K7ihn4M8e2Qvn0cSPLpj6W4MSlqB9-PpbgxKWoH396wW-MjxLCwqWWTe1JLmPxfJUFspScu3G1UW-u5waMn&_nc_ohc=VVJ2p4Cee8UQ7kNvwE3rFlX&_nc_oc=Adls4ZfDUVNwWrEecfZWLfMtxLtHXmIAlGG-pu7zIhffj9SWvXbnHawhRhcqzlR6PuQ&_nc_zt=23&_nc_ht=scontent.fhan5-11.fna&_nc_gid=1r6JrW-FegqFC3PvuRy_zg&oh=00_AfjVUURfW3sWAVYt0jTevWofMgzz_AxBy7ZXFWijDHTPIA&oe=69177897",
        coverMap = mapOf(
            "HIEUTHUHAI" to "https://imgs.search.brave.com/CX5eYsJAtgAgjcFdR8qH9zyPPYX7Q37AnXW3840QjNg/rs:fit:500:0:1:0/g:ce/aHR0cHM6Ly9pMS5z/bmRjZG4uY29tL2Fy/dHdvcmtzLUtMUHFG/d3VYUDNpVnFSZzIt/dmd1am5nLXQxMDgw/eDEwODAuanBn",
            "Datmaniac" to "https://imgs.search.brave.com/csiV7UKhXVG41qLO0BziHjuiNXfiUN9uaWDGQP9rtxU/rs:fit:500:0:1:0/g:ce/aHR0cHM6Ly9pLnl0/aW1nLmNvbS92aS9P/SWhwYjdYRnc3OC9t/cWRlZmF1bHQuanBn",
            "J97" to "https://imgs.search.brave.com/iG9NVCEOmyZzZfYo91IArwnGSd4ehl1QmikBUEwmibs/rs:fit:860:0:0:0/g:ce/aHR0cHM6Ly9rZW5o/MTRjZG4uY29tLzIw/MzMzNjg1NDM4OTYz/MzAyNC8yMDI1LzYv/NS81MDQxMzQ4OTgx/MjgyMzg2MzQ2Nzkx/NzA0NTU1NjUxODI3/Nzc1MzIzMTkzOW4t/MTc0OTA4Nzc1MDg1/MjYwNDMzOTgxMi0x/NzQ5MDg5NTQxOTQz/LTE3NDkwODk1NDIx/MTYxNzA1MjY0NTU1/LmpwZWc",
            "SOOBIN" to "https://imgs.search.brave.com/-YVd-wANAM8nCEXv1cUzjF7b1td_oaZRjAK8Xvq401I/rs:fit:860:0:0:0/g:ce/aHR0cHM6Ly9rZW5o/MTRjZG4uY29tLzIw/MzMzNjg1NDM4OTYz/MzAyNC8yMDI1LzIv/MjAvNDcwMjQ1MTM5/MTE1MzM3NjU3NjE0/ODU3MjY2NDkwOTUz/NTkxNDIxODAyNjVu/LTE3NDAwMjg5Nzcy/NTQ3NzczMzE0MjUt/MTc0MDAzNDI5MDky/Ni0xNzQwMDM0Mjkx/MjExMjE5NjYyNjYz/LmpwZw"
        )
    )

    val artworkResolver: ArtworkResolver = DefaultArtworkResolver(artistCoverProvider)
    val playbackNotificationProvider: PlaybackNotificationProvider =
        DefaultPlaybackNotificationProvider()

    val musicRepository: MusicRepository = MusicRepositoryImpl(
        songDataSource = mediaStoreSongDataSource,
        metaDataSource = songPreferencesDataSource,
        artistCoverProvider = artistCoverProvider
    )

    val refreshLibraryUseCase = RefreshLibraryUseCase(musicRepository)
    val getSongsUseCase = GetSongsUseCase(musicRepository)
    val getArtistsUseCase = GetArtistsUseCase(musicRepository)
    val getSongsByArtistUseCase = GetSongsByArtistUseCase(musicRepository)
    val updateFavoriteUseCase = UpdateFavoriteUseCase(musicRepository)
    val updateLastPlayedUseCase = UpdateLastPlayedUseCase(musicRepository)
}
