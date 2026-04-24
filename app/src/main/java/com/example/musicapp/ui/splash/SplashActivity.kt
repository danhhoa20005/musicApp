/** MusicApp: mô tả ngắn vai trò của file. */
package com.example.musicapp.ui.splash

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.example.musicapp.databinding.ActivitySplashBinding
import com.example.musicapp.ui.main.MainActivity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// SplashActivity: màn khởi động đầu tiên trước khi vào MainActivity.
class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding

    // onCreate: dựng splash đơn giản và chuyển màn sau thời gian ngắn.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        openMainScreen()
    }

    // openMainScreen: giữ splash ngắn rồi chuyển sang màn chính.
    private fun openMainScreen() {
        lifecycleScope.launch {
            delay(1200)
            startActivity(Intent(this@SplashActivity, MainActivity::class.java))
            finish()
        }
    }
}
