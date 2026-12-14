package com.galery.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.RemoteViews
import kotlin.math.max

class PhotoWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        ids.forEach { update(ctx, mgr, it) }
    }

    override fun onAppWidgetOptionsChanged(
        ctx: Context, mgr: AppWidgetManager, id: Int, newOptions: Bundle
    ) {
        update(ctx, mgr, id)
    }

    override fun onDeleted(ctx: Context, ids: IntArray) {
        ids.forEach { Store.delete(ctx, it) }
    }

    companion object {
        private const val MAX_SIDE = 500

        fun update(ctx: Context, mgr: AppWidgetManager, id: Int) {
            val o = mgr.getAppWidgetOptions(id)
            val d = ctx.resources.displayMetrics.density
            val portrait = ctx.resources.configuration.orientation !=
                android.content.res.Configuration.ORIENTATION_LANDSCAPE
            val wDp = o.getInt(
                if (portrait) AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH
                else AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0
            )
            val hDp = o.getInt(
                if (portrait) AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT
                else AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0
            )
            var w = (wDp * d).toInt()
            var h = (hDp * d).toInt()
            if (w <= 0) w = 220
            if (h <= 0) h = 220
            val k = MAX_SIDE.toFloat() / max(w, h)
            if (k < 1f) {
                w = (w * k).toInt().coerceAtLeast(1)
                h = (h * k).toInt().coerceAtLeast(1)
            }

            val bmp = Store.render(Store.loadPhoto(ctx, id), Store.shape(ctx, id), w, h)
            val views = RemoteViews(ctx.packageName, R.layout.widget)
            views.setImageViewBitmap(R.id.img, bmp)

            // Тап по виджету открывает просмотр его фото; правка — только из приложения
            val intent = Intent(ctx, ViewerActivity::class.java)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            val pi = PendingIntent.getActivity(
                ctx, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.img, pi)
            mgr.updateAppWidget(id, views)
        }
    }
}
