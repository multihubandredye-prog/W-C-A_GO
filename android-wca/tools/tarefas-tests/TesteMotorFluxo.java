import com.wca.independente.tarefas.MotorFluxo;
import java.util.*;
import static com.wca.independente.tarefas.MotorFluxo.*;
public class TesteMotorFluxo {
 static Evento ev(String conta, Origem origem, TipoEvento tipo, boolean proprio, String texto, String... votos) {
  return new Evento(conta,"chat","autor","msg1",origem,tipo,proprio,texto,Arrays.asList(votos),"enquete-1");
 }
 static void ok(boolean b) { if(!b) throw new AssertionError(); }
 public static void main(String[] args) {
  Acao img=new Acao(TipoAcao.IMAGEM,"arquivo-privado",List.of()), texto=new Acao(TipoAcao.TEXTO,"Olá",List.of());
  Etapa ordenada=new Etapa("ordem",List.of(texto),List.of(new Opcao("a","ordem")),true,0);
  ok(ordenada.posicaoMenu==0);
  try { new Etapa("erro",List.of(texto),List.of(),true,2);throw new AssertionError("ordem inválida aceita"); } catch (IllegalArgumentException esperado) {}
  Etapa menu=new Etapa("menu",List.of(texto,img,img),List.of(new Opcao("1","submenu"),new Opcao("2","fim")));
  Etapa sub=new Etapa("submenu",List.of(new Acao(TipoAcao.ENQUETE,"Escolha",List.of("A","B"))),List.of(new Opcao("A","fim"),new Opcao("B","menu")));
  Etapa fim=new Etapa("fim",List.of(new Acao(TipoAcao.AUDIO,"audio",List.of()),new Acao(TipoAcao.VIDEO,"video",List.of())),List.of());
  Fluxo f=new Fluxo("id","conta",true,Origem.INDIVIDUAL,TipoEvento.TEXTO,Comparacao.CONTEM,"oi","menu",List.of(menu,sub,fim));
  ok(MotorFluxo.avaliar(f,ev("conta",Origem.INDIVIDUAL,TipoEvento.TEXTO,false,"OI, tudo bem?"),null,null).get().acoes.size()==3);
  ok(MotorFluxo.avaliar(f,ev("outra",Origem.INDIVIDUAL,TipoEvento.TEXTO,false,"oi"),null,null).isEmpty());
  ok(MotorFluxo.avaliar(f,ev("conta",Origem.GRUPO,TipoEvento.TEXTO,false,"oi"),null,null).isEmpty());
  ok(MotorFluxo.avaliar(f,ev("conta",Origem.INDIVIDUAL,TipoEvento.TEXTO,true,"oi"),null,null).isEmpty());
  ok(MotorFluxo.avaliar(f,ev("conta",Origem.INDIVIDUAL,TipoEvento.TEXTO,false,"1"),"menu",null).get().etapa.equals("submenu"));
  ok(MotorFluxo.avaliar(f,ev("conta",Origem.INDIVIDUAL,TipoEvento.RESPOSTA_ENQUETE,false,"","A"),"submenu","enquete-1").get().encerrado);
  ok(MotorFluxo.avaliar(f,ev("conta",Origem.INDIVIDUAL,TipoEvento.RESPOSTA_ENQUETE,false,"","A","B"),"submenu","enquete-1").isEmpty());
  ok(MotorFluxo.avaliar(f,ev("conta",Origem.INDIVIDUAL,TipoEvento.TEXTO,false,"oi"),"etapa-removida",null).isEmpty());
  ok(MotorFluxo.avaliar(f,ev("conta",Origem.INDIVIDUAL,TipoEvento.RESPOSTA_ENQUETE,false,"","A"),"submenu","outra-enquete").isEmpty());
  ok(MotorFluxo.avaliar(f,ev("conta",Origem.INDIVIDUAL,TipoEvento.RESPOSTA_ENQUETE,false,"","A"),"submenu",null).isEmpty());
  Fluxo ambos=new Fluxo("ambos","conta",true,Origem.AMBOS,TipoEvento.TEXTO,Comparacao.IGUAL,"oi","menu",List.of(menu,sub,fim));
  ok(MotorFluxo.avaliar(ambos,ev("conta",Origem.GRUPO,TipoEvento.TEXTO,false,"oi"),null,null).isPresent());
  ok(MotorFluxo.avaliar(ambos,ev("conta",Origem.INDIVIDUAL,TipoEvento.TEXTO,false,"oi"),null,null).isPresent());
  Fluxo desligado=new Fluxo("off","conta",false,Origem.AMBOS,TipoEvento.TEXTO,Comparacao.IGUAL,"oi","menu",List.of(menu,sub,fim));
  ok(MotorFluxo.avaliar(desligado,ev("conta",Origem.INDIVIDUAL,TipoEvento.TEXTO,false,"oi"),null,null).isEmpty());
  boolean invalid=false;try {new Fluxo("i","a",true,Origem.GRUPO,TipoEvento.TEXTO,Comparacao.IGUAL,"oi","menu",List.of(menu));}catch(IllegalArgumentException e){invalid=true;}ok(invalid);
  System.out.println("Motor: gatilho, escopo, múltiplas mídias, níveis e enquete OK");
 }
}
