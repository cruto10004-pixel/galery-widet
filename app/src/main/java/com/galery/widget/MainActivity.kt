package com.galery.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val d = resources.displayMetrics.density
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding((24 * d).toInt(), (24 * d).toInt(), (24 * d).toInt(), (24 * d).toInt())
            setBackgroundColor(Color.WHITE)
        }
        root.addView(TextView(this).apply {
            text = "Фото-виджеты"
            textSize = 26f
            setTextColor(Color.BLACK)
            gravity = Gravity.CENTER
        })
        root.addView(TextView(this).apply {
            text = "Добавьте виджет на рабочий стол, выберите фото из галереи и форму: " +
                "круг, сердце, звезда и другие. Размер меняется растягиванием виджета. " +
                "Тап по виджету — сменить фото или форму."
            setPadding(0, (16 * d).toInt(), 0, (24 * d).toInt())
            gravity = Gravity.CENTER
        })
        root.addView(Button(this).apply {
            text = "Добавить виджет"
            setOnClickListener { pin() }
        })
        setContentView(root)
    }

    private fun pin() {
        val mgr = AppWidgetManager.getInstance(this)
        if (mgr.isRequestPinAppWidgetSupported) {
            mgr.requestPinAppWidget(ComponentName(this, PhotoWidgetProvider::class.java), null, null)
        } else {
            Toast.makeText(
                this, "Зажмите рабочий стол → Виджеты → Галерея виджетов", Toast.LENGTH_LONG
            ).show()
        }
    }
}
