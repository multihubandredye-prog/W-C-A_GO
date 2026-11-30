package com.wca.independente

import android.content.Context
import android.animation.ValueAnimator
import android.view.animation.LinearInterpolator
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.SweepGradient
import android.view.View
import android.widget.LinearLayout

/** Borda luminosa inspirada no contêiner da Central, desenhada sem recursos externos. */
class CartaoAnimado(context: Context) : LinearLayout(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val density = resources.displayMetrics.density
    private var angle = 0f
    private val spin = ValueAnimator.ofFloat(0f, 360f).apply {
        duration = 5000; repeatCount = ValueAnimator.INFINITE; interpolator = LinearInterpolator()
        addUpdateListener { angle = it.animatedValue as Float; invalidate() }
    }
    init { orientation = VERTICAL; setWillNotDraw(false); val p = (18*density).toInt(); setPadding(p,p,p,p) }
    override fun onAttachedToWindow() { super.onAttachedToWindow(); if (!spin.isStarted) spin.start() }
    override fun onDetachedFromWindow() { spin.cancel(); super.onDetachedFromWindow() }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val r = RectF(density, density, width-density, height-density)
        paint.style = Paint.Style.FILL; paint.shader = null; paint.color = Color.rgb(10, 24, 34)
        canvas.drawRoundRect(r, 22*density, 22*density, paint)
        paint.style = Paint.Style.STROKE; paint.strokeWidth = 2*density
        val gradient = SweepGradient(width/2f, height/2f, intArrayOf(Color.TRANSPARENT, 0xff0f9dcb.toInt(), 0xffb5fb2a.toInt(), Color.TRANSPARENT, Color.TRANSPARENT), floatArrayOf(0f, 50f/360f, 110f/360f, 170f/360f, 1f))
        val m = Matrix(); m.setRotate(angle, width/2f, height/2f); gradient.setLocalMatrix(m)
        paint.shader = gradient; canvas.drawRoundRect(r, 22*density, 22*density, paint); paint.shader = null
    }
}
