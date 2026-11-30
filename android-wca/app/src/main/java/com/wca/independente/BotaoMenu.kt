package com.wca.independente

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.view.Gravity
import android.widget.TextView

/** Mesmo pulso de escala do botão de menu da Central; não interfere nas ações. */
class BotaoMenu(context: Context) : TextView(context) {
    private var pulse: ValueAnimator? = null
    init {
        val d = resources.displayMetrics.density
        text = "☰"; textSize = 23f; gravity = Gravity.CENTER; contentDescription = "Abrir menu"
        setTextColor(android.content.res.ColorStateList(arrayOf(intArrayOf(android.R.attr.state_pressed), intArrayOf()), intArrayOf(0xff102116.toInt(), 0xffb5fb2a.toInt()))); setTypeface(null, Typeface.BOLD)
        setPadding((10*d).toInt(), (4*d).toInt(), (10*d).toInt(), (4*d).toInt())
        fun bg(color: Int, stroke: Int) = GradientDrawable().apply { cornerRadius = 12*d; setColor(color); setStroke((1.5f*d).toInt().coerceAtLeast(1), stroke) }
        background = StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), bg(0xffb5fb2a.toInt(), 0xffffd54f.toInt()))
            addState(intArrayOf(), bg(0x143f6124, 0xff8bc52b.toInt()))
        }
        isClickable = true; isFocusable = true
    }
    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        pulse?.cancel(); pulse = ValueAnimator.ofFloat(1f, 1.08f).apply {
            duration = 1250; repeatCount = ValueAnimator.INFINITE; repeatMode = ValueAnimator.REVERSE
            interpolator = android.view.animation.AccelerateDecelerateInterpolator()
            addUpdateListener { val value = it.animatedValue as Float; scaleX = value; scaleY = value }; start()
        }
    }
    override fun onDetachedFromWindow() { pulse?.cancel(); pulse = null; super.onDetachedFromWindow() }
}
