package com.wca.independente.tarefas

import android.content.Context
import android.os.SystemClock
import org.json.JSONObject
import java.time.Instant
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

/** Fila limitada e serial. Os envios só ocorrem para fluxos explicitamente ativos. */
object GerenciadorFluxos {
    // Prévia experimental: nenhum fluxo é criado ativo; ativação requer confirmação explícita.
    private const val EXECUCAO_LIBERADA = true
    fun disponivel(): Boolean = EXECUCAO_LIBERADA
    private val fila=ThreadPoolExecutor(1,1,0L,TimeUnit.SECONDS,ArrayBlockingQueue(128))
    @Volatile private var banco: BancoTarefas?=null
    private var ultimaAcao=0L
    private fun banco(c: Context): BancoTarefas = banco ?: synchronized(this) {
        banco ?: BancoTarefas(c.applicationContext).also { it.recuperarInterrompidos(); banco=it }
    }
    fun receber(context: Context, recebido: JSONObject) {
        if (!EXECUCAO_LIBERADA) return
        val body=recebido.optJSONObject("dados")?.optJSONObject("body") ?: return
        // Rejeitar eventos antigos/reprocessados ou sem hora explícita: previne respostas após reinício.
        val p=body.optJSONObject("Payload") ?: return
        val timestamp=runCatching { Instant.parse(p.optString("Timestamp", "")).toEpochMilli() }.getOrNull() ?: return
        if (kotlin.math.abs(System.currentTimeMillis()-timestamp)>5*60_000L) return
        val e=InterpretadorEvento.ler(body).orElse(null) ?: return
        try { fila.execute { runCatching { processar(context.applicationContext,e) } } }
        catch (_: java.util.concurrent.RejectedExecutionException) { /* fila cheia: não enviar */ }
    }
    internal interface Transporte {
        fun verificar(c: Context, config: LeitorFluxos.Config)
        fun enviar(c: Context, config: LeitorFluxos.Config, chat: String, acao: MotorFluxo.Acao): String
    }
    private val real = object : Transporte {
        override fun verificar(c: Context, config: LeitorFluxos.Config) = DespachanteFluxos.verificarConta(c,config)
        override fun enviar(c: Context, config: LeitorFluxos.Config, chat: String, acao: MotorFluxo.Acao) = DespachanteFluxos.enviar(c,config,chat,acao)
    }
    internal fun processar(c: Context,e: MotorFluxo.Evento,transporte: Transporte = real,intervaloMs: Long = 2000L) {
        val configs=LeitorFluxos.ler(c); val dbh=banco(c); val db=dbh.writableDatabase
        var cfg: LeitorFluxos.Config?=null; var decisao: MotorFluxo.Decisao?=null
        db.beginTransaction()
        try {
            val now=System.currentTimeMillis()
            db.delete("eventos","recebido < ?",arrayOf((now-24*60*60_000L).toString()))
            if (!dbh.registrarEvento(db,e,now)) { db.setTransactionSuccessful(); return }
            var session=dbh.sessao(db,e)
            if (session!=null && session.estado=="AGUARDANDO" && now-session.atualizado>24*60*60_000L) { dbh.remover(db,e);session=null }
            if (session!=null) {
                if (session.estado!="AGUARDANDO") { db.setTransactionSuccessful();return }
                cfg=configs.firstOrNull { it.fluxo.id==session.fluxo && it.fluxo.ativo && it.revisao==session.revisao }
                if (cfg==null) { dbh.guardar(db,e,session.fluxo,session.revisao,session.etapa,session.enquete,"BLOQUEADO");db.setTransactionSuccessful();return }
                decisao=MotorFluxo.avaliar(cfg.fluxo,e,session.etapa,session.enquete).orElse(null)
            } else {
                val matches=configs.mapNotNull { f -> MotorFluxo.avaliar(f.fluxo,e,null,null).orElse(null)?.let { f to it } }
                if (matches.size==1) { cfg=matches[0].first;decisao=matches[0].second }
            }
            val config=cfg;val next=decisao
            if (config!=null && next!=null) dbh.guardar(db,e,config.fluxo.id,config.revisao,next.etapa,"","EXECUTANDO")
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
        val config=cfg ?: return; val next=decisao ?: return
        try {
            transporte.verificar(c,config)
            var enquete=""
            for (acao in next.acoes) {
                val atual=LeitorFluxos.ler(c).firstOrNull { it.fluxo.id==config.fluxo.id && it.fluxo.ativo && it.revisao==config.revisao }
                check(atual!=null && !c.getSharedPreferences("api_local",Context.MODE_PRIVATE).getBoolean("wca_pausado",false)) { "Fluxo alterado ou WCA pausado." }
                val espera=intervaloMs-(SystemClock.elapsedRealtime()-ultimaAcao);if(espera>0) Thread.sleep(espera)
                val id=transporte.enviar(c,config,e.conversa,acao);ultimaAcao=SystemClock.elapsedRealtime()
                if (acao.tipo==MotorFluxo.TipoAcao.ENQUETE) { check(enquete.isEmpty() && id.isNotBlank()) { "Enquete não confirmada." };enquete=id }
            }
            if (next.mostrarMenu && next.opcoes.isNotEmpty() && enquete.isEmpty()) {
                val atual=LeitorFluxos.ler(c).firstOrNull { it.fluxo.id==config.fluxo.id && it.fluxo.ativo && it.revisao==config.revisao }
                check(atual!=null && !c.getSharedPreferences("api_local",Context.MODE_PRIVATE).getBoolean("wca_pausado",false)) { "Fluxo alterado ou WCA pausado." }
                val menu=next.opcoes.joinToString("\n") { o -> if (o.descricao.isBlank()) o.resposta else o.resposta + " — " + o.descricao }
                val espera=intervaloMs-(SystemClock.elapsedRealtime()-ultimaAcao);if(espera>0) Thread.sleep(espera)
                transporte.enviar(c,config,e.conversa,MotorFluxo.Acao(MotorFluxo.TipoAcao.TEXTO,menu,emptyList()));ultimaAcao=SystemClock.elapsedRealtime()
            }
            if (next.encerrado) dbh.remover(db,e) else dbh.guardar(db,e,config.fluxo.id,config.revisao,next.etapa,enquete,"AGUARDANDO")
        } catch (_: Exception) { dbh.bloquear(e) }
    }
    /** Sem acessar o diário em paralelo ao processamento e sem expor conteúdo das conversas. */
    fun contarBloqueadas(c: Context, callback: (Long) -> Unit) { try { fila.execute { callback(runCatching { banco(c).totalBloqueadas() }.getOrDefault(-1)) } } catch (_: Exception) { callback(-1) } }
    fun limparSessoes(c: Context, callback: (Boolean) -> Unit) { try { fila.execute { callback(runCatching { banco(c).zerarSessoes(); true }.getOrDefault(false)) } } catch (_: Exception) { callback(false) } }
}
