package com.wca.independente.tarefas

import android.content.Context
import android.util.Base64
import com.wca.independente.ApiLocal
import org.json.JSONArray
import org.json.JSONObject

/** Chama exclusivamente a API local; não faz repetição automática de resultado incerto. */
object DespachanteFluxos {
    fun verificarConta(c: Context, config: LeitorFluxos.Config) {
        val arr=ApiLocal.listaDispositivos(ApiLocal.requisicao(c,"GET","/devices"))
        val ok=(0 until arr.length()).any { i ->
            val d=arr.optJSONObject(i) ?: return@any false
            d.optString("id")==config.dispositivo && d.optString("state").equals("logged_in",true) &&
                d.optString("jid").substringBefore('@').substringBefore(':')==config.fluxo.conta
        }
        check(ok) { "Conta configurada não está conectada." }
    }
    internal fun montar(c: Context,chat: String,acao: MotorFluxo.Acao): Pair<String,JSONObject> {
        val body=JSONObject().put("phone",chat)
        val route=when(acao.tipo) {
            MotorFluxo.TipoAcao.TEXTO -> { body.put("message",acao.conteudo); "/send/message" }
            MotorFluxo.TipoAcao.ENQUETE -> { body.put("question",acao.conteudo).put("options",JSONArray(acao.opcoes)).put("max_answer",1); "/send/poll" }
            MotorFluxo.TipoAcao.IMAGEM,MotorFluxo.TipoAcao.AUDIO,MotorFluxo.TipoAcao.VIDEO -> {
                val f=ArmazenamentoFluxos.arquivoMidia(c,acao.conteudo); require(f.length() in 1..(25L*1024*1024))
                val campo=when(acao.tipo){ MotorFluxo.TipoAcao.IMAGEM->"image";MotorFluxo.TipoAcao.AUDIO->"audio";else->"video" }
                body.put("${campo}_path",Base64.encodeToString(f.readBytes(),Base64.NO_WRAP)); "/send/json/$campo"
            }
            else -> error("Ação não suportada.")
        }
        return route to body
    }
    fun enviar(c: Context,config: LeitorFluxos.Config,chat: String,acao: MotorFluxo.Acao): String {
        val (route,body)=montar(c,chat,acao)
        val result=ApiLocal.requisicao(c,"POST",route,config.dispositivo,body.toString())
        check(result.optString("code")=="SUCCESS") { "A API não confirmou o envio." }
        return result.optJSONObject("results")?.optString("message_id").orEmpty()
    }
}
