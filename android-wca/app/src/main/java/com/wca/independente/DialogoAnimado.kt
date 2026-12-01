package com.wca.independente

import android.app.Activity
import android.app.Dialog
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.webkit.WebView

/** Anima o conteúdo, independentemente das animações de janela do aparelho. */
open class DialogoAnimado(private val owner: Activity) : Dialog(owner) {
    private val main = Handler(Looper.getMainLooper())
    private var fechando = false
    private var entrou = false
    private var finalizado = false
    private var sequencia = 0
    protected open fun aoFechar() {}
    private fun conteudo(): View? = window?.findViewById(android.R.id.content)
    private fun webEm(view: View): WebView? {
        if (view is WebView) return view
        if (view is ViewGroup) for (i in 0 until view.childCount) webEm(view.getChildAt(i))?.let { return it }
        return null
    }
    override fun show() {
        if (isShowing) return
        fechando = false; entrou = false; finalizado = false; val ticket = ++sequencia
        window?.setWindowAnimations(0)
        super.show()
        val content = conteudo() ?: return
        content.animate().cancel(); content.alpha = 0f; content.scaleX = .94f; content.scaleY = .94f
        fun entrar() {
            if (ticket != sequencia || fechando || entrou || !isShowing) return
            entrou = true
            content.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(280).setInterpolator(DecelerateInterpolator()).start()
        }
        val web = webEm(content)
        if (web == null) entrar() else {
            // O HTML pode terminar depois da janela aparecer. Aguarda o primeiro quadro
            // para que a animação não aconteça enquanto a WebView ainda está vazia.
            var tentativas = 0
            val aguardar = object : Runnable { override fun run() {
                if (ticket != sequencia || fechando || entrou || !isShowing) return
                if (web.url != null && web.progress >= 100) {
                    web.postVisualStateCallback(1L, object : WebView.VisualStateCallback() { override fun onComplete(requestId: Long) { entrar() } })
                } else if (++tentativas < 25) main.postDelayed(this, 40) else entrar()
            } }
            main.post(aguardar)
            main.postDelayed({ entrar() }, 1400)
        }
    }
    override fun dismiss() {
        if (fechando) return
        fechando = true; ++sequencia
        val content = conteudo()
        if (!isShowing || content == null || owner.isFinishing || owner.isDestroyed) { finalizar(); return }
        window?.addFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE)
        content.animate().cancel()
        content.animate().alpha(0f).scaleX(.94f).scaleY(.94f).setDuration(220)
            .withEndAction { finalizar() }.start()
        main.postDelayed({ finalizar() }, 400)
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
