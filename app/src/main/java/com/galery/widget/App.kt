package com.galery.widget

import android.app.Application
import com.google.android.material.color.DynamicColors

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        // Material You: цвета из обоев (Android 12+), иначе — базовая палитра Material 3
        DynamicColors.applyToActivitiesIfAvailable(this)
    }
}
