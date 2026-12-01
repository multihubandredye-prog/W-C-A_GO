import pathlib, shutil, subprocess, tempfile, unittest
ROOT=pathlib.Path(__file__).resolve().parents[2]
class MotorFluxoTest(unittest.TestCase):
 @unittest.skipUnless(shutil.which("javac") and shutil.which("java"), "JDK necessário")
 def test_motor_puro(self):
  with tempfile.TemporaryDirectory() as out:
   source=ROOT/"android-wca/app/src/main/java/com/wca/independente/tarefas/MotorFluxo.java"
   test=ROOT/"android-wca/tools/tarefas-tests/TesteMotorFluxo.java"
   subprocess.run(["javac","-d",out,str(source),str(test)],check=True,capture_output=True)
   subprocess.run(["java","-cp",out,"TesteMotorFluxo"],check=True,capture_output=True)
