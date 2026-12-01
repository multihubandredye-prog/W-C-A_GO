package com.wca.independente

import android.content.Context
import android.os.Build
import org.json.JSONObject
import java.util.Locale

/** Catálogos internos, selecionados localmente. Nenhum texto é enviado à rede. */
object IdiomaWca {
    private val suportados = setOf("pt", "en", "it", "fr", "ru")
    private fun prefs(c: Context) = c.getSharedPreferences("configuracoes_aplicativo", Context.MODE_PRIVATE)
    fun selecionado(c: Context): String = prefs(c).getString("idioma", "auto") ?: "auto"
    fun idioma(c: Context): String {
        val escolhido=selecionado(c)
        if (escolhido in suportados) return escolhido
        val sistema = android.content.res.Resources.getSystem().configuration.locales
        for (i in 0 until sistema.size()) {
            val lang=sistema[i].language.lowercase(Locale.ROOT)
            if (lang in suportados) return lang
        }
        return "pt"
    }
    fun definir(c: Context, idioma: String) { require(idioma == "auto" || idioma in suportados); prefs(c).edit().putString("idioma", idioma).apply() }
    fun animacoes(c: Context): Boolean = prefs(c).getBoolean("animacoes_janelas", true)
    fun definirAnimacoes(c: Context, ativo: Boolean) { prefs(c).edit().putBoolean("animacoes_janelas", ativo).apply() }
    fun catalogo(c: Context): JSONObject = runCatching {
        JSONObject(c.assets.open("idiomas/${idioma(c)}.json").bufferedReader(Charsets.UTF_8).use { it.readText() })
    }.getOrElse { JSONObject() }
    fun t(c: Context, original: String): String = catalogo(c).optString(original, original)
    /** Traduz apenas textos estáticos já presentes no carregamento, sem tocar conteúdo do usuário. */
    fun html(c: Context, html: String): String {
        if (idioma(c) == "pt") return html
        val dados = catalogo(c).toString().replace("</", "<\\/")
        val js = """<script>(function(){const dic=$dados;
function translate(s){const k=s.trim();if(dic[k]===undefined)return s;let a=s.match(/^\s*/)[0],b=s.match(/\s*$/)[0];return a+dic[k]+b}
document.addEventListener('DOMContentLoaded',()=>{let walk=document.createTreeWalker(document.body,NodeFilter.SHOW_TEXT);let nodes=[];while(walk.nextNode())nodes.push(walk.currentNode);nodes.forEach(n=>{let p=n.parentElement;if(!p||p.closest('script,style,textarea,input,.summary,.value,.name,.text,.review-text,.reply,.target,#texto,#reviews,#list'))return;n.nodeValue=translate(n.nodeValue)});document.querySelectorAll('[placeholder],[aria-label]').forEach(e=>{if(e.closest('#reviews,#list'))return;['placeholder','aria-label'].forEach(a=>{let v=e.getAttribute(a);if(v&&dic[v]!==undefined)e.setAttribute(a,dic[v])})})});})();</script>"""
        return html.replace("</head>",js+"</head>",ignoreCase=true)
    }
}
