package com.wca.independente.tarefas

import android.content.Context
import android.net.Uri
import android.util.AtomicFile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/** Rascunhos e mídias privados. Nunca modifica Tasker, configurações da API ou histórico. */
object ArmazenamentoFluxos {
    private val lock = Any()
    private const val MAX_JSON = 2_000_000
    private const val MAX_MEDIA = 25L * 1024L * 1024L
    private fun pasta(c: Context) = File(c.filesDir, "tarefas")
    private fun arquivo(c: Context) = File(pasta(c), "fluxos.json")
    private fun midias(c: Context) = File(pasta(c), "midias")
    private val token = Regex("[a-f0-9]{32}")

    fun listar(c: Context): String = synchronized(lock) {
        val f = arquivo(c)
        if (!f.exists()) return@synchronized JSONObject().put("versao", 1).put("fluxos", JSONArray()).toString()
        check(f.isFile && f.length() in 1..MAX_JSON.toLong()) { "Arquivo de fluxos inválido; dados preservados." }
        f.readText(Charsets.UTF_8).also { validar(c, it) }
    }

    /** Valida todo o documento antes de substituir o anterior. */
    fun salvar(c: Context, json: String) = synchronized(lock) {
        validar(c, json)
        val dir = pasta(c); check(dir.isDirectory || dir.mkdirs()) { "Pasta de tarefas indisponível." }
        val a = AtomicFile(arquivo(c)); val out = a.startWrite()
        try { out.write(json.toByteArray(Charsets.UTF_8)); a.finishWrite(out) }
        catch (e: Exception) { a.failWrite(out); throw e }
    }

    private fun texto(o: JSONObject, key: String, max: Int, obrigatorio: Boolean = true): String {
        require(o.has(key) && o.opt(key) is String) { "Campo inválido: $key" }
        val value = o.getString(key)
        require(value.length <= max && (!obrigatorio || value.isNotBlank())) { "Campo inválido: $key" }
        return value
    }
    private fun array(o: JSONObject, key: String, max: Int): JSONArray {
        val a = o.optJSONArray(key) ?: throw IllegalArgumentException("Lista inválida: $key")
        require(a.length() <= max) { "Lista excede o limite: $key" }
        return a
    }
    fun validar(c: Context, json: String) {
        require(json.toByteArray(Charsets.UTF_8).size <= MAX_JSON) { "Fluxos excedem o limite." }
        val root = JSONObject(json); require(root.optInt("versao", -1) == 1) { "Versão de fluxos não suportada." }
        val fluxos = array(root, "fluxos", 100); val ids = HashSet<String>()
        for (i in 0 until fluxos.length()) {
            val f = fluxos.getJSONObject(i)
            val id = texto(f, "id", 80); require(ids.add(id)) { "Identificador repetido." }
            texto(f, "nome", 120); val conta = texto(f, "conta", 150); texto(f, "dispositivo", 150)
            require(f.opt("ativo") is Boolean) { "Estado inválido." }
            val origem = MotorFluxo.Origem.valueOf(texto(f, "origem", 20))
            val tipo = MotorFluxo.TipoEvento.valueOf(texto(f, "tipoGatilho", 30))
            val comp = MotorFluxo.Comparacao.valueOf(texto(f, "comparacao", 20))
            val gatilho = texto(f, "gatilho", 1000, false); val inicio = texto(f, "inicio", 80)
            val etapasJson = array(f, "etapas", 200); val etapas = ArrayList<MotorFluxo.Etapa>()
            for (j in 0 until etapasJson.length()) {
                val e = etapasJson.getJSONObject(j); val acoesJson = array(e, "acoes", 30)
                val opcoesJson = array(e, "opcoes", 50); val acoes = ArrayList<MotorFluxo.Acao>(); val opcoes = ArrayList<MotorFluxo.Opcao>()
                for (k in 0 until acoesJson.length()) {
                    val a = acoesJson.getJSONObject(k); val tipoAcao = MotorFluxo.TipoAcao.valueOf(texto(a, "tipo", 20))
                    val conteudo = texto(a, "conteudo", 5000)
                    val escolhas = array(a, "opcoes", 20); val lista = ArrayList<String>()
                    for (n in 0 until escolhas.length()) {
                        require(escolhas.opt(n) is String); val valor = escolhas.getString(n)
                        require(valor.isNotBlank() && valor.length <= 200); lista.add(valor)
                    }
                    if (tipoAcao in setOf(MotorFluxo.TipoAcao.IMAGEM, MotorFluxo.TipoAcao.AUDIO, MotorFluxo.TipoAcao.VIDEO)) {
                        require(token.matches(conteudo) && File(midias(c), conteudo).isFile) { "Mídia privada não encontrada." }
                    }
                    acoes.add(MotorFluxo.Acao(tipoAcao, conteudo, lista))
                }
                for (k in 0 until opcoesJson.length()) {
                    val o=opcoesJson.getJSONObject(k); opcoes.add(MotorFluxo.Opcao(texto(o,"resposta",200), texto(o,"destino",80), if (o.has("descricao")) texto(o,"descricao",200,false) else ""))
                }
                require(acoes.count { it.tipo == MotorFluxo.TipoAcao.ENQUETE } <= 1) { "Cada etapa aceita no máximo uma enquete." }
                val enquete=acoes.firstOrNull { it.tipo == MotorFluxo.TipoAcao.ENQUETE }
                if (enquete != null && opcoes.isNotEmpty()) require(opcoes.all { o -> enquete.opcoes.any { it.trim().equals(o.resposta.trim(),true) } }) { "As respostas da etapa devem corresponder às opções da enquete." }
                require(!e.has("mostrarMenu") || e.opt("mostrarMenu") is Boolean) { "Opção de menu inválida." }
                etapas.add(MotorFluxo.Etapa(texto(e,"id",80),acoes,opcoes,e.optBoolean("mostrarMenu",false)))
            }
            MotorFluxo.Fluxo(id,conta,f.getBoolean("ativo"),origem,tipo,comp,gatilho,inicio,etapas)
        }
    }

    /** Copia URI escolhida pelo usuário; o token não revela nome nem caminho de origem. */
    fun importar(c: Context, uri: Uri, mimeEsperado: String): String {
        require(uri.scheme == "content" && mimeEsperado in setOf("image", "audio", "video"))
        val mime = c.contentResolver.getType(uri).orEmpty().lowercase(java.util.Locale.ROOT)
        require(mime.startsWith("$mimeEsperado/")) { "Tipo de arquivo não corresponde à ação." }
        val dir=midias(c); check(dir.isDirectory || dir.mkdirs())
        val id=UUID.randomUUID().toString().replace("-", ""); val destino=File(dir,id); val temporario=File(dir,".$id.tmp")
        try {
            val input=c.contentResolver.openInputStream(uri) ?: error("Arquivo indisponível.")
            input.use { source -> FileOutputStream(temporario).use { out ->
                val buffer=ByteArray(32 * 1024); var total=0L
                while (true) { val n=source.read(buffer); if(n<0) break; if(n==0) continue; total+=n
                    require(total <= MAX_MEDIA) { "Arquivo excede 25 MB." }; out.write(buffer,0,n)
                }
                require(total>0) { "Arquivo vazio." }; out.fd.sync()
            } }
            check(temporario.renameTo(destino)) { "Não foi possível guardar a mídia." }
            return id
        } finally { if (temporario.exists()) temporario.delete() }
    }
    fun arquivoMidia(c: Context, id: String): File {
        require(token.matches(id)); val f=File(midias(c),id); require(f.isFile) { "Mídia não encontrada." }; return f
    }
}
