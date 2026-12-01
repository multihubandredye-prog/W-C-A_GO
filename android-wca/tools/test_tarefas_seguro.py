import pathlib, unittest
ROOT=pathlib.Path(__file__).resolve().parents[1]/"app/src/main"
class SegurancaTarefasTest(unittest.TestCase):
 def test_execucao_requer_ativacao_do_usuario(self):
  ger=(ROOT/"java/com/wca/independente/tarefas/GerenciadorFluxos.kt").read_text()
  self.assertIn("private const val EXECUCAO_LIBERADA = true",ger)
  editor=(ROOT/"assets/tarefas-editor.html").read_text()
  self.assertIn("ativo:false",editor)
  self.assertIn("Ativar respostas automáticas",editor)
  self.assertIn("window.confirm",editor)
  self.assertIn("if (!EXECUCAO_LIBERADA) return",ger)
  self.assertIn("recuperarInterrompidos()",ger)
  self.assertIn("matches.size==1",ger)
  receiver=(ROOT/"java/com/wca/independente/receiver/ServidorReceiver.kt").read_text()
  self.assertLess(receiver.index("MessageDigest.isEqual"), receiver.index("GerenciadorFluxos.receber"))
 def test_arquivo_privado_e_deduplicacao(self):
  storage=(ROOT/"java/com/wca/independente/tarefas/ArmazenamentoFluxos.kt").read_text()
  self.assertIn("c.filesDir",storage);self.assertIn("AtomicFile",storage);self.assertIn("MAX_MEDIA",storage)
  banco=(ROOT/"java/com/wca/independente/tarefas/BancoTarefas.kt").read_text()
  self.assertIn("PRIMARY KEY(conta,conversa,autor,evento)",banco)
  self.assertIn("estado='BLOQUEADO' WHERE estado='EXECUTANDO'",banco)
  self.assertIn("#app",(ROOT/"java/com/wca/independente/IdiomaWca.kt").read_text())
