package com.galery.widget

import android.view.View
import android.view.animation.PathInterpolator
import androidx.dynamicanimation.animation.DynamicAnimation
import androidx.dynamicanimation.animation.SpringAnimation
import androidx.dynamicanimation.animation.SpringForce

/** Material 3 «emphasized» кривые. */
val EMPHASIZED_DECELERATE = PathInterpolator(0.05f, 0.7f, 0.1f, 1f)
val EMPHASIZED = PathInterpolator(0.2f, 0f, 0f, 1f)

/** Пружинный «поп»: быстро сжимаем/увеличиваем и возвращаем в 1 с упругим отскоком. */
fun View.springPop(from: Float = 0.92f) {
    scaleX = from
    scaleY = from
    listOf(DynamicAnimation.SCALE_X, DynamicAnimation.SCALE_Y).forEach { prop ->
        SpringAnimation(this, prop, 1f).apply {
            spring.dampingRatio = SpringForce.DAMPING_RATIO_MEDIUM_BOUNCY
            spring.stiffness = SpringForce.STIFFNESS_LOW
            start()
        }
    }
}

/** Появление снизу с затуханием, с задержкой — для каскада элементов. */
fun View.staggerIn(delayMs: Long, offsetDp: Float = 28f) {
    alpha = 0f
    translationY = offsetDp * resources.displayMetrics.density
    animate()
        .alpha(1f)
        .translationY(0f)
        .setStartDelay(delayMs)
        .setDuration(550)
        .setInterpolator(EMPHASIZED_DECELERATE)
        .start()
}
