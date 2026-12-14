package com.galery.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.color.MaterialColors
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton

/** Просмотр фото виджета (в форме виджета). Редактирование — кнопка «Изменить». */
class ViewerActivity : AppCompatActivity() {
    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private lateinit var photoView: MorphShapeView
    private var first = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        widgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID
        )
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        setContentView(R.layout.activity_viewer)
        findViewById<MaterialToolbar>(R.id.toolbar).setNavigationOnClickListener { finish() }
        photoView = findViewById(R.id.photoView)
        photoView.placeholderColor =
            MaterialColors.getColor(this, R.attr.colorSecondaryContainer, 0xFFCCCCCC.toInt())
        findViewById<ExtendedFloatingActionButton>(R.id.edit).setOnClickListener {
            it.springPop(0.9f)
            startActivity(
                Intent(this, ConfigActivity::class.java)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            )
        }
    }

    override fun onResume() {
        super.onResume()
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val shape = Store.shape(this, widgetId)
        val photo = Store.loadPhoto(this, widgetId)
        findViewById<MaterialToolbar>(R.id.toolbar).title = shape.title
        if (first) {
            // форма виджета сразу, фото проявляется с пружинным «поп»
            photoView.setShape(shape, animate = false)
            photoView.setPhoto(photo, animate = false)
            photoView.alpha = 0f
            photoView.animate().alpha(1f).setDuration(350).start()
            photoView.springPop(0.9f)
            first = false
        } else {
            // вернулись из правки: форма перетекает, фото кросс-фейдится
            photoView.setShape(shape)
            photoView.setPhoto(photo)
        }
    }
}
