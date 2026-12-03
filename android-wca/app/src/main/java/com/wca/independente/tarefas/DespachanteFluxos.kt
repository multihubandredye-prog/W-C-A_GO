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
            MotorFluxo.TipoAcao.TEXTO -> { body.put("message",acao.conteudo); acao.tarefaTexto?.let { body.put("is_forwarded",it.encaminhada).put("duration",it.duracaoSegundos); if(it.citarMensagem) { require(acao.respostaId.isNotBlank()) { "Mensagem para citação indisponível." }; body.put("reply_message_id",acao.respostaId) } }; "/send/message" }
            MotorFluxo.TipoAcao.ENQUETE -> {
                // Mesmo payload da referencia: pergunta e opcoes, no maximo 1 voto por pessoa.
                body.put("question",acao.conteudo).put("options",JSONArray(acao.opcoes)).put("max_answer",1)
                // Enquete nao expira: o prazo desta tarefa e o encerramento da votacao.
                // O WhatsApp so aceita esse encerramento em grupo; em conversa individual o prazo e ignorado.
                if(acao.encerramentoMinutos>0 && chat.endsWith("@g.us")) {
                    body.put("duration",0)
                    body.put("end_time",System.currentTimeMillis()+acao.encerramentoMinutos*60_000L)
                }
                acao.tarefaTexto?.let { body.put("is_forwarded",it.encaminhada) }
                "/send/poll"
            }
            MotorFluxo.TipoAcao.LINK -> {
                // opcoes[0] = titulo do preview, opcoes[1] = descricao (podem ficar vazias).
                body.put("link",acao.conteudo)
                if(acao.opcoes.isNotEmpty() && acao.opcoes[0].isNotBlank()) body.put("title",acao.opcoes[0])
                if(acao.opcoes.size>1 && acao.opcoes[1].isNotBlank()) body.put("description",acao.opcoes[1])
                acao.tarefaTexto?.let { t ->
                    body.put("is_forwarded",t.encaminhada).put("duration",t.duracaoSegundos)
                    if(t.citarMensagem) { require(acao.respostaId.isNotBlank()) { "Mensagem para citação indisponível." }; body.put("reply_message_id",acao.respostaId) }
                }
                "/send/json/link"
            }
            MotorFluxo.TipoAcao.IMAGEM,MotorFluxo.TipoAcao.AUDIO,MotorFluxo.TipoAcao.VIDEO,MotorFluxo.TipoAcao.DOCUMENTO -> {
                val f=ArmazenamentoFluxos.arquivoMidia(c,acao.conteudo); val maxMidia=if(acao.tipo==MotorFluxo.TipoAcao.VIDEO || acao.tipo==MotorFluxo.TipoAcao.DOCUMENTO) 50L*1024*1024 else 25L*1024*1024; require(f.length() in 1..maxMidia)
                val campo=when(acao.tipo){ MotorFluxo.TipoAcao.IMAGEM->"image";MotorFluxo.TipoAcao.AUDIO->"audio";MotorFluxo.TipoAcao.DOCUMENTO->"file";else->"video" }
                body.put("${campo}_path",Base64.encodeToString(f.readBytes(),Base64.NO_WRAP))
                if(acao.tipo==MotorFluxo.TipoAcao.DOCUMENTO) body.put("file_name","arquivo.pdf")
                acao.imagem?.let { im ->
                    if(im.legenda.isNotBlank()) body.put("caption",im.legenda)
                    if(acao.tipo!=MotorFluxo.TipoAcao.DOCUMENTO) body.put("view_once",im.visualizacaoUnica).put("compress",im.comprimir)
                    acao.tarefaTexto?.let { t -> body.put("duration",t.duracaoSegundos).put("is_forwarded",t.encaminhada) }
                }
                "/send/json/$campo"
            }
            else -> error("Ação não suportada.")
        }
        return route to body
    }
    fun enviar(c: Context,config: LeitorFluxos.Config,chat: String,acao: MotorFluxo.Acao): String {
        val digitar=acao.tarefaTexto?.digitandoSegundos ?: 0
        if (digitar>0) {
            fun presenca(acaoPresenca: String) {
                val r=ApiLocal.requisicao(c,"POST","/send/chat-presence",config.dispositivo,JSONObject().put("phone",chat).put("action",acaoPresenca).toString())
                check(r.optString("code")=="SUCCESS") { "A API não confirmou o indicador de digitação." }
            }
            presenca("start")
            try { Thread.sleep(digitar*1000L) } finally { runCatching { presenca("stop") } }
        }
        val atual=LeitorFluxos.ler(c).firstOrNull { it.fluxo.id==config.fluxo.id && it.fluxo.ativo && it.textoSomente() && it.revisao==config.revisao }
        check(atual!=null && !c.getSharedPreferences("api_local",Context.MODE_PRIVATE).getBoolean("wca_pausado",false)) { "Perfil alterado, desativado ou WCA pausado." }
        val (route,body)=montar(c,chat,acao)
        val result=ApiLocal.requisicao(c,"POST",route,config.dispositivo,body.toString())
        check(result.optString("code")=="SUCCESS") { "A API não confirmou o envio." }
        return result.optJSONObject("results")?.optString("message_id").orEmpty()
    }
}
