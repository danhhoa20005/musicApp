# MusicApp - Tong Quan He Thong

## 1) Muc tieu ung dung
MusicApp la ung dung Android phat nhac local (doc du lieu tu MediaStore), ho tro:
- Danh sach bai hat: tat ca, yeu thich, gan day.
- Danh sach nghe si (gom nhom tu metadata bai hat).
- Phat nhac nen bang `MusicService` + ExoPlayer.
- Dieu khien player o mini bottom sheet va full player.
- Luu metadata bo sung (`isFavorite`, `lastPlayedAt`) qua ContentProvider/SQLite.

## 2) Cau truc thu muc chinh
- `app/src/main/java/com/example/musicapp/ui`: man hinh va adapter.
- `app/src/main/java/com/example/musicapp/presentation/viewmodel`: ViewModel giao tiep UI.
- `app/src/main/java/com/example/musicapp/domain`: model, repository interface, usecase, player contract.
- `app/src/main/java/com/example/musicapp/data`: datasource local + repository implementation + provider.
- `app/src/main/java/com/example/musicapp/player`: service phat nhac va notification.
- `app/src/main/java/com/example/musicapp/di`: `AppContainer` (manual dependency injection).

## 3) Kien truc tong the
Ung dung di theo huong clean architecture don gian:
- UI layer: Fragment/Activity + Adapter.
- Presentation layer: ViewModel xu ly state.
- Domain layer: UseCase + contract (`MusicRepository`, `PlayerController`).
- Data layer: truy cap MediaStore, SQLite metadata, repo implementation.
- Player layer: `MusicService` quan ly ExoPlayer va phat state qua `StateFlow`.

## 4) Luong khoi tao app
1. `SplashActivity` hien splash roi mo `MainActivity`.
2. `MainActivity`:
   - bind dependency cho ViewModel.
   - xin runtime permission (`READ_MEDIA_AUDIO`/`READ_EXTERNAL_STORAGE`, `POST_NOTIFICATIONS`).
   - bind `MusicService` va set `PlayerController` vao `ServiceConnectionViewModel` + `NowPlayingViewModel`.
   - khoi tao `NowPlayingBottomSheetController`.
3. `LibraryFragment` refresh du lieu va bat dau collect artists/songs.

## 5) Luong du lieu bai hat
1. `LibraryViewModel.refresh()` goi `RefreshLibraryUseCase`.
2. `RefreshLibraryUseCase` -> `MusicRepository.refreshLibrary()`.
3. `MusicRepositoryImpl`:
   - lay danh sach nhac tu `MediaStoreSongDataSource`.
   - lay metadata bo sung tu `SongPreferencesDataSource` (qua `SongMetaContentProvider`).
   - merge thanh `songsState` (`MutableStateFlow<List<Song>>`).
4. Cac usecase `GetSongsUseCase`, `GetArtistsUseCase`, `GetSongsByArtistUseCase` doc tu flow nay de cap nhat UI realtime.

## 6) Luong phat nhac
1. User bam bai hat o `SongListFragment` / `ArtistFragment`.
2. UI goi `controller.setPlaylist(..., playNow = true)`.
3. `MusicService` map `Song` -> `MediaItem`, set vao ExoPlayer, `prepare()` va `play()`.
4. `MusicService` lang nghe callback player:
   - cap nhat `PlaybackState` (`currentSong`, `isPlaying`, `position`, `duration`, `shuffle`, `repeat`...).
   - cap nhat `lastPlayedAt` qua `UpdateLastPlayedUseCase` khi chuyen bai.
   - dong bo notification foreground.
5. `NowPlayingViewModel` collect `playbackState` de update mini player + full player.

## 7) Vai tro class quan trong
- `MainActivity`: host navigation + bind service + quan ly bottom sheet.
- `NowPlayingBottomSheetController`: mini-player va animation khi mo/rut sheet.
- `LibraryFragment`: tab songs + hang artist + swipe refresh.
- `SongListFragment`: hien danh sach theo `SongFilter`.
- `ArtistFragment`: hien bai hat cua 1 nghe si.
- `PlayerFragment`: full player (seek, play/pause, next/prev, shuffle, repeat, favorite).
- `MusicService`: implementation `PlayerController`, quan ly ExoPlayer/MediaSession/notification.
- `MusicRepositoryImpl`: nguon du lieu trung tam cho songs/artists + metadata update.
- `AppContainer`: noi khoi tao va cap dependency cho toan app.

## 8) State chinh duoc chia se
- `ServiceConnectionViewModel`: giu `PlayerController?` (co/khong service).
- `NowPlayingViewModel`: state player hien tai cho UI.
- `SongListViewModel`: state list bai hat theo filter.
- `LibraryViewModel`: state artists + trigger refresh.
- `ArtistSongsViewModel`: state bai hat theo ten nghe si.

## 9) Quy uoc code hien tai
- Da them ghi chu o dau file Kotlin (`GHI_CHU_FILE_MUSICAPP`).
- Da them dong ghi chu ngay truoc cac ham `fun` de de trace nhanh.
- DI dang manual (khong dung Hilt/Koin), de debug va hoc tap.

## 10) Huong mo rong de xuat
- Them test cho repository + viewmodel (unit test co y nghia).
- Tach URL cover hardcode ra config/json.
- Them handling cho denied permission (UI fallback ro rang).
- Ho tro queue management nang cao (repeat all, remove/add from queue).
- Can nhac migrate sang Room cho metadata neu can truy van phuc tap hon.

## 11) Cach doc code nhanh (onboarding 10 phut)
1. Doc `MainActivity` + `NowPlayingBottomSheetController` de hieu khung UI.
2. Doc `LibraryFragment`, `SongListFragment`, `ArtistFragment` de hieu luong danh sach.
3. Doc `NowPlayingViewModel` + `ServiceConnectionViewModel` de hieu state.
4. Doc `MusicService` de hieu luong playback.
5. Doc `MusicRepositoryImpl` + datasource/provider de hieu du lieu.
6. Doc `AppContainer` de thay dependency map toan he thong.

