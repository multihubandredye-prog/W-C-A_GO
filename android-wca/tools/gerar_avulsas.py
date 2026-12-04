# -*- coding: utf-8 -*-
"""Gera tarefas-avulsas.html a partir de tarefas-editor.html.

A aba ENVIOS é o editor de perfis com uma camada em volta. Em vez de manter dois
arquivos (o que já corrompeu o HTML uma vez), este script monta o segundo:

  1. cabeçalho e CSS do editor + tools/assets/avulso.css
  2. seletor de contatos/grupos com as duas pontes (AvulsoBridge e FluxosBridge)
  3. patches da aba no código do editor (ver PATCHES)
  4. tools/assets/avulso-extra.js no fim do script

Edite SEMPRE tarefas-editor.html (ou os arquivos em tools/assets) e rode:

    python3 tools/gerar_avulsas.py

Nunca edite tarefas-avulsas.html à mão. O script confere que todo patch ainda
casa; se o editor mudou, ele para em vez de gerar um arquivo pela metade.
"""
from pathlib import Path
import sys

RAIZ = Path(__file__).resolve().parents[1]
ASSETS = RAIZ / "app/src/main/assets"
EXTRAS = Path(__file__).resolve().parent / "assets"
EDITOR = ASSETS / "tarefas-editor.html"
AVULSO = ASSETS / "tarefas-avulsas.html"

# (nome, trecho no editor, substituição). Cada trecho precisa existir exatamente
# uma vez: assim um editor alterado nunca gera aba quebrada em silêncio.
PATCHES = [
    (
        # O 'if(false)' existe so para manter o trecho original valido aqui: o ramo de
        # verdade continua no editor e precisa enxergar os tipos novos da agenda.
        "cabecalho da tarefa: tipo em destaque e resumo no lugar do destino",
        "resumo.append(el('strong',tr('Tarefa ')+(n+1)),el('span',a.tipo==='TEXTO'?",
        "resumo.append(el('strong',tr('Tarefa ')+(n+1)),el('b',ROTULO_TIPO[a.tipo]?tr(ROTULO_TIPO[a.tipo]):tr('Tarefa'),'task-type'),el('span',resumoTarefa(a),'muted'));"
        "if(false)resumo.append(el('strong',tr('Tarefa ')+(n+1)),el('span',a.tipo==='TEXTO'?",
    ),
    (
        # O aviso "Tarefa antiga" do editor de perfis aparecia no fim da cadeia de
        # tipos que a aba desenha. Os tipos da agenda (029/030/031) entram nessa
        # cadeia antes do else final, para o aviso nunca aparecer numa tarefa valida.
        "sem aviso de tarefa antiga na aba avulsa",
        "}else if(a.tipo==='APAGAR_STATUS'||a.tipo==='APAGAR_STATUS_ID'){",
        "}else if(a.tipo==='OBTER_AVATAR'||a.tipo==='ADICIONAR_AVATAR_AGENDA'||a.tipo==='REMOVER_AVATAR_AGENDA'){"
        "if(a.tipo==='OBTER_AVATAR'){box.append(el('p',tr('Consulta a API e devolve a foto do número informado. Não envia nada a ninguém.'),'muted'));"
        "vincular(a,'conteudo',input(box,tr('Número (só dígitos, com DDI)'),a.conteudo||'',v=>a.conteudo=String(v||'').replace(/\\D/g,''),true));"
        "const l=el('label',undefined,'forward-option'),cb=el('input');cb.type='checkbox';cb.checked=(a.opcoes||[]).includes('SALVAR');"
        "cb.onchange=()=>a.opcoes=cb.checked?['SALVAR']:(a.opcoes||[]).filter(x=>x!=='SALVAR');"
        "l.append(cb,document.createTextNode(' '+tr('Salvar a foto em Download')));box.append(l);"
        "const l2=el('label',undefined,'forward-option'),cb2=el('input');cb2.type='checkbox';cb2.checked=(a.opcoes||[]).includes('LID');"
        "cb2.onchange=()=>{a.opcoes=(a.opcoes||[]).filter(x=>x!=='LID');if(cb2.checked)a.opcoes.push('LID')};"
        "l2.append(cb2,document.createTextNode(' '+tr('O número é um LID')));box.append(l2)}"
        "else if(a.tipo==='ADICIONAR_AVATAR_AGENDA'){box.append(el('p',tr('Copia para a agenda do aparelho as fotos de perfil do WhatsApp dos seus contatos. Não envia nada a ninguém.'),'muted'));"
        "vincular(a,'conteudo',select(box,tr('Quais contatos'),(a.conteudo==='SO_SEM_FOTO'?'SO_SEM_FOTO':''),[['',tr('Atualizar todos')],['SO_SEM_FOTO',tr('Só os que estão sem foto')]],v=>a.conteudo=v))}"
        "else{box.append(el('p',tr('Apaga as fotos de perfil que estão na agenda do aparelho. Não mexe no WhatsApp e não envia nada.'),'muted'));a.conteudo=''}"
        "}else if(a.tipo==='APAGAR_STATUS'||a.tipo==='APAGAR_STATUS_ID'){",
    ),
    (
        # A tarefa nova ja vem marcada em painelTarefaNova, mas o painel so ficava
        # aberto no proximo desenho: aqui ela nasce aberta e entra em tarefasAbertas.
        "nova tarefa: painel novo nasce aberto na aba avulsa",
        "if(painelTarefaNova===a)painel.dataset.tarefaNova='1';",
        # Sem o "if(!painel.open)painel.dataset.tarefaNova=''": ele apagava a marca logo
        # depois de marcar, e fecharSeletorTarefa() nunca achava o painel para animar.
        "if(painelTarefaNova===a){painel.dataset.tarefaNova='1';painel.open=true;tarefasAbertas.add(a)}",
    ),
    (
        "estado: tarefasAbertas precisa continuar recriavel",
        "let tarefasAbertas=new WeakSet();const blocosAbertos=new WeakSet(),gatilhosExpandidos=new WeakSet();",
        "let tarefasAbertas=new WeakSet(),blocosAbertos=new WeakSet(),gatilhosExpandidos=new WeakSet();",
    ),
    (
        # O <summary> nativo tambem alterna o <details>. Como o handler ja abre/fecha,
        # o toque mudava duas vezes e a tarefa "nao abria" (ou abria e fechava na hora).
        "toque no cabecalho abre de verdade e recolhe as outras",
        "resumo.addEventListener('click',ev=>{ev.preventDefault();if(painel.open){fecharPainel(painel);return}painel.open=true;tarefasAbertas.add(a);animarPainel(painel,true)});",
        "resumo.addEventListener('click',ev=>{ev.preventDefault();"
        "const jaAberto=painel.open;"
        "if(jaAberto){fecharPainel(painel);tarefasAbertas.delete(a);return}"
        "tarefasAbertas=new WeakSet();tarefasAbertas.add(a);"
        "[...document.querySelectorAll('.task-panel')].forEach(outro=>{if(outro!==painel&&outro.open)outro.open=false});"
        "painel.open=true;animarPainel(painel,true)});",
    ),
    (
        "abrir uma tarefa recolhe as outras",
        "painel.addEventListener('toggle',()=>{if(painel.open)tarefasAbertas.add(a);else tarefasAbertas.delete(a)});",
        # O <details> dispara 'toggle' de forma assincrona: quando o painel ja foi
        # removido da tela (novo desenho), 'document' pode nao existir mais e o
        # manipulador estourava. Aqui ele so mexe no estado e num documento vivo.
        "painel.addEventListener('toggle',()=>{"
        "if(painel.open){"
        "tarefasAbertas=new WeakSet();tarefasAbertas.add(a);"
        "const raiz=painel.parentNode;"
        "if(raiz)raiz.querySelectorAll('.task-panel').forEach(outro=>{if(outro!==painel&&outro.open)outro.open=false});"
        "}else tarefasAbertas.delete(a)});",
    ),
    (
        "midia: ponte da aba",
        "if(window.FluxosBridge)window.FluxosBridge.escolherMidia(cfg.tipo)",
        "const p=ponteAvulsa();if(p&&p.escolherMidia)p.escolherMidia(cfg.tipo);else aviso(tr('Seletor de arquivos indisponível.'),'erro')",
    ),
    (
        "miniatura: ponte da aba",
        "else if(window.FluxosBridge&&window.FluxosBridge.miniatura)window.FluxosBridge.miniatura(item.token);",
        "else {const p=ponteAvulsa();if(p&&p.miniatura)p.miniatura(item.token)}",
    ),
    (
        "gaveta do rodape escondida na aba",
        "camposErro=new WeakMap();organizarEditor();",
        "camposErro=new WeakMap();if(window.abaAvulsa){const rod=$('editor-footer');if(rod)rod.hidden=true;}else organizarEditor();",
    ),
    (
        "render da aba: um bloco, sem perfil nem gatilho",
        "const f=atual;const base=el('div',undefined,'card');root.append(base);",
        "const f=atual;if(window.abaAvulsa){"
        "if(!f.inicio)f.inicio=f.etapas[0].id;desenharEtapa(f.etapas[0],0,root,0);"
        "if(typeof completarAvulso==='function')completarAvulso(root);return}"
        "const base=el('div',undefined,'card');root.append(base);",
    ),
    (
        "a aba nao tem atendimento com blocos",
        "function desenharEtapa(e,i,pai,nivel){if(nivel>100)return;const bloco=",
        "function desenharEtapa(e,i,pai,nivel){if(nivel>100)return;"
        "const atendendo=window.abaAvulsa?false:usandoAtendimento;const bloco=",
    ),
    (
        "cabecalho do bloco usa a variavel local",
        "if(usandoAtendimento&&!e.interno){const alternar=",
        "if(atendendo&&!e.interno){const alternar=",
    ),
    (
        "botoes de menu/regra somem na aba",
        " if(usandoAtendimento&&e.modoRamo!=='TAREFAS'){",
        " if(atendendo&&e.modoRamo!=='TAREFAS'){",
    ),
    (
        "destino da localizacao na aba",
        "else vincular(a,'destino',select(box,tr('Enviar localização para')",
        "else if(window.abaAvulsa){box.append(el('p',tr('A localização vai para os destinatários da lista \"Quem vai receber\", no topo da tela.'),'muted'));t.destino='CONVERSA_DO_EVENTO';t.destinatarios=[]}"
        "else vincular(a,'destino',select(box,tr('Enviar localização para')",
    ),
    (
        "destino das tarefas na aba",
        "}else vincular(a,'destino',select(box,tr(a.tipo==='IMAGEM'?'Enviar imagem para'",
        "}else if(window.abaAvulsa){box.append(el('p',tr('Os destinatários são os da lista \"Quem vai receber\", no topo da tela.'),'muted'));t.destino='CONVERSA_DO_EVENTO';t.destinatarios=[]}"
        "else vincular(a,'destino',select(box,tr(a.tipo==='IMAGEM'?'Enviar imagem para'",
    ),
    (
        "sem + BLOCO na aba",
        " if(usandoAtendimento)root.append(button(tr('+ BLOCO'),",
        " if(atendendo)root.append(button(tr('+ BLOCO'),",
    ),
    (
        "sem carregar perfis na aba",
        "render();if(window.FluxosBridge){window.FluxosBridge.carregar();if(window.FluxosBridge.contarAtendimentos)window.FluxosBridge.contarAtendimentos()}",
        "render();if(!window.abaAvulsa&&window.FluxosBridge){window.FluxosBridge.carregar();if(window.FluxosBridge.contarAtendimentos)window.FluxosBridge.contarAtendimentos()}",
    ),
]


def aplicar(html: str) -> str:
    for nome, de, para in PATCHES:
        n = html.count(de)
        if n != 1:
            sys.exit(f"[gerar_avulsas] patch '{nome}' casou {n}x no editor (esperado 1).\n"
                     f"  procure: {de[:90]}")
        html = html.replace(de, para, 1)
    return html


def gerar() -> str:
    editor = EDITOR.read_text(encoding="utf-8")
    css = (EXTRAS / "avulso.css").read_text(encoding="utf-8").rstrip("\n")
    seletor = (EXTRAS / "avulso-seletor.js").read_text(encoding="utf-8").rstrip("\n")
    extra = (EXTRAS / "avulso-extra.js").read_text(encoding="utf-8").rstrip("\n")

    # 1) título e cabeçalho
    html = editor.replace("<title>Editor de perfis</title>", "<title>Tarefas avulsas</title>", 1)

    # 2) CSS próprio da aba, antes do último </style>
    corte = html.rfind("</style>")
    if corte < 0:
        sys.exit("[gerar_avulsas] editor sem </style>")
    html = html[:corte] + "\n" + css + "\n" + html[corte:]

    # 3) seletor com as duas pontes
    i = html.find("function buscarCatalogo(")
    j = html.find("function mostrarBloqueados(", i)
    if i < 0 or j < 0:
        sys.exit("[gerar_avulsas] não achei o bloco do seletor no editor")
    html = html[:i] + seletor + "\n" + html[j:]

    # 4) patches da aba
    html = aplicar(html)

    # 5) camada da aba no fim do script
    fim = "</script></body></html>"
    corte = html.rfind(fim)
    if corte < 0:
        sys.exit("[gerar_avulsas] editor sem fecho </script></body></html>")
    return html[:corte] + extra + "\n" + html[corte:]


def main() -> None:
    novo = gerar()
    AVULSO.write_text(novo, encoding="utf-8")
    print(f"[gerar_avulsas] {AVULSO.relative_to(RAIZ)} — {AVULSO.stat().st_size} bytes")


if __name__ == "__main__":
    main()
