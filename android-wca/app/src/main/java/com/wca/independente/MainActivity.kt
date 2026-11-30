package com.wca.independente

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Protótipo explícito: nenhuma automação é anunciada como funcional nesta etapa. */
class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 48, 32, 32)
            setBackgroundColor(0xff071018.toInt())
        }
        fun line(text: String, size: Float, color: Int) {
            panel.addView(TextView(this).apply {
                this.text = text
                textSize = size
                setTextColor(color)
                setPadding(0, 0, 0, 20)
            })
        }
        line("WCA INDEPENDENTE", 24f, 0xffb5fb2a.toInt())
        line("Versão de desenvolvimento • 1.0-dev", 15f, 0xffd3eeee.toInt())
        line("Este aplicativo ainda não substitui o Tasker. Não execute automações nem migre sessões usando esta versão.", 16f, 0xffffcf6b.toInt())
        line("AUTOMAÇÕES EM MIGRAÇÃO", 17f, 0xffb5fb2a.toInt())
        listOf("Recebimento de dados", "Sincronização de recursos", "Monitoramento da API", "Inicialização após ligar o aparelho", "Monitoramento de atualizações", "Central de disparos").forEach {
            line("• $it — ainda não implementado", 14f, 0xffd3eeee.toInt())
        }
        line("Os controles individuais de ativação serão disponibilizados somente quando cada automação funcionar de verdade.", 14f, 0xff8aabb3.toInt())
        setContentView(ScrollView(this).apply {
            isFillViewport = true
            addView(panel)
        })
    }
}
