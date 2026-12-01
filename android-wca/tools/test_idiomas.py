import json, pathlib, re, unittest
ROOT=pathlib.Path(__file__).resolve().parents[1]/'app/src/main'
class IdiomasTest(unittest.TestCase):
 def test_catalogos_com_mesmas_chaves(self):
  cats={lang:json.loads((ROOT/'assets/idiomas'/f'{lang}.json').read_text()) for lang in ('pt','en','it','fr','ru')}
  for lang,c in cats.items():
   self.assertEqual(set(c),set(cats['pt']),lang)
   self.assertTrue(all(isinstance(v,str) and v.strip() for v in c.values()),lang)
  for key in ('INSTALAÇÃO','CONEXÕES','RECEBIMENTOS','Idioma do aparelho','Animação ao abrir e fechar janelas'):
   self.assertIn(key,cats['pt'])
 def test_config_nao_altera_api_e_animacao(self):
  s=(ROOT/'java/com/wca/independente/IdiomaWca.kt').read_text()
  self.assertIn('configuracoes_aplicativo',s);self.assertIn('Resources.getSystem()',s);self.assertNotIn('HttpURLConnection',s)
  d=(ROOT/'java/com/wca/independente/DialogoAnimado.kt').read_text();self.assertGreaterEqual(d.count('IdiomaWca.animacoes(owner)'),2)
  mold=(ROOT/'java/com/wca/independente/MolduraDialogo.kt').read_text();self.assertIn('if(!window.wcaAnimacoes)',mold);self.assertIn('wcaBordaDupla 6s linear infinite',mold)
