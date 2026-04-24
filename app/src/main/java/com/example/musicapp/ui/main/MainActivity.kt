/** MusicApp: mô tả ngắn vai trò của file. */
package com.example.musicapp.ui.main

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.IBinder
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.navigation.fragment.NavHostFragment
import com.example.musicapp.R
import com.example.musicapp.databinding.ActivityMainBinding
import com.example.musicapp.di.appContainerInstance
import com.example.musicapp.domain.player.PlayerController
import com.example.musicapp.player.MusicService
import com.example.musicapp.presentation.viewmodel.NowPlayingViewModel
import com.example.musicapp.presentation.viewmodel.ServiceConnectionViewModel

// MainActivity: chứa navigation và điều khiển bind MusicService.
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private val serviceVM: ServiceConnectionViewModel by viewModels()
    private val nowVM: NowPlayingViewModel by viewModels()

    private var isBound = false
    private lateinit var bottomSheetController: NowPlayingBottomSheetController

    // serviceConnection: nhận callback khi service được bind hoặc unbind.
    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            val localBinder = binder as? MusicService.LocalBinder ?: return
            val controller: PlayerController = localBinder.getService()
            isBound = true
            serviceVM.set(controller)
            nowVM.attachController(controller)
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            isBound = false
            serviceVM.set(null)
            nowVM.attachController(null)
        }
    }

    // permissionLauncher: xin quyền đọc nhạc và thông báo khi cần.
    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }

    // onCreate: dựng UI, xin quyền và bind service phát nhạc.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        bindDependencies()

        WindowCompat.setDecorFitsSystemWindows(window, false)
        ViewCompat.setOnApplyWindowInsetsListener(binding.navHost) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.updatePadding(top = systemBars.top, bottom = 0)
            insets
        }

        (supportFragmentManager.findFragmentById(R.id.navHost) as NavHostFragment).navController

        requestRuntimePermissions()
        bindPlayerService()

        bottomSheetController = NowPlayingBottomSheetController(
            activity = this,
            binding = binding,
            nowVM = nowVM,
            serviceVM = serviceVM
        )
        bottomSheetController.init()
    }

    // bindDependencies: tiêm tay dependency từ AppContainer vào ViewModel.
    private fun bindDependencies() {
        nowVM.bindDependencies(appContainerInstance(this).updateFavoriteUseCase)
    }

    // requestRuntimePermissions: gom quyền theo phiên bản Android.
    private fun requestRuntimePermissions() {
        val permissions = mutableListOf<String>()
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            permissions += android.Manifest.permission.READ_MEDIA_AUDIO
            permissions += android.Manifest.permission.POST_NOTIFICATIONS
        } else {
            permissions += android.Manifest.permission.READ_EXTERNAL_STORAGE
        }
        if (permissions.isNotEmpty()) {
            permissionLauncher.launch(permissions.toTypedArray())
        }
    }

    // bindPlayerService: kết nối activity với MusicService.
    private fun bindPlayerService() {
        bindService(
            Intent(this, MusicService::class.java),
            serviceConnection,
            Context.BIND_AUTO_CREATE
        )
    }

    // expandNowPlaying: cho fragment yêu cầu mở full player.
    fun expandNowPlaying() {
        bottomSheetController.expand()
    }

    // onDestroy: tháo service và dọn state dùng chung.
    override fun onDestroy() {
        if (isBound) {
            unbindService(serviceConnection)
        }
        serviceVM.set(null)
        nowVM.attachController(null)
        super.onDestroy()
    }
}
