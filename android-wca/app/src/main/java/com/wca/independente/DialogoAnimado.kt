package com.wca.independente

import android.app.Activity
import android.app.Dialog
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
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
        content.animate().cancel()
        // WebViews locais animam o quadro HTML ao terminar de carregar, evitando
        // que o zoom aconteça antes da página ficar visível.
        val htmlDireto = content is ViewGroup && content.childCount == 1 && content.getChildAt(0) is WebView
        if (htmlDireto) {
            content.alpha = 1f; content.scaleX = 1f; content.scaleY = 1f
            entrou = true
        } else {
            content.alpha = 0f; content.scaleX = .55f; content.scaleY = .55f
            if (ticket == sequencia && !fechando && isShowing) {
                entrou = true
                content.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(420).setInterpolator(DecelerateInterpolator()).start()
            }
        }
    }
    override fun dismiss() {
        if (fechando) return
        fechando = true; ++sequencia
        val content = conteudo()
        if (!isShowing || content == null || owner.isFinishing || owner.isDestroyed) { finalizar(); return }
        window?.addFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE)
        content.animate().cancel()
        content.animate().alpha(0f).scaleX(.55f).scaleY(.55f).setDuration(320)
            .withEndAction { finalizar() }.start()
        main.postDelayed({ finalizar() }, 500)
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
