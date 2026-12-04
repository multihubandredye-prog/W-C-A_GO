"""Pedido dev151: inserir as tarefas 031-obterAvatar e 032-listarGrupos da referencia.

No projeto Tasker (`id_3129.prj-6.xml`) as duas chamam o dispatcher
003-PROCESSAR_REQUEST_MIDIA_WHATSAPP com type=get_avatar_message /
list_group_message. Aqui elas viram consultas da API local: nao tem gatilho,
nao tem destinatario e nao enviam nada — leem a API e devolvem o JSON.

O projeto nao compila neste ambiente (sem SDK), entao os testes leem o fonte.
"""
import pathlib
import unittest

RAIZ = pathlib.Path(__file__).resolve().parent.parent
TAREFAS = RAIZ / "app/src/main/java/com/wca/independente/tarefas"
EXECUCAO = (TAREFAS / "ExecucaoTarefas.java").read_text(encoding="utf-8")
MOTOR = (TAREFAS / "MotorFluxo.java").read_text(encoding="utf-8")
DESPACHANTE = (TAREFAS / "DespachanteFluxos.kt").read_text(encoding="utf-8")
AVULSO = (TAREFAS / "ExecutorAvulso.kt").read_text(encoding="utf-8")
TELA = (TAREFAS / "TelaEnvioAvulso.kt").read_text(encoding="utf-8")
ARMAZEM = (TAREFAS / "ArmazenamentoFluxos.kt").read_text(encoding="utf-8")
LEITOR = (TAREFAS / "LeitorFluxos.kt").read_text(encoding="utf-8")
GERENCIADOR = (TAREFAS / "GerenciadorFluxos.kt").read_text(encoding="utf-8")
EDITOR = (RAIZ / "app/src/main/assets/tarefas-editor.html").read_text(encoding="utf-8")
EXTRA = (RAIZ / "tools/assets/avulso-extra.js").read_text(encoding="utf-8")
AVULSAS = (RAIZ / "app/src/main/assets/tarefas-avulsas.html").read_text(encoding="utf-8")


class TiposNovos(unittest.TestCase):
    def test_tipos_existem_nos_dois_enums(self):
        self.assertIn("OBTER_AVATAR, LISTAR_GRUPOS }", EXECUCAO)
        self.assertIn("OBTER_AVATAR, LISTAR_GRUPOS }", MOTOR)

    def test_consulta_nao_usa_destinatario(self):
        regra = EXECUCAO[EXECUCAO.index("public boolean usaDestinatarios()"):]
        regra = regra[:400]
        self.assertIn("Tipo.OBTER_AVATAR", regra)
        self.assertIn("Tipo.LISTAR_GRUPOS", regra)

    def test_consulta_nao_vai_para_o_status(self):
        regra = EXECUCAO[EXECUCAO.index("public boolean noStatus()"):]
        regra = regra[:300]
        self.assertIn("Tipo.OBTER_AVATAR", regra)
        self.assertIn("Tipo.LISTAR_GRUPOS", regra)


class ChamadasDaApi(unittest.TestCase):
    """031 e 032 na referencia: type=get_avatar_message e type=list_group_message."""

    def test_avatar_usa_o_endpoint_da_referencia(self):
        trecho = DESPACHANTE[DESPACHANTE.index("internal fun consultar"):]
        trecho = trecho[:900]
        self.assertIn('"/user/avatar?phone=$numero"', trecho)
        self.assertIn('dispositivo', trecho)

    def test_grupos_usa_a_lista_de_grupos_da_conta(self):
        trecho = DESPACHANTE[DESPACHANTE.index("internal fun consultar"):]
        self.assertIn('"/user/my/groups"', trecho[:1600])
        # a referencia grava nome e jid (list-group.json), nao o objeto inteiro
        self.assertIn('put("jid"', trecho[:2000])
        self.assertIn('put("nome"', trecho[:2000])

    def test_consulta_nao_passa_pelo_envio(self):
        trecho = DESPACHANTE[DESPACHANTE.index("internal fun consultar"):]
        antes = DESPACHANTE[:DESPACHANTE.index("internal fun consultar")]
        self.assertNotIn("OBTER_AVATAR", antes.split("fun montar")[0])
        self.assertIn("else -> error(\"Esta tarefa não é uma consulta.\")", trecho)


class MotorEArmazenamento(unittest.TestCase):
    def test_acao_valida_numero_do_avatar(self):
        self.assertIn('conteudo.matches("[0-9]{5,20}")', MOTOR)

    def test_armazenamento_aceita_as_consultas_sem_texto_de_envio(self):
        trecho = ARMAZEM[ARMAZEM.index("tipoAcao == MotorFluxo.TipoAcao.OBTER_AVATAR"):]
        trecho = trecho[:600]
        self.assertIn("Consulta não usa tarefa de envio", trecho)
        self.assertIn("Informe o número do avatar", trecho)

    def test_leitor_nao_exige_tarefa_texto_em_consulta(self):
        trecho = LEITOR[LEITOR.index("fun lerTarefaTexto"):]
        trecho = trecho[:500]
        self.assertIn('a.optString("tipo")=="OBTER_AVATAR"', trecho)
        self.assertIn('a.optString("tipo")=="LISTAR_GRUPOS"', trecho)

    def test_perfil_aceita_perfil_so_de_consulta(self):
        self.assertIn("it.tipo==MotorFluxo.TipoAcao.OBTER_AVATAR", LEITOR)
        self.assertIn("it.tipo==MotorFluxo.TipoAcao.LISTAR_GRUPOS", LEITOR)


class Execucao(unittest.TestCase):
    def test_gerenciador_chama_a_consulta_uma_vez_sem_destino(self):
        self.assertIn('if(consulta) listOf("")', GERENCIADOR)
        self.assertIn("transporte.consultar(c,config.dispositivo,enviada)", GERENCIADOR)
        self.assertIn("fun consultar(c: Context, dispositivo: String, acao: MotorFluxo.Acao): String", GERENCIADOR)

    def test_transporte_de_teste_nao_quebra(self):
        # Os transportes dos testes nao implementam consultar; a interface tem padrao.
        trecho = GERENCIADOR[GERENCIADOR.index("internal interface Transporte"):]
        trecho = trecho[:700]
        self.assertIn('error("Consulta não suportada por este transporte.")', trecho)

    def test_aba_avulsa_consulta_sem_chat(self):
        trecho = AVULSO[AVULSO.index("fun consultar"):]
        trecho = trecho[:800]
        self.assertIn("DespachanteFluxos.consultar", trecho)

    def test_painel_desvia_antes_de_pedir_destinatario(self):
        trecho = TELA[TELA.index("val soConsulta"):]
        trecho = trecho[:1400]
        self.assertIn("ExecutorAvulso.consultar", trecho)
        self.assertIn("Consulta não se mistura com tarefas de envio", trecho)


class Interface(unittest.TestCase):
    def test_opcoes_entram_no_seletor(self):
        self.assertIn("opcao('Obter avatar','avatar','OBTER_AVATAR'", EDITOR)
        self.assertIn("opcao('Listar grupos','grupos','LISTAR_GRUPOS'", EDITOR)

    def test_rotulo_da_tarefa(self):
        self.assertIn("a.tipo==='OBTER_AVATAR'?tr('Obter avatar')", EDITOR)
        self.assertIn("a.tipo==='LISTAR_GRUPOS'?tr('Listar grupos')", EDITOR)

    def test_campo_do_numero_e_validacao(self):
        self.assertIn("vincular(a,'conteudo',input(box,tr('Número (só dígitos, com DDI)'", EDITOR)
        self.assertIn("a.tipo==='OBTER_AVATAR'&&!/^[0-9]{5,20}$/", EDITOR)

    def test_gerador_nao_quebra_e_aba_tem_as_duas(self):
        # a aba e gerada a partir do editor: as duas opcoes precisam sobreviver ao gerador
        self.assertIn("'OBTER_AVATAR','LISTAR_GRUPOS'", AVULSAS)
        self.assertIn("'OBTER_AVATAR'", AVULSAS)
        self.assertIn("'LISTAR_GRUPOS'", AVULSAS)

    def test_js_mostra_o_resultado_da_consulta(self):
        self.assertIn("function envioConsultas(json,falhas)", EXTRA)
        self.assertIn("Resultado da consulta", EXTRA)
        self.assertIn("Consulta não se mistura com tarefas de envio", EXTRA)

    def test_aba_avulsa_sem_destinatario_para_consulta(self):
        self.assertIn("const consulta=['OBTER_AVATAR','LISTAR_GRUPOS']", EXTRA)


if __name__ == "__main__":
    unittest.main()
