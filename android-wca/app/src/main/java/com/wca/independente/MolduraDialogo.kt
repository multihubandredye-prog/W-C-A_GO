package com.wca.independente

/** Borda e entrada aplicadas ao quadro HTML real, após o carregamento da página. */
object MolduraDialogo {
    private val estilo = "<sty" + "le>" + """
@keyframes wcaEntrada{from{opacity:0;transform:translateY(1.666667rem) scale(.97)}to{opacity:1;transform:none}}
@keyframes wcaBorda{to{background-position:240% 240%}}
@keyframes wcaBordaDupla{to{background-position:0 0,240% 240%}}
@keyframes wcaSaida{to{opacity:0;transform:translateY(1.666667rem) scale(.97)}}
body>.border,body>.frame{background:linear-gradient(115deg,#11a5c0,#b5fb2a,#e0bf4d,#11a5c0)!important;background-size:240% 240%!important;animation:wcaEntrada .32s ease-out both,wcaBorda 6s linear infinite!important}
body>.border:before{display:none!important}
body>.card,.overlay>.confirm,.overlay>.selected,.confirm>div{border:.277778rem solid transparent!important;background:linear-gradient(#0a1822,#0a1822) padding-box,linear-gradient(115deg,#11a5c0,#b5fb2a,#e0bf4d,#11a5c0) border-box!important;background-size:100% 100%,240% 240%!important;animation:wcaEntrada .32s ease-out both,wcaBordaDupla 6s linear infinite!important}
.overlay>.confirm.wca-saindo,.overlay>.selected.wca-saindo,.confirm>div.wca-saindo{animation:wcaSaida .26s ease-in both!important;pointer-events:none!important}
@media(prefers-reduced-motion:reduce){body>.border,body>.frame,body>.card,.overlay>.confirm,.overlay>.selected,.confirm>div{animation:none!important}}
""" + "</sty" + "le>"
    fun aplicar(html: String): String = html.replace("</head>", estilo + "</head>", ignoreCase = true)
}
