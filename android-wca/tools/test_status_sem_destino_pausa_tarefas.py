"""Pedido dev144: status/apagar status sem destinatário, pausa entre tarefas e voltar em camadas.

Os testes leem o código-fonte: o projeto Android não compila neste ambiente (sem SDK),
então o que dá para garantir aqui é que as regras combinadas no pedido estão escritas
no lugar certo e que ninguém reintroduziu os bloqueios antigos.
"""
import pathlib
import re
import unittest

RAIZ = pathlib.Path(__file__).resolve().parent.parent
TAREFAS = RAIZ / "app/src/main/java/com/wca/independente/tarefas"
TELA = (TAREFAS / "TelaEnvioAvulso.kt").read_text(encoding="utf-8")
ARMAZEM = (TAREFAS / "ArmazenamentoEnvios.kt").read_text(encoding="utf-8")
MAIN = (RAIZ / "app/src/main/java/com/wca/independente/MainActivity.kt").read_text(encoding="utf-8")
EXTRA = (RAIZ / "tools/assets/avulso-extra.js").read_text(encoding="utf-8")
GERADOR = (RAIZ / "tools/gerar_avulsas.py").read_text(encoding="utf-8")


class StatusSemDestinatario(unittest.TestCase):
    def test_tela_aceita_so_status_e_so_apagar_com_zero_destinos(self):
        trecho = TELA[TELA.index("val publica=acoes.all"):]
        trecho = trecho[:300]
        self.assertIn("publicaStatus()", trecho)
        self.assertIn("Tipo.APAGAR_STATUS", trecho)
        self.assertIn("Tipo.APAGAR_STATUS_ID", trecho)

    def test_armazenamento_guarda_envio_so_de_apagar_status(self):
        trecho = ARMAZEM[ARMAZEM.index("val publica ="):]
        trecho = trecho[:600]
        for tipo in ("STATUS_TEXTO", "STATUS_IMAGEM", "STATUS_VIDEO", "APAGAR_STATUS", "APAGAR_STATUS_ID"):
            self.assertIn(tipo, trecho)
        self.assertIn("if (publica) quantosDestinos in 0..", ARMAZEM)

    def test_js_nao_pede_destinatario_para_status_nem_apagar(self):
        self.assertIn("const semDestino=['STATUS_TEXTO','STATUS_IMAGEM','STATUS_VIDEO','APAGAR_STATUS','APAGAR_STATUS_ID']", EXTRA)
        self.assertIn("if(!soNoStatus&&!destinos.length)", EXTRA)

    def test_bloqueio_de_apagar_com_outras_tarefas_foi_removido(self):
        self.assertNotIn("Apagar não combina com outras tarefas no mesmo envio", EXTRA)
        self.assertNotIn("Apagar não combina", TELA)


class PausaEntreTarefas(unittest.TestCase):
    def test_campo_na_secao_de_envio(self):
        self.assertIn("Intervalo entre tarefas (segundos)", EXTRA)
        self.assertIn("AV.intervaloTarefas", EXTRA)
        self.assertIn("intervaloTarefasSegundos", EXTRA)

    def test_pedido_leva_a_pausa_e_valida_limite(self):
        self.assertIn('val pausaTarefas=pedido.optInt("intervaloTarefasSegundos",0)', TELA)
        self.assertIn("require(pausaTarefas in 0..600)", TELA)

    def test_pausa_acontece_entre_tarefas_do_mesmo_destinatario(self):
        trecho = TELA[TELA.index("if (indice>0 && pausaTarefas>0)"):]
        trecho = trecho[:220]
        self.assertIn("Thread.sleep(pausaTarefas*1000L)", trecho)
        self.assertIn("envioFase", trecho)

    def test_envio_salvo_guarda_e_valida_a_pausa(self):
        self.assertIn('require(!novo.has("intervaloTarefasSegundos")', ARMAZEM)
        self.assertIn("AV.intervaloTarefas=Number(item.intervaloTarefasSegundos)||0", EXTRA)

    def test_mesclagem_considera_a_pausa(self):
        self.assertIn("(item.intervaloTarefasSegundos||0)", EXTRA)


class VoltarEmCamadas(unittest.TestCase):
    def test_main_activity_fecha_a_pagina_antes_da_janela(self):
        trecho = MAIN[MAIN.index("if (abaAtual == 3"):]
        trecho = trecho[:320]
        self.assertIn("telaEnvios?.voltar()", trecho)
        self.assertIn("dialogoEnvios?.dismiss()", trecho)

    def test_tela_consulta_o_dom_antes_de_fechar(self):
        self.assertIn("fun voltar(): Boolean", TELA)
        self.assertIn("CountDownLatch", TELA)
        self.assertIn("task-picker-overlay", TELA)

    def test_js_fecha_de_dentro_para_fora(self):
        trecho = EXTRA[EXTRA.index("window.avulsoVoltar=function()"):]
        trecho = trecho[:900]
        ordem = [trecho.index(c) for c in (".task-picker-overlay", ".salvos-overlay", "details.task-panel[open]")]
        self.assertEqual(ordem, sorted(ordem), "o seletor de tarefas tem que fechar antes da tarefa aberta")
        self.assertIn("fecharSeletorTarefa", trecho)


class NomeDoTipo(unittest.TestCase):
    def test_rotulos_dos_status_existem(self):
        for rotulo in ("Status de texto", "Status com imagem", "Status com vídeo", "Responder ao status"):
            self.assertIn(rotulo, EXTRA)

    def test_tarefa_nova_nasce_aberta(self):
        self.assertIn("painel.open=true;tarefasAbertas.add(a)", GERADOR)
        self.assertNotIn("painelParefaNova", GERADOR)


if __name__ == "__main__":
    unittest.main()
