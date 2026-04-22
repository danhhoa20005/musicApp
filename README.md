# ProMusic

Ứng dụng nghe nhạc Android viết bằng Kotlin, xây dựng theo hướng Clean Architecture, dùng `Flow`, `ViewBinding`, `ListAdapter`, manual DI và tách layer rõ giữa `data`, `domain`, `presentation`.

Project tập trung vào 3 mục tiêu chính:
- Phát nhạc cục bộ từ `MediaStore`
- Tổ chức code sạch, dễ bảo trì, dễ học
- Thể hiện cách dùng các Android component quan trọng như `Service`, `Broadcast Receiver`, `Content Provider`

## Demo Nhanh

- Splash screen riêng khi mở app
- Library gồm tab bài hát và danh sách artist
- Player dạng bottom sheet + màn full player
- Phát nhạc nền bằng `Foreground Service`
- Lưu metadata bài hát như `favorite` và `lastPlayedAt`

## Tính Năng Chính

- Quét bài hát từ bộ nhớ máy qua `MediaStore`
- Hiển thị danh sách bài hát và danh sách nghệ sĩ
- Phát, tạm dừng, next, previous, shuffle, repeat
- Mini player và full player đồng bộ trạng thái
- Đánh dấu yêu thích bài hát
- Lưu thời gian phát gần nhất
- Giao diện dark style thống nhất

## Kiến Trúc

Project được tách theo hướng Clean Architecture:

### 1. `domain`
Chứa logic nghiệp vụ thuần:
- `model`: model như `Song`, `Artist`
- `repository`: contract như `MusicRepository`
- `usecase`: các use case như `GetSongsUseCase`, `GetArtistsUseCase`
- `player`: contract player như `PlayerController`, `PlaybackState`

### 2. `data`
Chứa phần triển khai dữ liệu:
- `local`: đọc dữ liệu local từ `MediaStore`, metadata local
- `repository`: `MusicRepositoryImpl`
- `provider`: `SongMetaContentProvider`
- `artist`: nguồn cover artist

### 3. `presentation`
Chứa state và logic hiển thị:
- `viewmodel`: `LibraryViewModel`, `SongListViewModel`, `ArtistSongsViewModel`, `NowPlayingViewModel`, `ServiceConnectionViewModel`

### 4. `ui`
Chứa Activity, Fragment, Adapter, util giao diện:
- `splash`
- `main`
- `library`
- `song`
- `artist`
- `player`

### 5. `di`
Manual DI qua `AppContainer`, không dùng Hilt/Koin.

## Android Components Đã Dùng

### 1. Service
Project có sử dụng `MusicService`:
- File: [MusicService.kt](app/src/main/java/com/example/musicapp/player/MusicService.kt)
- Vai trò: phát nhạc nền, giữ playback khi UI thay đổi
- Loại service: `Foreground Service` + `Bound Service`

Lý do dùng:
- Phát nhạc cần chạy nền
- Cần notification media
- UI có thể bind để điều khiển player

### 2. Broadcast Receiver
Project có dùng `MediaButtonReceiver`:
- Khai báo trong `AndroidManifest.xml`
- Nhận media button từ tai nghe hoặc lock screen

### 3. Content Provider
Project có tự implement `Content Provider`:
- File: [SongMetaContentProvider.kt](app/src/main/java/com/example/musicapp/data/provider/SongMetaContentProvider.kt)
- Dùng để quản lý metadata bài hát như:
  - `favorite`
  - `lastPlayedAt`

Provider hỗ trợ:
- `query()`
- `insert()`
- `update()`
- `delete()`
- `getType()`

URI đang dùng:
- `content://com.example.musicapp.songmeta.provider/song_meta`
- `content://com.example.musicapp.songmeta.provider/song_meta/{songId}`

## Luồng Dữ Liệu

Luồng chính của project:

1. `UI` gửi action tới `ViewModel`
2. `ViewModel` gọi `UseCase`
3. `UseCase` gọi `MusicRepository`
4. `MusicRepositoryImpl` lấy dữ liệu từ `MediaStoreSongDataSource` hoặc `SongPreferencesDataSource`
5. Kết quả trả ngược về `ViewModel` qua `Flow/StateFlow`
6. `UI` collect state và render

Luồng phát nhạc:

1. `MainActivity` bind tới `MusicService`
2. `ServiceConnectionViewModel` giữ `PlayerController`
3. `NowPlayingViewModel` nhận controller
4. `Fragment` điều khiển playback thông qua `ViewModel`

## Cấu Trúc Thư Mục

```text
musicApp/
├── app/
│   ├── src/main/java/com/example/musicapp/
│   │   ├── data/
│   │   │   ├── artist/
│   │   │   ├── local/
│   │   │   ├── provider/
│   │   │   └── repository/
│   │   ├── di/
│   │   ├── domain/
│   │   │   ├── model/
│   │   │   ├── player/
│   │   │   ├── repository/
│   │   │   └── usecase/
│   │   ├── player/
│   │   ├── presentation/
│   │   │   └── viewmodel/
│   │   └── ui/
│   │       ├── artist/
│   │       ├── library/
│   │       ├── main/
│   │       ├── player/
│   │       ├── song/
│   │       ├── splash/
│   │       └── util/
│   └── src/main/res/
└── README.md
```

## Công Nghệ Sử Dụng

- Kotlin
- Android ViewBinding
- Kotlin Coroutines + Flow
- StateFlow
- RecyclerView + ListAdapter
- Navigation Component
- Media3 ExoPlayer
- Foreground Service
- Content Provider
- Glide
- Material Components

## Kỹ Thuật Đã Áp Dụng

- Manual DI với `AppContainer`
- `Repository` interface + `RepositoryImpl`
- Tách `PlayerController` thành contract riêng
- Hạn chế phụ thuộc Android framework trong `domain`
- Hạn chế `object` và bỏ cách đặt tên kiểu `Factory`
- Ghi chú ngắn gọn ở đầu file và đầu hàm quan trọng

## Cách Chạy Project

### Yêu cầu

- Android Studio mới
- JDK 17
- Android SDK:
  - `compileSdk = 36`
  - `minSdk = 29`
  - `targetSdk = 36`

### Build

```bash
./gradlew :app:assembleDebug
```

### Chạy trên máy/emulator

1. Mở project bằng Android Studio
2. Đồng bộ Gradle
3. Chọn thiết bị Android
4. Run module `app`

## Quyền Ứng Dụng

Project hiện dùng các quyền:

- `READ_MEDIA_AUDIO`
- `READ_EXTERNAL_STORAGE` với Android cũ
- `POST_NOTIFICATIONS`
- `FOREGROUND_SERVICE`
- `FOREGROUND_SERVICE_MEDIA_PLAYBACK`
- `INTERNET`

## File Quan Trọng

- [AppContainer.kt](app/src/main/java/com/example/musicapp/di/AppContainer.kt)
- [MusicRepository.kt](app/src/main/java/com/example/musicapp/domain/repository/MusicRepository.kt)
- [MusicRepositoryImpl.kt](app/src/main/java/com/example/musicapp/data/repository/MusicRepositoryImpl.kt)
- [MusicService.kt](app/src/main/java/com/example/musicapp/player/MusicService.kt)
- [SongMetaContentProvider.kt](app/src/main/java/com/example/musicapp/data/provider/SongMetaContentProvider.kt)
- [MainActivity.kt](app/src/main/java/com/example/musicapp/ui/main/MainActivity.kt)
- [SplashActivity.kt](app/src/main/java/com/example/musicapp/ui/splash/SplashActivity.kt)

## Điểm Nổi Bật Của Project

- Không chỉ là app nghe nhạc đơn giản mà còn là project học kiến trúc
- Có đủ 3 Android component quan trọng:
  - `Service`
  - `Broadcast Receiver`
  - `Content Provider`
- Phù hợp để học:
  - Clean Architecture
  - Media playback
  - Manual DI
  - Flow và StateFlow

## Hướng Phát Triển Tiếp

- Tìm kiếm bài hát
- Danh sách phát playlist
- Room cho dữ liệu local nâng cao
- Unit test cho use case và repository
- Instrumentation test cho UI
- Điều khiển media từ notification nâng cao hơn

## Ảnh Minh Họa

Bạn có thể thêm ảnh chụp màn hình tại đây sau khi push lên GitHub:

```md
## Screenshots

![Splash](docs/screenshots/splash.png)
![Library](docs/screenshots/library.png)
![Player](docs/screenshots/player.png)
```

## Tác Giả

Project được hoàn thiện theo hướng code sạch, dễ đọc, dễ demo và phù hợp để đưa lên GitHub làm project Android học tập.
