package com.wca.independente

import android.content.Context
import android.graphics.Color

/** Preferência visual local, independente das conexões, perfis e licença. */
object TemaWca {
    private const val PADRAO = "padrao"
    private const val ECLIPSE = "eclipse"
    private fun prefs(c: Context) = c.getSharedPreferences("configuracoes_aplicativo", Context.MODE_PRIVATE)
    fun selecionado(c: Context): String = prefs(c).getString("tema", PADRAO).let { if (it == ECLIPSE) ECLIPSE else PADRAO }
    fun definir(c: Context, tema: String) { require(tema == PADRAO || tema == ECLIPSE); prefs(c).edit().putString("tema", tema).apply() }
    fun eclipse(c: Context) = selecionado(c) == ECLIPSE
    fun fundo(c: Context, corPadrao: Int) = if (eclipse(c)) Color.BLACK else corPadrao
    /** Apenas superfícies da interface; não modifica imagens, mensagens, dados ou cores semânticas. */
    fun aplicarHtml(c: Context, html: String): String {
        if (!eclipse(c)) return html
        val telasDiretas = html.contains("id=\"perfil-titulo\"") || html.contains("receiver-eventos") || html.contains("id=\"list\"") && html.contains("recebido_no_apk")
        val diretas = if (telasDiretas) "html,body{background:#000!important} .card{background-color:#080808!important} body.editing .card,#app .card{background:linear-gradient(#080808,#080808) padding-box,linear-gradient(115deg,#285464,#11a5c0,#b5fb2a,#285464) border-box!important;background-size:100% 100%,250% 250%!important} #editor-footer:not([hidden]){background:#080808!important}" else ""
        val estilo = "<sty" + "le>" + """
.border>.card,.border>main,.frame>main{background-color:#000!important}
body>.card,.overlay>.confirm,.overlay>.selected,.confirm>div{background:linear-gradient(#000,#000) padding-box,linear-gradient(115deg,#11a5c0,#b5fb2a,#e0bf4d,#11a5c0) border-box!important;background-size:100% 100%,240% 240%!important}
$diretas
""" + "</sty" + "le>"
        return html.replace("</head>", estilo + "</head>", ignoreCase=true)
    }
}
