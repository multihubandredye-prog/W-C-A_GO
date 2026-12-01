package com.wca.independente.receiver

import android.content.Context
import android.util.AtomicFile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Armazenamento privado. Não expõe ou inicia um endpoint. */
object HistoricoReceiver {
    private val lock = Any()
    private const val MAX_BYTES = 12_000_000L
    private fun file(context: Context) = File(context.filesDir, "receiver/historico.json")
    fun listar(context: Context): JSONArray = synchronized(lock) {
        val f = file(context)
        if (!f.exists()) return@synchronized JSONArray()
        require(f.isFile && f.length() <= MAX_BYTES) { "Histórico indisponível ou excede o limite." }
        val arr = JSONArray(f.readText(Charsets.UTF_8))
        require(arr.length() <= 50) { "Histórico inválido; arquivo preservado." }
        arr
    }
    /** Esvazia somente o histórico do receptor; serialize com novos eventos. */
    fun limpar(context: Context) = synchronized(lock) {
        val f = file(context)
        check(f.parentFile?.let { it.isDirectory || it.mkdirs() } == true)
        val a = AtomicFile(f); val out = a.startWrite()
        try { out.write("[]".toByteArray(Charsets.UTF_8)); a.finishWrite(out) }
        catch (e: Exception) { a.failWrite(out); throw e }
        MiniaturasReceiver.limpar(context, emptySet())
    }
    fun adicionar(context: Context, event: JSONObject) = synchronized(lock) {
        val current = listar(context)
        val next = JSONArray()
        val from = (current.length() - 49).coerceAtLeast(0)
        for (i in from until current.length()) next.put(current.getJSONObject(i))
        val miniatura = MiniaturasReceiver.criar(context, event)
        if (miniatura != null) event.put("miniatura", miniatura)
        next.put(event)
        val bytes = next.toString().toByteArray(Charsets.UTF_8)
        require(bytes.size <= MAX_BYTES) { "Histórico excede o limite; registro não salvo." }
        val f = file(context); check(f.parentFile?.let { it.isDirectory || it.mkdirs() } == true)
        val a = AtomicFile(f); val out = a.startWrite()
        try { out.write(bytes); a.finishWrite(out) } catch (e: Exception) { a.failWrite(out); throw e }
        val permitidos = (0 until next.length()).mapNotNull { next.optJSONObject(it)?.optString("miniatura") }.filter { it.isNotBlank() }.toSet()
        MiniaturasReceiver.limpar(context, permitidos)
    }
}
