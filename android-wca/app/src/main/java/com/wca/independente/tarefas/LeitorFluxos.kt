package com.wca.independente.tarefas

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

/** Lê somente configurações já validadas pelo armazenamento privado. */
object LeitorFluxos {
    data class Config(val fluxo: MotorFluxo.Fluxo, val dispositivo: String, val revisao: String)
    private fun canonical(v: Any?): String = when (v) {
        is JSONObject -> v.keys().asSequence().toList().sorted().joinToString(",", "{", "}") { JSONObject.quote(it)+":"+canonical(v.get(it)) }
        is JSONArray -> (0 until v.length()).joinToString(",", "[", "]") { canonical(v.get(it)) }
        is String -> JSONObject.quote(v)
        null, JSONObject.NULL -> "null"
        else -> v.toString()
    }
    fun ler(c: Context): List<Config> {
        val arr=JSONObject(ArmazenamentoFluxos.listar(c)).getJSONArray("fluxos")
        return (0 until arr.length()).map { i ->
            val f=arr.getJSONObject(i); val nodes=f.getJSONArray("etapas")
            val etapas=(0 until nodes.length()).map { j ->
                val e=nodes.getJSONObject(j); val aa=e.getJSONArray("acoes"); val oo=e.getJSONArray("opcoes")
                val acoes=(0 until aa.length()).map { k ->
                    val a=aa.getJSONObject(k);val opts=a.getJSONArray("opcoes")
                    MotorFluxo.Acao(MotorFluxo.TipoAcao.valueOf(a.getString("tipo")),a.getString("conteudo"),(0 until opts.length()).map { opts.getString(it) })
                }
                val opcoes=(0 until oo.length()).map { k -> val o=oo.getJSONObject(k);MotorFluxo.Opcao(o.getString("resposta"),o.getString("destino"),o.optString("descricao","")) }
                MotorFluxo.Etapa(e.getString("id"),acoes,opcoes,e.optBoolean("mostrarMenu",false))
            }
            val fluxo=MotorFluxo.Fluxo(f.getString("id"),f.getString("conta"),f.getBoolean("ativo"),MotorFluxo.Origem.valueOf(f.getString("origem")),MotorFluxo.TipoEvento.valueOf(f.getString("tipoGatilho")),MotorFluxo.Comparacao.valueOf(f.getString("comparacao")),f.getString("gatilho"),f.getString("inicio"),etapas)
            val hash=MessageDigest.getInstance("SHA-256").digest(canonical(f).toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it.toInt() and 255) }
            Config(fluxo,f.getString("dispositivo"),hash)
        }
    }
}
