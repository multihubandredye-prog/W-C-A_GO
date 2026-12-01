import pathlib, unittest
BASE=pathlib.Path(__file__).resolve().parents[1]/'app/src/main/java/com/wca/independente'
class AnimacaoDialogoTest(unittest.TestCase):
 def test_conteudo_entrada_saida_e_web(self):
  s=(BASE/'DialogoAnimado.kt').read_text()
  for text in ('content.alpha = 0f','scaleX(.55f)','alpha(1f)','alpha(0f)','htmlDireto','withEndAction { finalizar() }','FLAG_NOT_TOUCHABLE'):
   self.assertIn(text,s)
  self.assertLess(s.index('override fun dismiss()'),s.index('aoFechar() } finally'))
 def test_dialogos_usam_classe_comum(self):
  for name in ('MenuWca','DialogoWca','CaixaPostal','ConfiguracoesApi','Avaliacoes','Avisos','RenovacaoPremium','ResultadoPremium','Premium','Conexoes','MainActivity','ProgressoReinicio'):
   self.assertIn('DialogoAnimado(', (BASE/(name+'.kt')).read_text(),name)

 def test_borda_de_premium_em_telas_html(self):
  s=(BASE/'MolduraDialogo.kt').read_text()
  for text in ('transform:scale(.55)','wcaEntrada','wcaBorda','wcaSaida','240% 240%','linear-gradient(115deg,#11a5c0,#b5fb2a,#e0bf4d,#11a5c0)'):
   self.assertIn(text,s)
  for name in ('MenuWca','DialogoWca','CaixaPostal','ConfiguracoesApi','Avaliacoes','Avisos','RenovacaoPremium','ResultadoPremium','ProgressoReinicio','Conexoes'):
   self.assertIn('MolduraDialogo.aplicar(', (BASE/(name+'.kt')).read_text(),name)
