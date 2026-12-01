import pathlib, unittest
BASE=pathlib.Path(__file__).resolve().parents[1]/'app/src/main/java/com/wca/independente'
class AnimacaoDialogoTest(unittest.TestCase):
 def test_conteudo_entrada_saida_e_web(self):
  s=(BASE/'DialogoAnimado.kt').read_text()
  for text in ('content.alpha = 0f','scaleX(.94f)','alpha(1f)','alpha(0f)','postVisualStateCallback','withEndAction { finalizar() }','FLAG_NOT_TOUCHABLE'):
   self.assertIn(text,s)
  self.assertLess(s.index('override fun dismiss()'),s.index('aoFechar() } finally'))
 def test_dialogos_usam_classe_comum(self):
  for name in ('MenuWca','DialogoWca','CaixaPostal','ConfiguracoesApi','Avaliacoes','Avisos','RenovacaoPremium','ResultadoPremium','Premium','Conexoes','MainActivity','ProgressoReinicio'):
   self.assertIn('DialogoAnimado(', (BASE/(name+'.kt')).read_text(),name)
