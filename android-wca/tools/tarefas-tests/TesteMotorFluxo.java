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
  Etapa arvoreRaiz=new Etapa("raiz",List.of(),List.of(new Opcao("A","bloco"),new Opcao("B","subregra")),true);
  Etapa subregra=new Etapa("subregra",List.of(),List.of(new Opcao("3","tarefas-resposta"),new Opcao("4","bloco")),true);
  Etapa tarefasResposta=new Etapa("tarefas-resposta",List.of(texto,img),List.of());
  Fluxo perfilArvore=new Fluxo("arvore","conta",true,Origem.INDIVIDUAL,TipoEvento.TEXTO,Comparacao.IGUAL,"pp","raiz",List.of(arvoreRaiz,subregra,tarefasResposta,new Etapa("bloco",List.of(),List.of())));
  Decisao primeiro=MotorFluxo.avaliar(perfilArvore,ev("conta",Origem.INDIVIDUAL,TipoEvento.TEXTO,false,"pp"),null,null).orElseThrow();
  ok(primeiro.etapa.equals("raiz")&&primeiro.mostrarMenu);
  Decisao segundo=MotorFluxo.avaliar(perfilArvore,ev("conta",Origem.INDIVIDUAL,TipoEvento.TEXTO,false,"B"),primeiro.etapa,null).orElseThrow();
  ok(segundo.etapa.equals("subregra")&&segundo.mostrarMenu);
  Decisao terceiro=MotorFluxo.avaliar(perfilArvore,ev("conta",Origem.INDIVIDUAL,TipoEvento.TEXTO,false,"3"),segundo.etapa,null).orElseThrow();
  ok(terceiro.encerrado&&terceiro.acoes.size()==2&&terceiro.acoes.get(1).tipo==TipoAcao.IMAGEM);
  ok(MotorFluxo.avaliar(perfilArvore,ev("conta",Origem.INDIVIDUAL,TipoEvento.TEXTO,false,"4"),segundo.etapa,null).orElseThrow().etapa.equals("bloco"));
  System.out.println("Motor: gatilho, escopo, múltiplas mídias, níveis e enquete OK");
 }
}
