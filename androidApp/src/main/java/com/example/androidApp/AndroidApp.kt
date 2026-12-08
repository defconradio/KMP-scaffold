package com.example.androidApp

import android.app.Application
import com.example.shared.di.initKoin
import com.example.shared.di.initLogger
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger

class AndroidApp : Application() {
    override fun onCreate() {
        super.onCreate()

        initLogger(isDebug = BuildConfig.DEBUG)

        initKoin {
            if (BuildConfig.DEBUG) {
                androidLogger()
            }
            androidContext(this@AndroidApp)
        }
    }
}
