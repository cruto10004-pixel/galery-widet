package com.galery.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.animation.OvershootInterpolator
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.color.MaterialColors
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import com.google.android.material.snackbar.Snackbar

class MainActivity : AppCompatActivity() {
    private val handler = Handler(Looper.getMainLooper())
    private val shapes = WidgetShape.values()
    private var idx = 0
    private lateinit var hero: MorphShapeView
    private lateinit var heroLabel: TextView

    private val cycle = object : Runnable {
        override fun run() {
            next()
            handler.postDelayed(this, 2600)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        hero = findViewById(R.id.hero)
        heroLabel = findViewById(R.id.heroLabel)
        hero.setShape(shapes[0], animate = false)
        hero.setPhoto(makeSample(), animate = false)
        heroLabel.text = shapes[0].title
        hero.setOnClickListener {
            handler.removeCallbacks(cycle)
            next()
            hero.pop()
            handler.postDelayed(cycle, 4000)
        }

        val steps = listOf(
            Triple("1", "Выберите фото", "Любой снимок из галереи"),
            Triple("2", "Выберите форму", "Круг, сердце, звезда и другие"),
            Triple("3", "Растяните виджет", "Фото подстроится под любой размер")
        )
        listOf(R.id.step1, R.id.step2, R.id.step3).forEachIndexed { i, id ->
            val v = findViewById<View>(id)
            v.findViewById<TextView>(R.id.stepNum).text = steps[i].first
            v.findViewById<TextView>(R.id.stepTitle).text = steps[i].second
            v.findViewById<TextView>(R.id.stepBody).text = steps[i].third
        }

        // Каскадное появление контента
        val content = findViewById<android.view.ViewGroup>(R.id.content)
        for (i in 0 until content.childCount) content.getChildAt(i).staggerIn(80L * i)

        // FAB выезжает с овершутом
        val fab = findViewById<ExtendedFloatingActionButton>(R.id.fab)
        fab.scaleX = 0f
        fab.scaleY = 0f
        fab.animate().scaleX(1f).scaleY(1f).setStartDelay(450).setDuration(500)
            .setInterpolator(OvershootInterpolator(1.6f)).start()
        fab.setOnClickListener {
            it.springPop(0.88f)
            pin(fab)
        }
    }

    override fun onResume() {
        super.onResume()
        handler.postDelayed(cycle, 1800)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(cycle)
    }

    private fun next() {
        idx = (idx + 1) % shapes.size
        hero.setShape(shapes[idx])
        heroLabel.animate().alpha(0f).setDuration(120).withEndAction {
            heroLabel.text = shapes[idx].title
            heroLabel.animate().alpha(1f).setDuration(220).start()
        }.start()
    }

    private fun makeSample(): Bitmap {
        val s = 600
        val c1 = MaterialColors.getColor(this, R.attr.colorPrimary, Color.BLUE)
        val c2 = MaterialColors.getColor(this, R.attr.colorTertiary, Color.MAGENTA)
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(0f, 0f, s.toFloat(), s.toFloat(), c1, c2, Shader.TileMode.CLAMP)
        cv.drawRect(0f, 0f, s.toFloat(), s.toFloat(), p)
        p.shader = null
        p.color = Color.argb(60, 255, 255, 255)
        cv.drawCircle(s * 0.25f, s * 0.3f, s * 0.22f, p)
        cv.drawCircle(s * 0.75f, s * 0.7f, s * 0.3f, p)
        return bmp
    }

    private fun pin(anchor: View) {
        val mgr = AppWidgetManager.getInstance(this)
        if (mgr.isRequestPinAppWidgetSupported) {
            mgr.requestPinAppWidget(ComponentName(this, PhotoWidgetProvider::class.java), null, null)
        } else {
            Snackbar.make(
                findViewById(R.id.root),
                "Зажмите рабочий стол → Виджеты → Галерея виджетов",
                Snackbar.LENGTH_LONG
            ).setAnchorView(anchor).show()
        }
    }
}
