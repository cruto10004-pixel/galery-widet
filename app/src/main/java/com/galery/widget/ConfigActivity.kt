package com.galery.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.color.MaterialColors
import com.google.android.material.progressindicator.LinearProgressIndicator
import com.google.android.material.snackbar.Snackbar
import androidx.appcompat.content.res.AppCompatResources

/** Экран настройки виджета: фото из галереи + форма. */
class ConfigActivity : AppCompatActivity() {
    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private lateinit var shape: WidgetShape
    private lateinit var preview: MorphShapeView
    private lateinit var progress: LinearProgressIndicator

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
        setContentView(R.layout.activity_config)
        shape = Store.shape(this, widgetId)

        preview = findViewById(R.id.preview)
        progress = findViewById(R.id.progress)
        preview.placeholderColor =
            MaterialColors.getColor(this, R.attr.colorSecondaryContainer, 0xFFCCCCCC.toInt())
        preview.placeholderIcon = AppCompatResources.getDrawable(this, R.drawable.ic_photo)?.mutate()?.also {
            it.setTint(MaterialColors.getColor(this, R.attr.colorOnSecondaryContainer, 0xFF333333.toInt()))
        }
        preview.setShape(shape, animate = false)
        preview.setPhoto(Store.loadPhoto(this, widgetId), animate = false)

        findViewById<com.google.android.material.appbar.MaterialToolbar>(R.id.toolbar)
            .setNavigationOnClickListener { finish() }

        // Чипы форм: выбор запускает морфинг контура
        val group = findViewById<ChipGroup>(R.id.chips)
        WidgetShape.values().forEachIndexed { i, s ->
            val chip = layoutInflater.inflate(R.layout.item_chip, group, false) as Chip
            chip.id = View.generateViewId()
            chip.text = s.title
            chip.tag = s
            group.addView(chip)
            if (s == shape) chip.isChecked = true
            chip.staggerIn(250L + 40L * i, offsetDp = 12f)
        }
        group.setOnCheckedStateChangeListener { g, ids ->
            val chip = ids.firstOrNull()?.let { g.findViewById<Chip>(it) } ?: return@setOnCheckedStateChangeListener
            shape = chip.tag as WidgetShape
            preview.setShape(shape)
            preview.pop(0.96f)
        }

        findViewById<View>(R.id.pick).setOnClickListener {
            it.springPop(0.92f)
            pickPhoto()
        }
        findViewById<View>(R.id.done).setOnClickListener { finishWithPulse(it) }

        // Появление: превью выезжает, кнопки поднимаются
        findViewById<View>(R.id.previewCard).staggerIn(0)
        findViewById<View>(R.id.actions).staggerIn(300)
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
            progress.visibility = View.VISIBLE
            Thread {
                val ok = try { Store.importPhoto(this, uri, widgetId) } catch (e: Exception) { false }
                val bmp = if (ok) Store.loadPhoto(this, widgetId) else null
                runOnUiThread {
                    progress.visibility = View.INVISIBLE
                    if (bmp != null) {
                        preview.setPhoto(bmp)   // кросс-фейд
                        preview.pop(0.9f)       // пружинный отскок
                    } else {
                        Snackbar.make(findViewById(R.id.previewCard), "Не удалось открыть фото", Snackbar.LENGTH_SHORT).show()
                    }
                }
            }.start()
        }
    }

    /** «Готово»: превью пружинит, затем сохраняем и закрываем с анимацией. */
    private fun finishWithPulse(button: View) {
        button.isEnabled = false
        preview.pop(1.08f)
        preview.postDelayed({
            Store.setShape(this, widgetId, shape)
            PhotoWidgetProvider.update(this, AppWidgetManager.getInstance(this), widgetId)
            setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
            finish()
        }, 320)
    }

    companion object {
        private const val REQ_PICK = 1
    }
}
