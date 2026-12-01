from pathlib import Path
import unittest
BASE=Path(__file__).resolve().parents[1]/'app/src/main'
class AudioPreviaTest(unittest.TestCase):
    def test_reproducao_local_nao_grava_nem_chama(self):
        src=(BASE/'java/com/wca/independente/CaixaPostal.kt').read_text()
        html=(BASE/'assets/caixa-postal.html').read_text()
        for part in ('File("/storage/emulated/0").canonicalFile','arquivo.canonicalFile' if False else 'File(caminho).canonicalFile','20_000_000','setDataSource(it.fd)','prepareAsync()', 'liberarPlayer()'):
            self.assertIn(part,src)
        self.assertIn('não realiza uma chamada',html)
        self.assertNotIn('\"POST\"',src);self.assertNotIn('\"PUT\"',src)
        self.assertIn('botões de salvar' if False else 'ainda não' if False else 'não serão salvos',html)
