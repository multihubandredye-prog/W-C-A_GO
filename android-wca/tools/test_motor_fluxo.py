import pathlib, shutil, subprocess, tempfile, unittest
ROOT=pathlib.Path(__file__).resolve().parents[2]
class MotorFluxoTest(unittest.TestCase):
 @unittest.skipUnless(shutil.which("javac") and shutil.which("java"), "JDK necessário")
 def test_motor_puro(self):
  with tempfile.TemporaryDirectory() as out:
   source=ROOT/"android-wca/app/src/main/java/com/wca/independente/tarefas/MotorFluxo.java"
   test=ROOT/"android-wca/tools/tarefas-tests/TesteMotorFluxo.java"
   subprocess.run(["javac","-encoding","UTF-8","-d",out,str(source),str(test)],check=True,capture_output=True)
   subprocess.run(["java","-cp",out,"TesteMotorFluxo"],check=True,capture_output=True)

 @unittest.skipUnless(shutil.which("javac") and shutil.which("java") and pathlib.Path("/home/user/.cache/wca-java/json.jar").exists(), "JDK e org.json necessários")
 def test_webhook_enquete(self):
  with tempfile.TemporaryDirectory() as out:
   base=ROOT/"android-wca/app/src/main/java/com/wca/independente/tarefas"
   jar="/home/user/.cache/wca-java/json.jar"
   test=ROOT/"android-wca/tools/tarefas-tests/TesteInterpretadorEvento.java"
   subprocess.run(["javac","-encoding","UTF-8","-cp",jar,"-d",out,str(base/"MotorFluxo.java"),str(base/"InterpretadorEvento.java"),str(test)],check=True,capture_output=True)
   subprocess.run(["java","-cp",out+":"+jar,"TesteInterpretadorEvento"],check=True,capture_output=True)
