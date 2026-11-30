package com.wca.independente

import android.content.Context
import android.util.AtomicFile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** Cache próprio do APK; nunca mexe no arquivo do Tasker nem apaga registros por lista vazia. */
object RegistroDispositivos {
    private val lock = Any()
    fun temRegistros(context: Context): Boolean = synchronized(lock) {
        val file = File(context.filesDir, "connections/devices.json")
        if (!file.exists()) return@synchronized false
        // Conteúdo ilegível não deve liberar a criação de outra sessão.
        runCatching { JSONArray(file.readText()).length() > 0 }.getOrDefault(true)
    }
    fun telefonePrincipal(context: Context): String = synchronized(lock) {
        runCatching {
            val list = JSONArray(File(context.filesDir, "connections/devices.json").readText())
            val devices = (0 until list.length()).map { list.getJSONObject(it) }
            val principal = devices.firstOrNull { it.optBoolean("is_principal", false) } ?: devices.firstOrNull()
            principal?.optString("jid").orEmpty().substringBefore('@').substringBefore(':').filter { it.isDigit() }
        }.getOrDefault("")
    }
    fun situacaoPrincipal(context: Context, devices: JSONArray): String = synchronized(lock) {
        val file = File(context.filesDir, "connections/devices.json")
        val principal = runCatching {
            val list = JSONArray(file.readText())
            (0 until list.length()).map { list.getJSONObject(it) }.firstOrNull { it.optBoolean("is_principal", false) }?.optString("jid").orEmpty()
        }.getOrDefault("")
        fun phone(jid: String) = jid.substringBefore('@').filter { it.isDigit() }
        val wanted = phone(principal)
        if (wanted.isBlank()) return@synchronized "NÃO VERIFICADO"
        val found = (0 until devices.length()).map { devices.getJSONObject(it) }.firstOrNull { phone(it.optString("jid")) == wanted }
            ?: return@synchronized "NÃO VERIFICADO"
        val state = found.optString("state").lowercase()
        when {
            state == "logged_in" && found.optString("jid").isNotBlank() -> "CONECTADO"
            state == "connected" || state == "connecting" -> "CONECTANDO"
            state == "disconnected" -> "DESCONECTADO"
            else -> "NÃO VERIFICADO"
        }
    }
    fun sincronizar(context: Context, devices: JSONArray) = synchronized(lock) {
        val connected = (0 until devices.length()).map { devices.getJSONObject(it) }.filter {
            it.optString("state").equals("logged_in", true) && it.optString("jid").isNotBlank() && it.optString("jid") != "null"
        }
        if (connected.isEmpty()) return@synchronized
        val dir = File(context.filesDir, "connections"); check(dir.isDirectory || dir.mkdirs())
        val file = File(dir, "devices.json")
        val list = if (file.exists()) { check(file.length() in 1..1_000_000); JSONArray(file.readText()) } else JSONArray()
        fun number(jid: String) = jid.substringBefore('@').substringBefore(':')
        var changed = false
        val hasPrincipal = (0 until list.length()).any { list.getJSONObject(it).optBoolean("is_principal", false) }
        if (!hasPrincipal) {
            val first = (0 until list.length()).map { list.getJSONObject(it) }.firstOrNull { it.optString("jid").isNotBlank() }
            if (first != null) { first.put("is_principal", true); changed = true }
        }
        for (device in connected) {
            val jid = device.optString("jid"); val phone = number(jid)
            if (phone.isBlank()) continue
            val name = sequenceOf("display_name", "name", "push_name", "pushname").map { device.optString(it).trim() }.firstOrNull { it.isNotEmpty() && it != "null" }.orEmpty()
            val index = (0 until list.length()).firstOrNull { number(list.getJSONObject(it).optString("jid")) == phone }
            val now = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"))
            if (index == null) {
                val hasPrincipal = (0 until list.length()).any { list.getJSONObject(it).optBoolean("is_principal", false) }
                list.put(JSONObject().put("jid", jid).put("display_name", name.ifEmpty { phone }).put("is_principal", !hasPrincipal).put("connected", true).put("timestamp", now))
                changed = true
            } else if (name.isNotEmpty() && list.getJSONObject(index).optString("display_name") != name) {
                list.getJSONObject(index).put("display_name", name).put("timestamp", now); changed = true
            }
        }
        if (changed) {
            val atomic = AtomicFile(file); val out = atomic.startWrite()
            try { out.write(list.toString(2).toByteArray(Charsets.UTF_8)); atomic.finishWrite(out) }
            catch (e: Exception) { atomic.failWrite(out); throw e }
        }
    }
}
