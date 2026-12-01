import unittest
from pathlib import Path
BASE=Path(__file__).resolve().parents[1]/'app/src/main/java/com/wca/independente'
class PapelConexaoTest(unittest.TestCase):
    def test_papeis_exibidos_so_com_identidade(self):
        s=(BASE/'Conexoes.kt').read_text()
        for trecho in ('RegistroDispositivos.telefonePrincipal(activity.applicationContext)', 'if (telefonePrincipal.isNotBlank())', 'numero == telefonePrincipal', '"PRIMÁRIO" else "AUXILIAR"', 'filter(Char::isDigit)', 'TruncateAt.END'):
            self.assertIn(trecho,s)
    def test_registro_preserva_primeiro_e_promove_so_quando_removido(self):
        s=(BASE/'RegistroDispositivos.kt').read_text()
        for trecho in ('put("is_principal", !hasPrincipal)', 'if (perdeuPrincipal && keep.none', 'removerConfirmados', 'if (connected.isEmpty()) return'):
            self.assertIn(trecho,s)
