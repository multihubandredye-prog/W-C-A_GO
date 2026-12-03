const assert=require('node:assert/strict'),fs=require('fs'),{JSDOM}=require('jsdom');let saved;
const d=new JSDOM(fs.readFileSync('android-wca/app/src/main/assets/tarefas-editor.html','utf8'),{runScripts:'dangerously',beforeParse(w){w.FluxosBridge={carregar(){},salvar(x){saved=JSON.parse(x)}};w.confirm=()=>true}}),w=d.window;
const $=(q)=>w.document.querySelector(q),all=(q)=>[...w.document.querySelectorAll(q)];
const botao=t=>all('button').find(x=>x.textContent===t);
function tarefa(tipo){botao('+ ADICIONAR TAREFA DE ENVIO').click();const tile=all('.task-picker-tile').find(x=>x.querySelector('strong').textContent===tipo);assert(tile,'tile '+tipo);tile.click()}
function campo(rotulo){const rotulo_=[...w.document.querySelectorAll('.task-panel label, .task-panel .campo')];return null}
w.iniciar();w.eval("atual.conta='5511999999999';atual.dispositivo='d';atual.gatilhos[0].texto='oi';render()");

// 1) os dois tiles existem no seletor, ao lado das tarefas classicas
botao('+ ADICIONAR TAREFA DE ENVIO').click();
const tiles=all('.task-picker-tile').map(x=>x.querySelector('strong').textContent);
assert.deepEqual(tiles,['Texto','Texto com citação','Imagem','Vídeo','Áudio','Arquivo','Link','Enquete']);
assert($('.task-picker-tile .task-picker-icon svg'));
all('.task-picker-tile').find(x=>x.querySelector('strong').textContent==='Enquete').click();

// 2) enquete: pergunta + duas opcoes editaveis; opcoes viram respostas do bloco
const enq=w.eval('atual.etapas[0].acoes[0]');
assert.equal(enq.tipo,'ENQUETE');assert.deepEqual([...w.eval('atual.etapas[0].acoes[0].opcoes')],['','']);
assert.equal(all('.poll-option').length,2);
assert.equal(all('.poll-option input').length,2);
// Layout: rotulo na propria linha; campo e botao alinhados na linha de baixo
all('.poll-option').forEach((linha,ix)=>{
  const lab=linha.querySelector('label');assert(lab,'rotulo da opcao '+(ix+1));
  assert.equal(lab.textContent,'Opção '+(ix+1));
  assert(!linha.querySelector(':scope > input'),'campo nao pode ficar solto na linha do rotulo');
  const row=linha.querySelector('.poll-option-row');assert(row,'linha de controles');
  assert(row.querySelector('input'));assert(row.querySelector('.poll-remove'));
});
assert([...w.document.querySelectorAll('label')].some(x=>x.textContent==='Enviar enquete para'));
// Enquete nao tem expiracao de mensagem: tem o encerramento da votacao (so vale em grupo)
assert(![...w.document.querySelectorAll('label')].some(x=>x.textContent==='Expiração da mensagem'),'enquete nao deve ter expiracao de mensagem');
const blocoPrazo=w.document.querySelector('.poll-end');
assert(blocoPrazo,'bloco de encerramento da votacao');
// Segue o padrao dos demais campos: rotulo, seletor, depois o campo com o sufixo.
const filhosPrazo=[...blocoPrazo.children].map(x=>x.tagName);
assert.deepEqual(filhosPrazo.slice(0,3),['LABEL','SELECT','DIV']);
assert.equal(blocoPrazo.querySelector('label').textContent,'Encerrar a votação automaticamente');
assert(!blocoPrazo.querySelector('.toggle'),'nao usar o switch grande do app aqui');
const escolhaPrazo=blocoPrazo.querySelector('select');
const linhaMin=blocoPrazo.querySelector('.poll-end-minutos');
const minutos=linhaMin.querySelector('input');
assert(escolhaPrazo&&minutos,'seletor e campo de minutos');
assert.deepEqual([...escolhaPrazo.options].map(o=>o.textContent),['Não encerrar','Sim, encerrar depois de']);
assert(linhaMin.hidden,'campo de minutos só aparece com a opcao ativada');
assert.equal(linhaMin.querySelector('span').textContent,'minutos');
assert(w.document.body.textContent.includes('Em conversas individuais o prazo é ignorado'));
escolhaPrazo.value='sim';escolhaPrazo.dispatchEvent(new w.Event('change'));
assert.equal(w.eval('atual.etapas[0].acoes[0].encerramentoMinutos'),60);assert(!linhaMin.hidden);
minutos.value='45';minutos.dispatchEvent(new w.Event('input'));
assert.equal(w.eval('atual.etapas[0].acoes[0].encerramentoMinutos'),45);
minutos.value='999999';minutos.dispatchEvent(new w.Event('input'));
assert.equal(w.eval('atual.etapas[0].acoes[0].encerramentoMinutos'),525599,'teto de 1 ano');
minutos.value='30';minutos.dispatchEvent(new w.Event('input'));
w.eval("atual.etapas[0].acoes[0].conteudo='Qual o melhor horário?';atual.etapas[0].acoes[0].opcoes=['Manhã','Tarde'];sincronizarEnquete(atual,atual.etapas[0],atual.etapas[0].acoes[0]);render()");
assert.deepEqual([...w.eval('atual.etapas[0].opcoes.map(o=>o.resposta)')],['Manhã','Tarde']);
botao('+ ADICIONAR OPÇÃO').click();assert.equal(all('.poll-option').length,3);
w.eval("atual.etapas[0].acoes[0].opcoes[2]='Noite';sincronizarEnquete(atual,atual.etapas[0],atual.etapas[0].acoes[0]);render()");
assert.equal(w.eval('atual.etapas[0].opcoes.length'),3);
all('.poll-remove')[2].click(); // remover a terceira opcao tambem remove a resposta
assert.deepEqual([...w.eval('atual.etapas[0].opcoes.map(o=>o.resposta)')],['Manhã','Tarde']);

// 3) link: URL + titulo e descricao do preview, com validacao
tarefa('Link');
const link=w.eval('atual.etapas[0].acoes[1]');
assert.equal(link.tipo,'LINK');
w.eval("atual.etapas[0].acoes[1].conteudo='exemplo.com';atual.etapas[0].acoes[1].tarefaLink={titulo:'Site',descricao:'Descrição'}");
try{w.eval('validar(atual)');assert.fail('deveria recusar link sem protocolo')}catch(err){assert.match(String(err.message),/link válido/i)}
w.eval("atual.etapas[0].acoes[1].conteudo='https://exemplo.com/pagina'");
w.eval('validar(atual)');

// 4) salvar preserva as duas tarefas e as respostas
w.eval('salvar()');
assert.equal(saved.fluxos[0].etapas[0].acoes[0].encerramentoMinutos,30,'o prazo da votacao precisa ser salvo');
const acoes=saved.fluxos[0].etapas[0].acoes;
assert.equal(acoes[0].tipo,'ENQUETE');assert.deepEqual(acoes[0].opcoes,['Manhã','Tarde']);
assert.equal(acoes[1].tipo,'LINK');assert.equal(acoes[1].conteudo,'https://exemplo.com/pagina');
assert(!('encerramentoMinutos' in acoes[1])||acoes[1].encerramentoMinutos===0,'link nao tem prazo de enquete');
assert.equal(acoes[1].tarefaLink.titulo,'Site');
assert.equal(acoes[0].tarefaTexto.destino,'CONVERSA_DO_EVENTO');
assert.equal(acoes[1].tarefaTexto.destino,'CONVERSA_DO_EVENTO');

// 5) os dois gatilhos existem e podem ser configurados
w.iniciar();
assert(w.eval("NOMES_GATILHO.LINK==='Link recebido'"));
assert(w.eval("NOMES_GATILHO.RESPOSTA_ENQUETE==='Resposta de enquete'"));
assert(w.eval("itensCatalogo('adicionar').includes('LINK')"));
assert(w.eval("itensCatalogo('adicionar').includes('RESPOSTA_ENQUETE')"));
// link: filtro por trecho, e QUALQUER limpa o texto
w.eval("atual.gatilhos=[{tipo:'LINK',comparacao:'CONTEM',texto:'youtube'}];atual.gatilhos[0].expandido=true;gatilhosExpandidos.add(atual.gatilhos[0]);render()");
assert(w.document.body.textContent.includes('Link recebido'));
assert(w.document.body.textContent.includes('Trecho do link'));
assert.equal(w.eval("resumoGatilho(atual,atual.gatilhos[0])"),'~ youtube');
// resposta de enquete dispensa texto
w.eval("atual.gatilhos=[{tipo:'RESPOSTA_ENQUETE',comparacao:'IGUAL',texto:''}];render()");
assert(w.document.body.textContent.includes('Resposta de enquete'));
w.eval("atual.tipoGatilho='RESPOSTA_ENQUETE';atual.comparacao='IGUAL';atual.gatilho=''");
assert.equal(w.eval('perfilTexto(atual)'),true,'perfil com gatilho de resposta de enquete deve ser valido');
w.eval("atual.tipoGatilho='LINK'");
assert.equal(w.eval('perfilTexto(atual)'),true,'perfil com gatilho de link deve ser valido');

d.window.close();
console.log('Link e Enquete: tarefas, preview, respostas e gatilhos OK');
