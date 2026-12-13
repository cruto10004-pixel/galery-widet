package com.galery.widget

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.View
import kotlin.math.max
import kotlin.math.min

/**
 * Показывает фото, обрезанное по форме. Смена формы — плавный морфинг контура
 * (контуры семплируются в 360 точек и интерполируются), смена фото — кросс-фейд.
 */
class MorphShapeView @JvmOverloads constructor(
    ctx: Context, attrs: AttributeSet? = null
) : View(ctx, attrs) {

    private companion object {
        const val N = 360
    }

    var placeholderColor: Int = Color.LTGRAY
        set(v) { field = v; invalidate() }
    var placeholderIcon: Drawable? = null
        set(v) { field = v; invalidate() }

    val shape: WidgetShape get() = toShape

    private var toShape = WidgetShape.ROUNDED
    private var fromPts: FloatArray? = null
    private var toPts: FloatArray? = null
    private var progress = 1f
    private var morphAnim: ValueAnimator? = null

    private var photo: Bitmap? = null
    private var oldPhoto: Bitmap? = null
    private var mix = 1f
    private var mixAnim: ValueAnimator? = null

    private val pts = FloatArray(N * 2)
    private val path = Path()
    private val bounds = RectF()
    private val basePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val srcIn = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
    }

    fun setShape(s: WidgetShape, animate: Boolean = true) {
        if (width == 0 || height == 0 || !animate) {
            toShape = s
            toPts = null
            fromPts = null
            morphAnim?.cancel()
            progress = 1f
            invalidate()
            return
        }
        if (s == toShape && morphAnim == null) return
        // стартуем с текущей (возможно, промежуточной) формы
        val cur = FloatArray(N * 2)
        interpolate(cur)
        fromPts = cur
        toShape = s
        toPts = sample(s)
        morphAnim?.cancel()
        morphAnim = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 650
            interpolator = EMPHASIZED
            addUpdateListener { progress = it.animatedValue as Float; invalidate() }
            addListener(object : android.animation.AnimatorListenerAdapter() {
                override fun onAnimationEnd(a: android.animation.Animator) { morphAnim = null }
            })
            start()
        }
    }

    fun setPhoto(b: Bitmap?, animate: Boolean = true) {
        if (b === photo) return
        mixAnim?.cancel()
        oldPhoto = photo
        photo = b
        if (animate && oldPhoto !== photo) {
            mix = 0f
            mixAnim = ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 450
                interpolator = EMPHASIZED
                addUpdateListener { mix = it.animatedValue as Float; invalidate() }
                addListener(object : android.animation.AnimatorListenerAdapter() {
                    override fun onAnimationEnd(a: android.animation.Animator) {
                        oldPhoto = null
                        mixAnim = null
                    }
                })
                start()
            }
        } else {
            mix = 1f
            oldPhoto = null
            invalidate()
        }
    }

    fun pop(from: Float = 0.92f) = springPop(from)

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        morphAnim?.cancel()
        progress = 1f
        toPts = null
        fromPts = null
        invalidate()
    }

    private fun ensurePts() {
        if (toPts == null && width > 0 && height > 0) {
            toPts = sample(toShape)
            fromPts = toPts
            progress = 1f
        }
    }

    private fun interpolate(out: FloatArray) {
        ensurePts()
        val t = toPts ?: return
        val f = fromPts ?: t
        for (i in out.indices) out[i] = f[i] + (t[i] - f[i]) * progress
    }

    /** Равномерная выборка контура, выровненная по верхней точке и направлению обхода. */
    private fun sample(s: WidgetShape): FloatArray {
        val p = s.path(width.toFloat(), height.toFloat())
        val pm = PathMeasure(p, true)
        val len = pm.length
        val raw = FloatArray(N * 2)
        val pos = FloatArray(2)
        for (i in 0 until N) {
            pm.getPosTan(len * i / N, pos, null)
            raw[i * 2] = pos[0]
            raw[i * 2 + 1] = pos[1]
        }
        var minY = Float.MAX_VALUE
        for (i in 0 until N) minY = min(minY, raw[i * 2 + 1])
        val cx = width / 2f
        var start = 0
        var best = Float.MAX_VALUE
        for (i in 0 until N) {
            val dx = raw[i * 2] - cx
            val dy = raw[i * 2 + 1] - minY
            val d = dx * dx + dy * dy
            if (d < best) { best = d; start = i }
        }
        val out = FloatArray(N * 2)
        for (i in 0 until N) {
            out[i * 2] = raw[((start + i) % N) * 2]
            out[i * 2 + 1] = raw[((start + i) % N) * 2 + 1]
        }
        // площадь со знаком: если обход против часовой — разворачиваем
        var area = 0f
        for (i in 0 until N) {
            val j = (i + 1) % N
            area += out[i * 2] * out[j * 2 + 1] - out[j * 2] * out[i * 2 + 1]
        }
        if (area < 0f) {
            val rev = FloatArray(N * 2)
            for (i in 0 until N) {
                val k = (N - i) % N
                rev[i * 2] = out[k * 2]
                rev[i * 2 + 1] = out[k * 2 + 1]
            }
            return rev
        }
        return out
    }

    override fun onDraw(canvas: Canvas) {
        if (width == 0 || height == 0) return
        interpolate(pts)
        path.rewind()
        var l = Float.MAX_VALUE; var t = Float.MAX_VALUE
        var r = -Float.MAX_VALUE; var b = -Float.MAX_VALUE
        for (i in 0 until N) {
            val x = pts[i * 2]; val y = pts[i * 2 + 1]
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            l = min(l, x); r = max(r, x); t = min(t, y); b = max(b, y)
        }
        path.close()
        bounds.set(l, t, r, b)

        val hasPhoto = photo != null || oldPhoto != null
        if (!hasPhoto) {
            basePaint.color = placeholderColor
            canvas.drawPath(path, basePaint)
            drawIcon(canvas)
            return
        }

        val layer = canvas.saveLayer(0f, 0f, width.toFloat(), height.toFloat(), null)
        basePaint.color = Color.BLACK
        canvas.drawPath(path, basePaint)
        // подложка на время кросс-фейда из пустого состояния
        srcIn.alpha = 255
        if (oldPhoto == null && mix < 1f) {
            val fill = Paint(srcIn).apply { color = placeholderColor }
            canvas.drawRect(bounds, fill)
        }
        oldPhoto?.let { drawCrop(canvas, it, 255) }
        photo?.let { drawCrop(canvas, it, (mix * 255).toInt()) }
        canvas.restoreToCount(layer)
    }

    private fun drawCrop(canvas: Canvas, bmp: Bitmap, alpha: Int) {
        val scale = max(bounds.width() / bmp.width, bounds.height() / bmp.height)
        val dw = bmp.width * scale
        val dh = bmp.height * scale
        val dst = RectF(
            bounds.centerX() - dw / 2, bounds.centerY() - dh / 2,
            bounds.centerX() + dw / 2, bounds.centerY() + dh / 2
        )
        srcIn.alpha = alpha
        canvas.drawBitmap(bmp, null, dst, srcIn)
        srcIn.alpha = 255
    }

    private fun drawIcon(canvas: Canvas) {
        val ic = placeholderIcon ?: return
        val size = (min(bounds.width(), bounds.height()) * 0.28f).toInt()
        val cx = bounds.centerX().toInt()
        val cy = bounds.centerY().toInt()
        ic.setBounds(cx - size / 2, cy - size / 2, cx + size / 2, cy + size / 2)
        ic.draw(canvas)
    }
}
