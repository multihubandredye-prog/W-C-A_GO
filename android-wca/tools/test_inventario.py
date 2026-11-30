import unittest
import xml.etree.ElementTree as ET
import inventario

class InventarioTest(unittest.TestCase):
    def test_project_counts_match_source(self):
        report = inventario.generate()
        for name in inventario.PROJECTS:
            root = ET.parse(inventario.ROOT / 'task-project' / name).getroot()
            self.assertIn(f"Tarefas: {len(root.findall('Task'))}; perfis: {len(root.findall('Profile'))}; cenas: {len(root.findall('Scene'))}.", report)
        self.assertIn('001-CENTRAL_WHATS_CONNECT_API [wca]', report)
        self.assertIn('W-C-A_API_RECEIVE [wca]', report)
    def test_current_central_and_methods(self):
        report = inventario.generate()
        self.assertIn('central-wca-2.33.html', report)
        self.assertIn('runShell', report)
        self.assertIn('readFile', report)
    def test_report_does_not_dump_xml(self):
        report = inventario.generate()
        self.assertNotIn('<TaskerData', report)
        self.assertNotIn('<Bundle', report)

if __name__ == '__main__':
    unittest.main()
