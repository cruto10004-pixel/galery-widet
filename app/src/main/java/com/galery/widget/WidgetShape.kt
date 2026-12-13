package com.galery.widget

import android.graphics.Path
import android.graphics.RectF
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Формы виджета. [square] = true — фигура вписывается в центрированный квадрат. */
enum class WidgetShape(val title: String, val square: Boolean) {
    CIRCLE("Круг", true),
    ROUNDED("Скруглённый", false),
    RECT("Прямоугольник", false),
    ARCH("Арка", false),
    HEART("Сердце", true),
    STAR("Звезда", true),
    HEXAGON("Шестиугольник", true),
    DIAMOND("Ромб", true);

    fun path(w: Float, h: Float): Path {
        val side = min(w, h)
        val box = if (square) {
            RectF((w - side) / 2f, (h - side) / 2f, (w + side) / 2f, (h + side) / 2f)
        } else {
            RectF(0f, 0f, w, h)
        }
        val p = Path()
        val bw = box.width()
        val bh = box.height()
        fun x(f: Float) = box.left + f * bw
        fun y(f: Float) = box.top + f * bh

        when (this) {
            CIRCLE -> p.addOval(box, Path.Direction.CW)
            ROUNDED -> {
                val r = min(bw, bh) * 0.2f
                p.addRoundRect(box, r, r, Path.Direction.CW)
            }
            RECT -> p.addRect(box, Path.Direction.CW)
            ARCH -> {
                val r = min(bw / 2f, bh)
                p.moveTo(box.left, box.bottom)
                p.lineTo(box.left, box.top + r)
                p.arcTo(RectF(box.left, box.top, box.left + 2 * r, box.top + 2 * r), 180f, 180f)
                p.lineTo(box.left + 2 * r, box.bottom)
                p.close()
            }
            HEART -> {
                p.moveTo(x(.5f), y(.92f))
                p.cubicTo(x(.15f), y(.65f), x(0f), y(.45f), x(0f), y(.28f))
                p.cubicTo(x(0f), y(.12f), x(.13f), y(.04f), x(.26f), y(.04f))
                p.cubicTo(x(.38f), y(.04f), x(.47f), y(.12f), x(.5f), y(.22f))
                p.cubicTo(x(.53f), y(.12f), x(.62f), y(.04f), x(.74f), y(.04f))
                p.cubicTo(x(.87f), y(.04f), x(1f), y(.12f), x(1f), y(.28f))
                p.cubicTo(x(1f), y(.45f), x(.85f), y(.65f), x(.5f), y(.92f))
                p.close()
            }
            STAR -> polygon(p, box, 10) { i -> if (i % 2 == 0) 1f else 0.45f }
            HEXAGON -> polygon(p, box, 6) { 1f }
            DIAMOND -> polygon(p, box, 4) { 1f }
        }
        return p
    }

    private fun polygon(p: Path, box: RectF, n: Int, radius: (Int) -> Float) {
        val cx = box.centerX()
        val cy = box.centerY()
        val r = min(box.width(), box.height()) / 2f
        for (i in 0 until n) {
            val a = -PI / 2 + 2 * PI * i / n
            val rr = r * radius(i)
            val px = cx + (rr * cos(a)).toFloat()
            val py = cy + (rr * sin(a)).toFloat()
            if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
        }
        p.close()
    }
}
