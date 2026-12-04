// Fotos da agenda na aba ENVIOS (relato no aparelho): a tarefa nao pedia a permissao de
// contatos, a remocao travava em "Preencha todas as tarefas" e o progresso ficava parado
// em "Enviando..." sem dizer qual contato estava sendo processado.
const assert = require('node:assert/strict'), fs = require('fs'), {JSDOM} = require('jsdom');
const html = fs.readFileSync('android-wca/app/src/main/assets/tarefas-avulsas.html', 'utf8');

let enviado = null;
function abrir({permitida = false} = {}) {
  enviado = null;
  const d = new JSDOM(html, {runScripts: 'dangerously', beforeParse(w) {
    w.scrollTo = () => {}; w.confirm = () => true; w.wcaAnimacoes = false;
    w.AvulsoBridge = {carregarContas() {}, buscarCatalogo() {}, enviar(j) {enviado = j}, salvarEnvio() {}, listarEnvios() {},
      apagarEnvio() {}, limparEnvios() {}, escolherMidia() {}, miniatura() {},
      permissaoLocalizacao: () => true, localizacaoLigada: () => true,
      permissaoAgenda: () => permitida, pedirPermissaoAgenda() {w.__pediu = true}};
  }});
  const w = d.window;
  w.carregarContas(JSON.stringify([{conta: '558197573129', dispositivo: 'd1', nome: 'P', estado: 'CONECTADO', principal: true}]));
  w.eval("AV.dispositivo='d1';AV.conta='558197573129';");
  return w;
}
function adicionar(w, nome) {
  w.eval('abrirSeletorTarefa(atual.etapas[0])');
  const tile = [...w.document.querySelectorAll('.task-picker-tile')].find(t => t.textContent.includes(nome));
  assert(tile, 'o seletor precisa ter o tile ' + nome);
  tile.click();
}

// 1) sem permissao, a tarefa de agenda avisa e oferece o botao que pede
{
  const w = abrir();
  adicionar(w, 'Atualizar fotos da agenda');
  const aviso = w.document.querySelector('.agenda-permissao');
  assert(aviso, 'a tarefa precisa avisar que falta a permissao de contatos');
  const botao = [...aviso.querySelectorAll('button')].find(b => /PERMITIR ACESSO AOS CONTATOS/.test(b.textContent));
  assert(botao, 'o aviso precisa do botao que pede a permissao');
  botao.click();
  assert.equal(w.__pediu, true, 'o botao precisa chamar o pedido de permissao do app');
  w.close();
}

// 2) com permissao, nada de aviso poluindo a tarefa
{
  const w = abrir({permitida: true});
  adicionar(w, 'Remover fotos da agenda');
  // com permissao o aviso sai da tela (o pedido de permissao ja foi respondido)
  assert.equal(w.document.querySelector('.agenda-permissao'), null, 'com permissao a tarefa fica limpa');
  w.close();
}

// 3) "REMOVER FOTOS DA AGENDA" nao pode parar em "Preencha todas as tarefas"
{
  const w = abrir({permitida: true});
  adicionar(w, 'Remover fotos da agenda');
  const enviar = () => [...w.document.querySelectorAll('button')].find(b => /ENVIAR AGORA/.test(b.textContent));
  enviar().click();
  const erro = w.document.querySelector('.erro-campo');
  assert(!erro || !/Preencha todas as tarefas/.test(erro.textContent),
    'a remocao de fotos nao tem campo para preencher');
  assert(enviado && JSON.parse(enviado).acoes[0].tipo === 'REMOVER_AVATAR_AGENDA',
    'a remoção de fotos precisa chegar ao envio, sem pedir campo nenhum');
  w.close();
}

// 4) progresso da consulta: uma linha por contato, com nome e resultado
{
  const w = abrir({permitida: true});
  adicionar(w, 'Atualizar fotos da agenda');
  w.eval("consultaProgresso(1,'12/340 · Ana Souza','processando')");
  w.eval("consultaProgresso(1,'12/340 · Ana Souza','ok')");
  w.eval("consultaProgresso(1,'13/340 · Bruno Lima','sem_foto')");
  const linhas = [...w.document.querySelectorAll('.progresso-op')];
  assert.equal(linhas.length, 2, 'cada contato vira uma linha no progresso');
  assert(linhas[0].textContent.includes('Ana Souza'), 'a linha mostra o nome do contato');
  assert(/Salvo/.test(linhas[0].textContent), 'a linha mostra o resultado do contato');
  assert(linhas[1].textContent.includes('Bruno Lima') && /Sem foto/.test(linhas[1].textContent),
    'o contato sem foto tambem aparece');
  assert(w.document.querySelector('.progresso-pct').textContent === '100%', 'o progresso anda com os contatos');
  assert.equal(w.document.querySelectorAll('.progresso-item').length, 1,
    'todos os contatos ficam no MESMO bloco da tarefa (dataset e texto, nao numero)');
  w.close();
}

// 5) a janela de progresso ja nasce com a tarefa de consulta (antes ficava 0% parado)
{
  const w = abrir({permitida: true});
  adicionar(w, 'Obter avatar');
  w.eval("atual.etapas[0].acoes[0].conteudo='558197573129'");
  [...w.document.querySelectorAll('button')].find(b => /ENVIAR AGORA/.test(b.textContent)).click();
  const painel = w.document.querySelector('.progresso-overlay');
  assert(painel, 'a janela de progresso abre');
  assert(painel.querySelector('.progresso-item'), 'e ja mostra a tarefa, sem esperar o primeiro contato');
  w.close();
}

// 6) os três modos da agenda chegam ao envio: todos, só sem foto e remover
//    (antes o valor de tela "Só os que estão sem foto" virava "Modo da agenda inválido")
{
  for (const [tipo, modo] of [['ADICIONAR_AVATAR_AGENDA',''],['ADICIONAR_AVATAR_AGENDA','SO_SEM_FOTO'],['REMOVER_AVATAR_AGENDA','']]) {
    const w = abrir({permitida: true});
    enviado = null;
    w.eval(`AV.fase='';AV.progresso=null;AV.painel=null;AV.resultado=null;
      atual.etapas[0].acoes=[{tipo:'${tipo}',conteudo:'${modo}',opcoes:[]}];desenharAvulso()`);
    [...w.document.querySelectorAll('button')].find(b => /ENVIAR AGORA/.test(b.textContent)).click();
    assert(enviado, tipo + ' precisa ser enviado');
    const acao = JSON.parse(enviado).acoes[0];
    assert.equal(acao.tipo, tipo);
    assert.equal(acao.conteudo, modo, 'o modo precisa ir exatamente como o Android espera');
    assert.equal(w.document.querySelector('.toast'), null, 'sem erro de validação: ' + tipo);
    w.close();
  }
}

// 7) trocar o seletor para "Só os que estão sem foto" chega como SO_SEM_FOTO
{
  const w = abrir({permitida: true});
  enviado = null;
  adicionar(w, 'Atualizar fotos da agenda');
  w.eval("atual.etapas[0].acoes[0].conteudo='Só os que estão sem foto'");   // valor de tela
  [...w.document.querySelectorAll('button')].find(b => /ENVIAR AGORA/.test(b.textContent)).click();
  assert(enviado, 'a consulta de agenda precisa sair');
  assert.equal(JSON.parse(enviado).acoes[0].conteudo, 'SO_SEM_FOTO',
    'o rótulo do seletor não pode ir para o Android');
  w.close();
}

console.log('Aba avulsa: permissao da agenda, remocao e progresso por contato OK');
