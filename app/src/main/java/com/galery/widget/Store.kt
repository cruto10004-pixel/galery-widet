package com.galery.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.media.ExifInterface
import android.net.Uri
import java.io.File
import kotlin.math.max

/** Хранение фото и настроек каждого виджета + отрисовка. */
object Store {
    private const val PREFS = "widgets"
    private const val MAX_SOURCE = 1280

    fun photoFile(ctx: Context, id: Int) = File(ctx.filesDir, "photo_$id.jpg")

    fun shape(ctx: Context, id: Int): WidgetShape {
        val name = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString("shape_$id", null)
        return WidgetShape.values().firstOrNull { it.name == name } ?: WidgetShape.ROUNDED
    }

    fun setShape(ctx: Context, id: Int, shape: WidgetShape) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString("shape_$id", shape.name).apply()
    }

    fun delete(ctx: Context, id: Int) {
        photoFile(ctx, id).delete()
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().remove("shape_$id").apply()
    }

    fun loadPhoto(ctx: Context, id: Int): Bitmap? {
        val f = photoFile(ctx, id)
        return if (f.exists()) BitmapFactory.decodeFile(f.path) else null
    }

    /** Копирует выбранное фото в память приложения: уменьшает и поворачивает по EXIF. */
    fun importPhoto(ctx: Context, uri: Uri, id: Int): Boolean {
        val cr = ctx.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val s = cr.openInputStream(uri) ?: return false
        s.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SOURCE) sample *= 2

        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        var bmp = cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            ?: return false

        val orientation = try {
            cr.openInputStream(uri)?.use {
                ExifInterface(it).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (e: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }
        val m = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> m.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> m.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> m.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> m.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> m.postScale(1f, -1f)
        }
        val longest = max(bmp.width, bmp.height)
        if (longest > MAX_SOURCE) {
            val s = MAX_SOURCE.toFloat() / longest
            m.postScale(s, s)
        }
        if (!m.isIdentity) bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)

        photoFile(ctx, id).outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        return true
    }

    /** Рисует фото, обрезанное по форме (center-crop). Без фото — серая заглушка. */
    fun render(src: Bitmap?, shape: WidgetShape, w: Int, h: Int): Bitmap {
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val path = shape.path(w.toFloat(), h.toFloat())
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        if (src == null) {
            paint.color = 0xFFCDD3DB.toInt()
            canvas.drawPath(path, paint)
            return out
        }
        canvas.drawPath(path, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        paint.isFilterBitmap = true
        val b = RectF()
        path.computeBounds(b, true)
        val scale = max(b.width() / src.width, b.height() / src.height)
        val dw = src.width * scale
        val dh = src.height * scale
        val dst = RectF(
            b.centerX() - dw / 2, b.centerY() - dh / 2,
            b.centerX() + dw / 2, b.centerY() + dh / 2
        )
        canvas.drawBitmap(src, null, dst, paint)
        return out
    }
}
