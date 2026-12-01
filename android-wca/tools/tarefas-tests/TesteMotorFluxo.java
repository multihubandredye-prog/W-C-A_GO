import com.wca.independente.tarefas.MotorFluxo;
import java.util.*;
import static com.wca.independente.tarefas.MotorFluxo.*;
public class TesteMotorFluxo {
 static Evento ev(String conta, Origem origem, TipoEvento tipo, boolean proprio, String texto, String... votos) {
  return new Evento(conta,"chat","autor","msg1",origem,tipo,proprio,texto,Arrays.asList(votos));
 }
 static void ok(boolean b) { if(!b) throw new AssertionError(); }
 public static void main(String[] args) {
  Acao img=new Acao(TipoAcao.IMAGEM,"arquivo-privado",List.of()), texto=new Acao(TipoAcao.TEXTO,"Olá",List.of());
  Etapa menu=new Etapa("menu",List.of(texto,img,img),List.of(new Opcao("1","submenu"),new Opcao("2","fim")));
  Etapa sub=new Etapa("submenu",List.of(new Acao(TipoAcao.ENQUETE,"Escolha",List.of("A","B"))),List.of(new Opcao("A","fim"),new Opcao("B","menu")));
  Etapa fim=new Etapa("fim",List.of(new Acao(TipoAcao.AUDIO,"audio",List.of()),new Acao(TipoAcao.VIDEO,"video",List.of())),List.of());
  Fluxo f=new Fluxo("id","conta",true,Origem.INDIVIDUAL,TipoEvento.TEXTO,Comparacao.CONTEM,"oi","menu",List.of(menu,sub,fim));
  ok(MotorFluxo.avaliar(f,ev("conta",Origem.INDIVIDUAL,TipoEvento.TEXTO,false,"OI, tudo bem?"),null).get().acoes.size()==3);
  ok(MotorFluxo.avaliar(f,ev("outra",Origem.INDIVIDUAL,TipoEvento.TEXTO,false,"oi"),null).isEmpty());
  ok(MotorFluxo.avaliar(f,ev("conta",Origem.GRUPO,TipoEvento.TEXTO,false,"oi"),null).isEmpty());
  ok(MotorFluxo.avaliar(f,ev("conta",Origem.INDIVIDUAL,TipoEvento.TEXTO,true,"oi"),null).isEmpty());
  ok(MotorFluxo.avaliar(f,ev("conta",Origem.INDIVIDUAL,TipoEvento.TEXTO,false,"1"),"menu").get().etapa.equals("submenu"));
  ok(MotorFluxo.avaliar(f,ev("conta",Origem.INDIVIDUAL,TipoEvento.RESPOSTA_ENQUETE,false,"","A"),"submenu").get().encerrado);
  ok(MotorFluxo.avaliar(f,ev("conta",Origem.INDIVIDUAL,TipoEvento.RESPOSTA_ENQUETE,false,"","A","B"),"submenu").isEmpty());
  ok(MotorFluxo.avaliar(f,ev("conta",Origem.INDIVIDUAL,TipoEvento.TEXTO,false,"oi"),"etapa-removida").isEmpty());
  boolean invalid=false;try {new Fluxo("i","a",true,Origem.GRUPO,TipoEvento.TEXTO,Comparacao.IGUAL,"oi","menu",List.of(menu));}catch(IllegalArgumentException e){invalid=true;}ok(invalid);
  System.out.println("Motor: gatilho, escopo, múltiplas mídias, níveis e enquete OK");
 }
}
