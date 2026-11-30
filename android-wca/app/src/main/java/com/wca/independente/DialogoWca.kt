package com.wca.independente

import android.app.Activity
import android.app.Dialog
import android.content.DialogInterface
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.ColorDrawable
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.ImageView
import android.widget.Spinner
import org.json.JSONObject
import java.io.ByteArrayOutputStream

/** Diálogos locais em HTML/CSS. Não carrega conteúdo remoto nem permite navegação. */
class DialogoWca {
    class Builder(private val activity: Activity) {
        private var titulo = ""
        private var mensagem = ""
        private var conteudo: View? = null
        private var positivo: Pair<String, ((DialogInterface, Int) -> Unit)?>? = null
        private var negativo: Pair<String, ((DialogInterface, Int) -> Unit)?>? = null
        fun setTitle(text: CharSequence): Builder { titulo = text.toString(); return this }
        fun setMessage(text: CharSequence): Builder { mensagem = text.toString(); return this }
        fun setView(view: View): Builder { conteudo = view; return this }
        fun setPositiveButton(text: String, click: ((DialogInterface, Int) -> Unit)?): Builder { positivo = text to click; return this }
        fun setNegativeButton(text: String, click: ((DialogInterface, Int) -> Unit)?): Builder { negativo = text to click; return this }
        private fun esc(value: String) = value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;")
        fun create(): Dialog {
            val edits = mutableListOf<EditText>()
            val spinners = mutableListOf<Spinner>()
            fun render(view: View): String = when (view) {
                is EditText -> {
                    val index = edits.size; edits.add(view)
                    "<label class='field'><span>${esc(view.hint?.toString().orEmpty())}</span><textarea id='e$index' rows='${if (view.minLines >= 8) 12 else 1}' spellcheck='false'>${esc(view.text.toString())}</textarea></label>"
                }
                is Spinner -> {
                    val index = spinners.size; spinners.add(view)
                    val options = (0 until view.count).joinToString("") { i ->
                        "<button type='button' class='plan ${if (i == view.selectedItemPosition) "selected" else ""}' data-group='$index' data-value='$i' onclick='choose(this)'>${esc(view.getItemAtPosition(i).toString())}</button>"
                    }
                    "<div class='plans' id='s$index' data-value='${view.selectedItemPosition}'>$options</div>"
                }
                is ImageView -> {
                    val image = (view.drawable as? BitmapDrawable)?.bitmap
                    if (image == null) "" else {
                        val bytes = ByteArrayOutputStream(); image.compress(Bitmap.CompressFormat.PNG, 100, bytes)
                        "<img class='qr' alt='QR Code' src='data:image/png;base64,${Base64.encodeToString(bytes.toByteArray(), Base64.NO_WRAP)}'>"
                    }
                }
                is ViewGroup -> (0 until view.childCount).joinToString("") { render(view.getChildAt(it)) }
                else -> ""
            }
            val fields = conteudo?.let { render(it) }.orEmpty()
            val web = WebView(activity)
            val dialog = object : Dialog(activity) {
                override fun dismiss() { super.dismiss(); web.removeJavascriptInterface("WcaDialog"); web.destroy() }
            }
            web.layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            web.setBackgroundColor(android.graphics.Color.TRANSPARENT)
            web.settings.javaScriptEnabled = true
            web.settings.allowFileAccess = false; web.settings.allowContentAccess = false; web.settings.blockNetworkLoads = true
            web.webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?) = true
            }
            val handler = Handler(Looper.getMainLooper())
            web.addJavascriptInterface(object {
                @JavascriptInterface fun fechar() { handler.post { if (dialog.isShowing) dialog.dismiss() } }
                @JavascriptInterface fun action(which: String, values: String) {
                    if (which != "positive" && which != "negative") return
                    if (values.length > 600_000) return
                    handler.post {
                        if (!dialog.isShowing || activity.isDestroyed || activity.isFinishing) return@post
                        val data = runCatching { JSONObject(values) }.getOrNull() ?: return@post
                        edits.forEachIndexed { i, view -> if (data.has("e$i")) view.setText(data.optString("e$i")) }
                        spinners.forEachIndexed { i, view -> val n = data.optInt("s$i", -1); if (n in 0 until view.count) view.setSelection(n) }
                        val callback = if (which == "positive") positivo?.second else negativo?.second
                        val button = if (which == "positive") DialogInterface.BUTTON_POSITIVE else DialogInterface.BUTTON_NEGATIVE
                        dialog.dismiss(); callback?.invoke(dialog, button)
                    }
                }
            }, "WcaDialog")
            val buttons = listOfNotNull(negativo?.let { "<button class='action secondary' onclick=\"send('negative')\">${esc(it.first)}</button>" }, positivo?.let { "<button class='action' onclick=\"send('positive')\">${esc(it.first)}</button>" }).joinToString("")
            val html = """<!doctype html><html><head><meta name="viewport" content="width=device-width, initial-scale=1"><style>
                *{box-sizing:border-box}html,body{margin:0;padding:0;width:100%;height:100%;background:transparent;font-family:system-ui,sans-serif;color:#d7e9eb}
                body{display:flex;align-items:center;justify-content:center;padding:8px;overflow:hidden}
                .frame{width:100%;max-height:100%;padding:2px;background:linear-gradient(120deg,#0f9dcb,#b5fb2a,#0d2030);border-radius:23px;animation:glow 3s ease-in-out infinite alternate}
                @keyframes glow{from{box-shadow:0 0 8px #0f9dcb55}to{box-shadow:0 0 20px #b5fb2a55}}
                main{border-radius:21px;background:#0a1822;padding:22px;max-height:calc(100vh - 20px);overflow-y:auto;overscroll-behavior:contain}h2{color:#b5fb2a;text-align:center;font-size:19px;margin:0 0 16px}
                p{font-size:14px;line-height:1.5;white-space:pre-wrap;margin:0 0 18px}.field{display:block;color:#9eb3b9;font-size:13px}
                textarea{width:100%;resize:vertical;color:#e3f2ee;background:#07121a;border:1px solid #315762;border-radius:10px;padding:12px;font:14px system-ui;margin:6px 0 12px}
                .plans{display:grid;grid-template-columns:1fr 1fr;gap:8px;margin:12px 0}.plan,.action{font:600 13px system-ui;border-radius:11px;padding:13px 10px;color:#b5fb2a;background:#123941;border:1px solid #315b56}
                .plan.selected{background:#243b17;border-color:#b5fb2a}.actions{display:flex;gap:10px;margin-top:12px}.action{flex:1}.secondary{color:#bac9cb;background:#0b2028}.qr{display:block;max-width:100%;width:280px;margin:12px auto}
            </style></head><body><div class="frame"><main><h2>${esc(titulo)}</h2><p>${esc(mensagem)}</p>$fields<div class="actions">$buttons</div></main></div>
            <script>document.body.addEventListener('click',function(e){if(!e.target.closest('.frame'))WcaDialog.fechar()});function choose(b){let g=b.parentElement;g.querySelectorAll('.plan').forEach(x=>x.classList.remove('selected'));b.classList.add('selected');g.dataset.value=b.dataset.value}
            function send(w){let v={};document.querySelectorAll('textarea[id]').forEach(x=>v[x.id]=x.value);document.querySelectorAll('.plans[id]').forEach(x=>v[x.id]=Number(x.dataset.value));WcaDialog.action(w,JSON.stringify(v))}</script></body></html>"""
            dialog.setContentView(web); dialog.window?.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
            dialog.window?.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
            dialog.setOnShowListener {
                val display = activity.resources.displayMetrics
                val width = (display.widthPixels - (32 * display.density).toInt()).coerceAtMost((480 * display.density).toInt())
                // WebView não pode usar WRAP_CONTENT: antes do carregamento HTML ele
                // mede poucos pixels e o Android corta título e botões.
                val height = (display.heightPixels * 0.80f).toInt()
                dialog.window?.setLayout(width, height)
            }
            web.loadDataWithBaseURL("https://dialogo.wca.invalid/", html, "text/html", "UTF-8", null)
            return dialog
        }
        fun show(): Dialog = create().also { it.show() }
    }
}
