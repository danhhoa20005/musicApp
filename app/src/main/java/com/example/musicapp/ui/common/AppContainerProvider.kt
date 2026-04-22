package com.example.musicapp.ui.common

import android.content.Context
import com.example.musicapp.di.AppContainer
import com.example.musicapp.di.appContainerInstance

// appContainer: lấy dependency container từ context hiện tại.
fun Context.appContainer(): AppContainer {
    return appContainerInstance(applicationContext)
}
