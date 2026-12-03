// Painel de envio: uma linha por destinatário, com a tarefa em curso e o resultado.
const assert=require('node:assert/strict'),fs=require('fs'),{JSDOM}=require('jsdom');
const html=fs.readFileSync('android-wca/app/src/main/assets/tarefas-avulsas.html','utf8');
const d=new JSDOM(html,{runScripts:'dangerously',beforeParse(w){w.scrollTo=()=>{};w.confirm=()=>true;
  w.AvulsoBridge={carregarContas(){},buscarCatalogo(){},enviar(){},escolherMidia(){},miniatura(){},
    permissaoLocalizacao:()=>true,localizacaoLigada:()=>true};}});
const w=d.window,doc=w.document;
w.carregarContas(JSON.stringify([{conta:'558197573129',dispositivo:'d1',nome:'P',estado:'CONECTADO',principal:true}]));

w.envioProgresso(0,2,'@AndredyeAdm',1,3);
assert(doc.querySelector('.progresso-overlay'),'painel não abriu');
assert.equal(doc.querySelectorAll('.progresso-item').length,1,'uma linha por destinatário');
assert.match(doc.querySelector('.progresso-estado').textContent,/1\/3/,'deve mostrar a tarefa em curso');

w.envioFase(0,'enviando',2);
assert.match(doc.querySelector('.progresso-estado').textContent,/Enviando/,'fase na linha');

w.envioProgresso(1,2,'TASKER & GRUPO 2',1,3);
assert.equal(doc.querySelectorAll('.progresso-item').length,2,'dois destinatários, duas linhas');
const pendentes=[...doc.querySelectorAll('.progresso-item.pending')].length;
assert.equal(pendentes,2,'linhas em andamento ficam marcadas');

// resultado: uma falha marca só a linha dela
w.envioResultado(true,'',1,2,JSON.stringify([{rotulo:'TASKER & GRUPO 2',erro:'Número inválido'}]));
const linhas=[...doc.querySelectorAll('.progresso-item')];
assert(linhas.some(l=>l.classList.contains('done')),'sucesso marca linha concluída');
const falha=linhas.find(l=>l.classList.contains('failed'));
assert(falha,'falha marca a linha');
assert.match(falha.textContent,/Número inválido/,'o motivo aparece na linha');
assert.equal(doc.querySelector('.progresso-pct').textContent,'100%');
console.log('Painel de envio: linhas por destinatário, fase e resultado OK');
