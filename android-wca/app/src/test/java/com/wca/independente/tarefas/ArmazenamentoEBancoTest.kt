package com.wca.independente.tarefas

import android.content.Context
import org.robolectric.RuntimeEnvironment
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[28])
class ArmazenamentoEBancoTest {
    private lateinit var c: Context
    @Before fun preparar() { c=RuntimeEnvironment.getApplication(); c.deleteDatabase("atendimentos-wca.db"); c.filesDir.resolve("tarefas").deleteRecursively() }
    private fun evento(id: String,chat: String="123@s.whatsapp.net",autor: String="123@s.whatsapp.net") = MotorFluxo.Evento("5511999999999",chat,autor,id,MotorFluxo.Origem.INDIVIDUAL,MotorFluxo.TipoEvento.TEXTO,false,"oi", emptyList(),"")
    private fun dados()=JSONObject().put("versao",1).put("fluxos", JSONArray().put(JSONObject().put("id","f1").put("nome","Atendimento").put("conta","5511999999999").put("dispositivo","id-1").put("origem","AMBOS").put("tipoGatilho","TEXTO").put("comparacao","IGUAL").put("gatilho","oi").put("inicio","inicio").put("ativo",false).put("etapas",JSONArray().put(JSONObject().put("id","inicio").put("acoes",JSONArray().put(JSONObject().put("tipo","TEXTO").put("conteudo","Bem-vindo").put("opcoes",JSONArray()))).put("opcoes",JSONArray())))))
    @Test fun salvaELerPreservaArquivoSeEntradaInvalida() {
        val j=dados();ArmazenamentoFluxos.salvar(c,j.toString());val before=ArmazenamentoFluxos.listar(c)
        val bad=dados();bad.getJSONArray("fluxos").getJSONObject(0).put("inicio","ausente")
        try { ArmazenamentoFluxos.salvar(c,bad.toString()); fail("aceitou destino inexistente") } catch (_: IllegalArgumentException) {}
        assertEquals(before,ArmazenamentoFluxos.listar(c)); assertEquals("f1",LeitorFluxos.ler(c)[0].fluxo.id)
    }
    @Test fun midiaInexistenteNaoPodeSerSalva() {
        val j=dados();val action=j.getJSONArray("fluxos").getJSONObject(0).getJSONArray("etapas").getJSONObject(0).getJSONArray("acoes").getJSONObject(0)
        action.put("tipo","IMAGEM").put("conteudo","0".repeat(32))
        try { ArmazenamentoFluxos.salvar(c,j.toString());fail("mídia ausente aceita") } catch (_: IllegalArgumentException) {}
        assertEquals(0,JSONObject(ArmazenamentoFluxos.listar(c)).getJSONArray("fluxos").length())
    }
    @Test fun bancoDeduplicaEIsolaAutoresERecuperaInterrupcao() {
        val banco=BancoTarefas(c);val db=banco.writableDatabase;val a=evento("m1"); val b=evento("m1",autor="456@s.whatsapp.net")
        assertTrue(banco.registrarEvento(db,a,10));assertFalse(banco.registrarEvento(db,a,11));assertTrue(banco.registrarEvento(db,b,11))
        banco.guardar(db,a,"f1","rev","menu","poll","EXECUTANDO");banco.guardar(db,b,"f1","rev","menu","","AGUARDANDO")
        banco.recuperarInterrompidos();assertEquals("BLOQUEADO",banco.sessao(db,a)?.estado);assertEquals("AGUARDANDO",banco.sessao(db,b)?.estado);assertEquals(1,banco.totalBloqueadas())
        banco.zerarSessoes();assertNull(banco.sessao(db,a));assertFalse(banco.registrarEvento(db,a,12));banco.close()
    }
    @Test fun fluxoComTransporteSimuladoDeduplicaEVotoPrecisaSerDaEnqueteCorreta() {
        val j=dados();val f=j.getJSONArray("fluxos").getJSONObject(0);f.put("ativo",true)
        val first=f.getJSONArray("etapas").getJSONObject(0)
        first.getJSONArray("acoes").put(JSONObject().put("tipo","ENQUETE").put("conteudo","Qual?").put("opcoes",JSONArray().put("A").put("B")))
        first.getJSONArray("opcoes").put(JSONObject().put("resposta","A").put("destino","fim"))
        f.getJSONArray("etapas").put(JSONObject().put("id","fim").put("acoes",JSONArray().put(JSONObject().put("tipo","TEXTO").put("conteudo","Obrigado").put("opcoes",JSONArray()))).put("opcoes",JSONArray()))
        ArmazenamentoFluxos.salvar(c,j.toString())
        val envios=mutableListOf<MotorFluxo.TipoAcao>()
        val falso=object: GerenciadorFluxos.Transporte {
            override fun verificar(c:Context,config:LeitorFluxos.Config) {}
            override fun enviar(c:Context,config:LeitorFluxos.Config,chat:String,acao:MotorFluxo.Acao):String {
                assertEquals("123@s.whatsapp.net",chat);envios.add(acao.tipo)
                return if(acao.tipo==MotorFluxo.TipoAcao.ENQUETE) "poll-123" else "msg-enviada"
            }
        }
        GerenciadorFluxos.processar(c,evento("1"),falso,0)
        GerenciadorFluxos.processar(c,evento("1"),falso,0)
        assertEquals(listOf(MotorFluxo.TipoAcao.TEXTO,MotorFluxo.TipoAcao.ENQUETE),envios)
        fun voto(id:String,origem:String)=MotorFluxo.Evento("5511999999999","123@s.whatsapp.net","123@s.whatsapp.net",id,MotorFluxo.Origem.INDIVIDUAL,MotorFluxo.TipoEvento.RESPOSTA_ENQUETE,false,"",listOf("A"),origem)
        GerenciadorFluxos.processar(c,voto("2","outra"),falso,0);assertEquals(2,envios.size)
        GerenciadorFluxos.processar(c,voto("3","poll-123"),falso,0);assertEquals(3,envios.size)
        assertEquals(MotorFluxo.TipoAcao.TEXTO,envios.last())
        // Um menu textual é montado a partir das opções e encaminha para a próxima etapa.
        first.getJSONArray("acoes").remove(1); first.put("mostrarMenu",true)
        first.getJSONArray("opcoes").getJSONObject(0).put("descricao","Suporte")
        ArmazenamentoFluxos.salvar(c,j.toString())
        val conteudos=mutableListOf<String>()
        val menu=object: GerenciadorFluxos.Transporte {
            override fun verificar(c:Context,config:LeitorFluxos.Config) {}
            override fun enviar(c:Context,config:LeitorFluxos.Config,chat:String,acao:MotorFluxo.Acao):String { conteudos.add(acao.conteudo);return "enviada" }
        }
        GerenciadorFluxos.processar(c,evento("menu-1"),menu,0)
        assertEquals(listOf("Bem-vindo","A — Suporte"),conteudos)
        GerenciadorFluxos.processar(c,MotorFluxo.Evento("5511999999999","123@s.whatsapp.net","123@s.whatsapp.net","menu-2",MotorFluxo.Origem.INDIVIDUAL,MotorFluxo.TipoEvento.TEXTO,false,"A",emptyList(),""),menu,0)
        assertEquals("Obrigado",conteudos.last())
        var tentativas=0
        val falho=object: GerenciadorFluxos.Transporte {
            override fun verificar(c:Context,config:LeitorFluxos.Config) {}
            override fun enviar(c:Context,config:LeitorFluxos.Config,chat:String,acao:MotorFluxo.Acao):String { tentativas++;throw java.io.IOException("resultado incerto") }
        }
        GerenciadorFluxos.processar(c,evento("4"),falho,0)
        GerenciadorFluxos.processar(c,evento("5"),falho,0)
        assertEquals(1,tentativas)
        val banco=BancoTarefas(c);assertEquals("BLOQUEADO",banco.sessao(banco.readableDatabase,evento("4"))?.estado);banco.close()
    }
    @Test fun copiaMidiaPrivadaERecusaTipoIncorreto() {
        val provider=object : android.content.ContentProvider() {
            override fun onCreate()=true
            override fun getType(uri:android.net.Uri):String = "image/png"
            override fun query(uri:android.net.Uri, projection:Array<out String>?, selection:String?, selectionArgs:Array<out String>?, sortOrder:String?):android.database.Cursor? = null
            override fun insert(uri:android.net.Uri, values:android.content.ContentValues?):android.net.Uri? = null
            override fun delete(uri:android.net.Uri, selection:String?, selectionArgs:Array<out String>?)=0
            override fun update(uri:android.net.Uri, values:android.content.ContentValues?, selection:String?, selectionArgs:Array<out String>?)=0
        }
        org.robolectric.shadows.ShadowContentResolver.registerProviderInternal("midia-teste",provider)
        val uri=android.net.Uri.parse("content://midia-teste/imagem")
        org.robolectric.Shadows.shadowOf(c.contentResolver).registerInputStream(uri,java.io.ByteArrayInputStream(byteArrayOf(1,2,3,4)))
        val id=ArmazenamentoFluxos.importar(c,uri,"image")
        assertTrue(id.matches(Regex("[a-f0-9]{32}")));assertArrayEquals(byteArrayOf(1,2,3,4),ArmazenamentoFluxos.arquivoMidia(c,id).readBytes())
        try { ArmazenamentoFluxos.importar(c,uri,"audio");fail("aceitou MIME incorreto") } catch (_:IllegalArgumentException) {}
        try { ArmazenamentoFluxos.arquivoMidia(c,"../imagem");fail("aceitou caminho") } catch (_:IllegalArgumentException) {}
    }
    @Test fun montaContratosDaApiParaTextoMidiasEEnquete() {
        val chat="123@s.whatsapp.net";val bytes=byteArrayOf(0,1,2,3,4)
        val dir=c.filesDir.resolve("tarefas/midias");dir.mkdirs();val token="a".repeat(32);dir.resolve(token).writeBytes(bytes)
        val texto=DespachanteFluxos.montar(c,chat,MotorFluxo.Acao(MotorFluxo.TipoAcao.TEXTO,"Olá",emptyList()))
        assertEquals("/send/message",texto.first);assertEquals(chat,texto.second.getString("phone"));assertEquals("Olá",texto.second.getString("message"))
        for ((tipo,campo) in listOf(MotorFluxo.TipoAcao.IMAGEM to "image",MotorFluxo.TipoAcao.AUDIO to "audio",MotorFluxo.TipoAcao.VIDEO to "video")) {
            val p=DespachanteFluxos.montar(c,chat,MotorFluxo.Acao(tipo,token,emptyList()));assertEquals("/send/json/$campo",p.first)
            assertArrayEquals(bytes,android.util.Base64.decode(p.second.getString("${campo}_path"),android.util.Base64.NO_WRAP))
        }
        val poll=DespachanteFluxos.montar(c,chat,MotorFluxo.Acao(MotorFluxo.TipoAcao.ENQUETE,"Pergunta",listOf("A","B")))
        assertEquals("/send/poll",poll.first);assertEquals(1,poll.second.getInt("max_answer"));assertEquals("B",poll.second.getJSONArray("options").getString(1))
    }
}
