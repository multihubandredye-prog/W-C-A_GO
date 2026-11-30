import unittest
from pathlib import Path
BASE=Path(__file__).resolve().parents[1]/'app/src/main'
class RenovacaoPremiumTest(unittest.TestCase):
    def test_consulta_leitura_e_confirmacao(self):
        net=(BASE/'java/com/wca/independente/PremiumOnline.kt').read_text()
        screen=(BASE/'java/com/wca/independente/RenovacaoPremium.kt').read_text()
        html=(BASE/'assets/renovacao-premium.html').read_text()
        self.assertIn('call("/api?phone=$telefone")',net)
        self.assertIn('if (resposta.has("registered"))',net)
        self.assertIn('!data.has("registered")',screen)
        self.assertIn('não confirmou se há pedidos pendentes',screen)
        for part in ('pendingRequests','pendingRequest','pendente(latest) == null','telefoneEsperado','consultarRenovacao'):
            self.assertIn(part,screen+net)
        self.assertIn('if(d.name&&!dirty)',html)
        self.assertIn('Seus dados' if False else 'serão enviados ao servidor Premium',html)
        self.assertIn('ENVIAR PEDIDO',html)
        self.assertIn("PremiumForm.consultar()",html)
