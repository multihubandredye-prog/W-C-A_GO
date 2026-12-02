package com.wca.independente.tarefas;

import java.util.*;

/** Núcleo puro de decisão: não grava estado, não recebe webhook e não envia mensagens. */
public final class MotorFluxo {
    private MotorFluxo() {}
    public enum Comparacao { IGUAL, CONTEM, INICIA }
    public enum Origem { INDIVIDUAL, GRUPO, AMBOS }
    public enum TipoEvento { TEXTO, IMAGEM, AUDIO, VIDEO, ENQUETE, RESPOSTA_ENQUETE, HORARIO, QUALQUER, BOAS_VINDAS }
    public enum TipoAcao { TEXTO, IMAGEM, AUDIO, VIDEO, ENQUETE }

    public static final class Acao {
        public final TipoAcao tipo;
        public final String conteudo;
        public final List<String> opcoes;
        public final TarefaTexto tarefaTexto;
        public final String respostaId;
        public final Imagem imagem;
        public Acao(TipoAcao tipo, String conteudo, List<String> opcoes) {
            this(tipo,conteudo,opcoes,null);
        }
        public Acao(TipoAcao tipo, String conteudo, List<String> opcoes, TarefaTexto tarefaTexto) {
            this(tipo,conteudo,opcoes,tarefaTexto,"");
        }
        public Acao(TipoAcao tipo, String conteudo, List<String> opcoes, TarefaTexto tarefaTexto, String respostaId) {
            this(tipo,conteudo,opcoes,tarefaTexto,respostaId,null);
        }
        public Acao(TipoAcao tipo, String conteudo, List<String> opcoes, TarefaTexto tarefaTexto, String respostaId, Imagem imagem) {
            this.imagem=imagem;
            if (imagem!=null && (tipo!=TipoAcao.IMAGEM || tarefaTexto==null || tarefaTexto.citarMensagem)) throw new IllegalArgumentException("Imagem inválida");
            if (imagem!=null && tarefaTexto.digitandoSegundos>0 && imagem.legenda.trim().isEmpty()) throw new IllegalArgumentException("Digitação exige legenda");
            this.respostaId=Objects.requireNonNull(respostaId);
            if (!respostaId.isEmpty() && (tarefaTexto==null || !tarefaTexto.citarMensagem || respostaId.length()>200)) throw new IllegalArgumentException("Citação inválida");
            this.tarefaTexto=tarefaTexto;
            if (tarefaTexto!=null && (!((tipo==TipoAcao.TEXTO) || (tipo==TipoAcao.IMAGEM && imagem!=null)) || !tarefaTexto.mensagem.equals(conteudo))) throw new IllegalArgumentException("Tarefa de texto inválida");
            this.tipo = Objects.requireNonNull(tipo);
            this.conteudo = Objects.requireNonNull(conteudo);
            if (conteudo.trim().isEmpty()) throw new IllegalArgumentException("Conteúdo vazio");
            this.opcoes = Collections.unmodifiableList(new ArrayList<>(Objects.requireNonNull(opcoes)));
            if (tipo == TipoAcao.ENQUETE && (this.opcoes.size() < 2 || this.opcoes.stream().anyMatch(x -> x == null || x.trim().isEmpty())))
                throw new IllegalArgumentException("Enquete precisa de pelo menos duas opções");
        }
    }
    public static final class Imagem {
        public final String legenda;
        public final boolean visualizacaoUnica, comprimir;
        public Imagem(String legenda, boolean visualizacaoUnica, boolean comprimir) {
            this.legenda=Objects.requireNonNull(legenda);
            if (legenda.length()>5000) throw new IllegalArgumentException("Legenda muito longa");
            this.visualizacaoUnica=visualizacaoUnica; this.comprimir=comprimir;
        }
    }
    public static final class Opcao {
        public final String resposta, destino, descricao;
        public Opcao(String resposta, String destino) { this(resposta, destino, ""); }
        public Opcao(String resposta, String destino, String descricao) {
            this.resposta = Objects.requireNonNull(resposta).trim();
            this.destino = Objects.requireNonNull(destino); this.descricao = Objects.requireNonNull(descricao).trim();
            if (this.resposta.isEmpty() || destino.isEmpty()) throw new IllegalArgumentException("Opção inválida");
        }
    }
    public static final class Etapa {
        public final String id;
        public final List<Acao> acoes;
        public final List<Opcao> opcoes;
        public final boolean mostrarMenu;
        public final int posicaoMenu;
        public Etapa(String id, List<Acao> acoes, List<Opcao> opcoes) { this(id, acoes, opcoes, false); }
        public Etapa(String id, List<Acao> acoes, List<Opcao> opcoes, boolean mostrarMenu) { this(id,acoes,opcoes,mostrarMenu,acoes.size()); }
        public Etapa(String id, List<Acao> acoes, List<Opcao> opcoes, boolean mostrarMenu, int posicaoMenu) {
            if (posicaoMenu<0 || posicaoMenu>acoes.size()) throw new IllegalArgumentException("Ordem de menu inválida");
            this.posicaoMenu=posicaoMenu;
            this.id = Objects.requireNonNull(id); this.mostrarMenu=mostrarMenu;
            if (id.trim().isEmpty()) throw new IllegalArgumentException("Etapa sem ID");
            this.acoes = Collections.unmodifiableList(new ArrayList<>(Objects.requireNonNull(acoes)));
            this.opcoes = Collections.unmodifiableList(new ArrayList<>(Objects.requireNonNull(opcoes)));
            Set<String> vistos = new HashSet<>();
            for (Opcao o : this.opcoes) if (!vistos.add(normalizar(o.resposta))) throw new IllegalArgumentException("Opções duplicadas");
        }
    }
    public static final class Fluxo {
        public final String id, conta, gatilho, inicio;
        public final boolean ativo, incluirProprias, repetirGatilho;
        public final Origem origem;
        public final TipoEvento tipoGatilho;
        public final Comparacao comparacao;
        public final Map<String, Etapa> etapas;
        public Fluxo(String id, String conta, boolean ativo, Origem origem, TipoEvento tipoGatilho,
                     Comparacao comparacao, String gatilho, String inicio, List<Etapa> etapas) {
            this(id,conta,ativo,origem,tipoGatilho,comparacao,gatilho,inicio,etapas,false,false);
        }
        public Fluxo(String id, String conta, boolean ativo, Origem origem, TipoEvento tipoGatilho,
                     Comparacao comparacao, String gatilho, String inicio, List<Etapa> etapas, boolean incluirProprias, boolean repetirGatilho) {
            this.incluirProprias=incluirProprias; this.repetirGatilho=repetirGatilho;
            this.id = Objects.requireNonNull(id); this.conta = Objects.requireNonNull(conta);
            this.ativo = ativo; this.origem = Objects.requireNonNull(origem); this.tipoGatilho = Objects.requireNonNull(tipoGatilho);
            this.comparacao = Objects.requireNonNull(comparacao); this.gatilho = Objects.requireNonNull(gatilho).trim();
            this.inicio = Objects.requireNonNull(inicio);
            if (id.trim().isEmpty() || conta.trim().isEmpty() || inicio.trim().isEmpty()) throw new IllegalArgumentException("Identificação incompleta");
            if ((tipoGatilho == TipoEvento.QUALQUER || tipoGatilho == TipoEvento.BOAS_VINDAS) && !this.gatilho.isEmpty()) throw new IllegalArgumentException("Gatilho inesperado");
            if (tipoGatilho == TipoEvento.TEXTO && this.gatilho.isEmpty()) throw new IllegalArgumentException("Gatilho vazio");
            Map<String, Etapa> mapa = new LinkedHashMap<>();
            for (Etapa etapa : etapas) if (mapa.put(etapa.id, etapa) != null) throw new IllegalArgumentException("Etapa repetida");
            if (!mapa.containsKey(inicio)) throw new IllegalArgumentException("Etapa inicial ausente");
            for (Etapa e : mapa.values()) for (Opcao o : e.opcoes) if (!mapa.containsKey(o.destino)) throw new IllegalArgumentException("Destino inexistente");
            this.etapas = Collections.unmodifiableMap(mapa);
        }
    }
    public static final class Evento {
        public final String conta, conversa, remetente, id, texto, enqueteOriginal;
        public final Origem origem;
        public final TipoEvento tipo;
        public final boolean enviadoPorMim;
        public final long instante;
        public final List<String> escolhasEnquete;
        public Evento(String conta, String conversa, String remetente, String id, Origem origem, TipoEvento tipo,
                      boolean enviadoPorMim, String texto, List<String> escolhasEnquete, String enqueteOriginal) {
            this(conta,conversa,remetente,id,origem,tipo,enviadoPorMim,texto,escolhasEnquete,enqueteOriginal,System.currentTimeMillis());
        }
        public Evento(String conta, String conversa, String remetente, String id, Origem origem, TipoEvento tipo,
                      boolean enviadoPorMim, String texto, List<String> escolhasEnquete, String enqueteOriginal, long instante) {
            this.instante=instante;
            this.conta=Objects.requireNonNull(conta); this.conversa=Objects.requireNonNull(conversa);
            this.remetente=Objects.requireNonNull(remetente); this.id=Objects.requireNonNull(id);
            this.origem=Objects.requireNonNull(origem); this.tipo=Objects.requireNonNull(tipo);
            this.enviadoPorMim=enviadoPorMim; this.texto=Objects.requireNonNull(texto);
            this.enqueteOriginal=Objects.requireNonNull(enqueteOriginal);
            this.escolhasEnquete=Collections.unmodifiableList(new ArrayList<>(Objects.requireNonNull(escolhasEnquete)));
        }
    }
    public static final class Decisao {
        public final String etapa;
        public final List<Acao> acoes;
        public final List<Opcao> opcoes;
        public final boolean encerrado, mostrarMenu;
        public final int posicaoMenu;
        private Decisao(Etapa e) { etapa=e.id; acoes=e.acoes; opcoes=e.opcoes; encerrado=e.opcoes.isEmpty(); mostrarMenu=e.mostrarMenu; posicaoMenu=e.posicaoMenu; }
    }
    private static String normalizar(String s) { return s.trim().toLowerCase(Locale.ROOT); }
    private static boolean compara(String entrada, String alvo, Comparacao modo) {
        String a=normalizar(entrada), b=normalizar(alvo);
        if (b.isEmpty()) return false;
        switch (modo) { case IGUAL: return a.equals(b); case CONTEM: return a.contains(b); case INICIA: return a.startsWith(b); default: return false; }
    }
    /** O chamador isola estado por conta + conversa + remetente e só confirma após tratar a entrega. */
    public static Optional<Decisao> avaliar(Fluxo fluxo, Evento evento, String etapaAtual, String enqueteAguardada) {
        if (!fluxo.ativo || (evento.enviadoPorMim && !fluxo.incluirProprias) || evento.id.trim().isEmpty() || evento.conta.trim().isEmpty()
            || evento.conversa.trim().isEmpty() || evento.remetente.trim().isEmpty()
            || !fluxo.conta.equals(evento.conta) || (fluxo.origem != Origem.AMBOS && fluxo.origem != evento.origem)) return Optional.empty();
        if (etapaAtual == null) {
            if (fluxo.tipoGatilho == TipoEvento.QUALQUER || fluxo.tipoGatilho == TipoEvento.BOAS_VINDAS) {
                if (!EnumSet.of(TipoEvento.TEXTO,TipoEvento.IMAGEM,TipoEvento.AUDIO,TipoEvento.VIDEO,TipoEvento.ENQUETE).contains(evento.tipo)) return Optional.empty();
            } else if (evento.tipo != fluxo.tipoGatilho) return Optional.empty();
            if (!fluxo.gatilho.isEmpty()) {
                boolean corresponde = evento.tipo == TipoEvento.RESPOSTA_ENQUETE
                    ? evento.escolhasEnquete.stream().anyMatch(x -> compara(x, fluxo.gatilho, fluxo.comparacao))
                    : compara(evento.texto, fluxo.gatilho, fluxo.comparacao);
                if (!corresponde) return Optional.empty();
            }
            return Optional.of(new Decisao(fluxo.etapas.get(fluxo.inicio)));
        }
        Etapa atual = fluxo.etapas.get(etapaAtual);
        if (atual == null) return Optional.empty(); // não reiniciar silenciosamente um fluxo alterado
        // Um voto só pode avançar o menu da enquete efetivamente enviada nesta sessão.
        if (evento.tipo == TipoEvento.RESPOSTA_ENQUETE && (enqueteAguardada == null || enqueteAguardada.trim().isEmpty()
            || !enqueteAguardada.equals(evento.enqueteOriginal))) return Optional.empty();
        List<String> respostas = evento.tipo == TipoEvento.TEXTO ? Collections.singletonList(evento.texto)
            : evento.tipo == TipoEvento.RESPOSTA_ENQUETE ? evento.escolhasEnquete : Collections.emptyList();
        Set<String> destinos = new HashSet<>();
        for (String r : respostas) for (Opcao o : atual.opcoes) if (compara(r, o.resposta, Comparacao.IGUAL)) destinos.add(o.destino);
        if (destinos.size() != 1) return Optional.empty(); // múltiplas escolhas incompatíveis não seguem um ramo arbitrário
        return Optional.of(new Decisao(fluxo.etapas.get(destinos.iterator().next())));
    }
}
