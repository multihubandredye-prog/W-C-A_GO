import pathlib
import unittest
import xml.etree.ElementTree as ET

ROOT = pathlib.Path(__file__).resolve().parents[2]
BASE = ROOT / 'android-wca/app/src/main'
A = '{http://schemas.android.com/apk/res/android}'

class PermissoesTest(unittest.TestCase):
    def test_only_current_required_permissions_declared(self):
        root = ET.parse(BASE / 'AndroidManifest.xml').getroot()
        names = {x.get(A+'name') for x in root.findall('uses-permission')}
        self.assertEqual(names, {'android.permission.INTERNET', 'android.permission.POST_NOTIFICATIONS', 'android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS'})
        self.assertNotIn('android.permission.MANAGE_EXTERNAL_STORAGE', names)
    def test_buttons_are_conditioned_and_resume_rechecks(self):
        src = (BASE / 'java/com/wca/independente/MainActivity.kt').read_text()
        for value in ['if (missingInternet) shortcut', 'if (notificationsMissing) shortcut', 'if (batteryRestricted) shortcut', 'isIgnoringBatteryOptimizations(packageName)', 'Notificacoes.ativadas(this)', 'onResume()', 'requestPermissions(', 'ACTION_APP_NOTIFICATION_SETTINGS', 'ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS']:
            self.assertIn(value, src)
        self.assertNotIn('ABRIR CONFIGURAÇÕES DO APP', src)
        self.assertNotIn('API LOCAL • EXPERIMENTAL', src)
    def test_notification_does_not_promise_running_service(self):
        src = (BASE / 'java/com/wca/independente/Notificacoes.kt').read_text()
        self.assertIn('verificar o estado atual', src)
        self.assertNotIn('setOngoing(true)', src)

if __name__ == '__main__': unittest.main()
