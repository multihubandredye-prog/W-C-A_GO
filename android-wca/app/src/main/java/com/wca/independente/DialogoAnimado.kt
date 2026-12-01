package com.wca.independente

import android.app.Activity
import android.app.Dialog
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator

/** Anima o conteúdo, independentemente das animações de janela do aparelho. */
open class DialogoAnimado(private val owner: Activity) : Dialog(owner) {
    private val main = Handler(Looper.getMainLooper())
    private var fechando = false
    private var entrou = false
    private var finalizado = false
    private var sequencia = 0
    protected open fun aoFechar() {}
    private fun conteudo(): View? = window?.findViewById(android.R.id.content)
    override fun show() {
        if (isShowing) return
        fechando = false; entrou = false; finalizado = false; val ticket = ++sequencia
        window?.setWindowAnimations(0)
        super.show()
        val content = conteudo() ?: return
        content.animate().cancel(); content.alpha = 0f; content.scaleX = .94f; content.scaleY = .94f; content.translationY = 12f * owner.resources.displayMetrics.density
        fun entrar() {
            if (ticket != sequencia || fechando || entrou || !isShowing) return
            entrou = true
            content.animate().alpha(1f).scaleX(1f).scaleY(1f).translationY(0f).setDuration(320).setInterpolator(DecelerateInterpolator()).start()
        }
        entrar()
    }
    override fun dismiss() {
        if (fechando) return
        fechando = true; ++sequencia
        val content = conteudo()
        if (!isShowing || content == null || owner.isFinishing || owner.isDestroyed) { finalizar(); return }
        window?.addFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE)
        content.animate().cancel()
        content.animate().alpha(0f).scaleX(.94f).scaleY(.94f).translationY(12f * owner.resources.displayMetrics.density).setDuration(260)
            .withEndAction { finalizar() }.start()
        main.postDelayed({ finalizar() }, 450)
    }
    private fun finalizar() {
        if (finalizado) return
        finalizado = true
        try { aoFechar() } finally {
            super.dismiss()
            window?.clearFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE)
        }
    }
}
