package com.galery.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout

/** Экран настройки виджета: выбор фото из галереи и формы. */
class ConfigActivity : Activity() {
    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private lateinit var shape: WidgetShape
    private lateinit var preview: ImageView
    private val shapeButtons = mutableMapOf<WidgetShape, Button>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)
        widgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID
        )
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        shape = Store.shape(this, widgetId)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(32), dp(16), dp(16))
            setBackgroundColor(Color.WHITE)
        }
        preview = ImageView(this).apply { scaleType = ImageView.ScaleType.FIT_CENTER }
        root.addView(preview, LinearLayout.LayoutParams(-1, 0, 1f))

        val pick = Button(this).apply {
            text = "Выбрать фото из галереи"
            setOnClickListener { pickPhoto() }
        }
        root.addView(pick, LinearLayout.LayoutParams(-1, -2))

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        WidgetShape.values().forEach { s ->
            val b = Button(this).apply {
                text = s.title
                isAllCaps = false
                setOnClickListener { shape = s; refresh() }
            }
            shapeButtons[s] = b
            row.addView(b)
        }
        root.addView(HorizontalScrollView(this).apply { addView(row) })

        val done = Button(this).apply {
            text = "Готово"
            setOnClickListener { save() }
        }
        root.addView(done, LinearLayout.LayoutParams(-1, -2))

        setContentView(root)
        refresh()
    }

    private fun pickPhoto() {
        val i = Intent(Intent.ACTION_GET_CONTENT).apply {
            type = "image/*"
            addCategory(Intent.CATEGORY_OPENABLE)
        }
        @Suppress("DEPRECATION")
        startActivityForResult(Intent.createChooser(i, "Фото"), REQ_PICK)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val uri = data?.data
        if (requestCode == REQ_PICK && resultCode == RESULT_OK && uri != null) {
            Thread {
                val ok = try { Store.importPhoto(this, uri, widgetId) } catch (e: Exception) { false }
                runOnUiThread {
                    if (!ok) android.widget.Toast.makeText(this, "Не удалось открыть фото", android.widget.Toast.LENGTH_SHORT).show()
                    refresh()
                }
            }.start()
        }
    }

    private fun refresh() {
        preview.setImageBitmap(Store.render(Store.loadPhoto(this, widgetId), shape, 600, 600))
        shapeButtons.forEach { (s, b) -> b.alpha = if (s == shape) 1f else 0.5f }
    }

    private fun save() {
        Store.setShape(this, widgetId, shape)
        PhotoWidgetProvider.update(this, AppWidgetManager.getInstance(this), widgetId)
        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
        finish()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    companion object {
        private const val REQ_PICK = 1
    }
}
