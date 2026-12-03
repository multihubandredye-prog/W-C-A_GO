const assert=require('node:assert/strict'),fs=require('fs'),{JSDOM}=require('jsdom');
const html=fs.readFileSync('android-wca/app/src/main/assets/tarefas-editor.html','utf8');
const d=new JSDOM(html,{runScripts:'dangerously',beforeParse(w){w.FluxosBridge={carregar(){}}}}),w=d.window;
// saída animada: fundo some e cartão reduz; remoção só no fim
w.iniciar();w.voltarEditor();w.eval('atual.atendimento=true;render()');
w.document.querySelector('[aria-label="REMOVER BLOCO"]').click();
const overlay=w.document.querySelector('.remove-overlay');let anim,animCartao;
overlay.animate=()=>anim={};
w.document.querySelector('.remove-overlay .exit-dialog').animate=()=>animCartao={};
w.document.querySelector('.remove-overlay button').click();
assert(overlay.isConnected);assert.equal(overlay.style.pointerEvents,'none');
assert.equal(typeof anim.onfinish,'function');assert(animCartao);
anim.onfinish();assert(!overlay.isConnected);assert.equal(w.eval('atual.etapas.length'),1);
// movimento reduzido e chave do app: remoção imediata, sem animação
w.eval('atual.atendimento=true;render()');
w.document.querySelector('[aria-label="REMOVER BLOCO"]').click();
w.wcaAnimacoes=false;w.document.querySelector('.remove-overlay button').click();
assert(!w.document.querySelector('.remove-overlay'));w.wcaAnimacoes=true;
// transição de telas: seletor de tarefas e seletor de contatos
w.eval('abrirSeletorTarefa(atual.etapas[0])');
assert(w.document.querySelector('.task-picker-overlay'));
assert(w.document.querySelector('.task-picker-overlay .task-picker-dialog'));
assert(w.document.querySelector('.task-picker-grid'));
assert.equal(w.document.querySelectorAll('.task-picker-tile').length,6);
assert.equal(w.document.querySelector('#app').dataset.modo,'editor');
w.voltarEditor();assert(!w.document.querySelector('.task-picker-overlay'));
w.eval("seletor={id:'t',device:'d',tipos:['contatos'],aba:'contatos',consulta:'',mostrados:100,totalFiltrado:0,selecionados:new Set(),carregando:{},erros:{},limite:10,retornoY:0};render()");
assert.equal(w.document.querySelector('#app').dataset.modo,'conversas');
assert(w.document.querySelector('.picker-card'));
// ajuda usa bolha dentro do detalhe (a regra details[open] é conferida no CSS abaixo)
w.eval('seletor=null;render()');
assert(w.document.querySelector('details.help>.help-bubble'));
// cobertura das regras no CSS/JS: entrada, cascata, pastilhas e saída do cartão
for(const regra of ['.task-picker-grid{animation:wca-cartao-entrada','.task-picker-tile{animation:wca-cartao-entrada',
'.task-picker-grid>.task-picker-tile:nth-child(2){animation-delay:.05s','.task-picker-overlay{position:fixed','.task-picker-overlay>.task-picker-dialog','.picker-card{animation:wca-cartao-entrada',
'details[open]>.help-bubble{animation:wca-cartao-entrada','.catalog-icon{display:grid;place-items:center',
'.catalog-dialog>input{margin-bottom:1.4rem}','.trigger-icon{display:grid;place-items:center',
"transform:'scale(.96)'",'no.firstElementChild'])assert(html.includes(regra),regra);
assert.equal(w.document.querySelectorAll('.catalog-overlay').length,0);
d.window.close();console.log('Abertura e fechamento animados em todas as janelas OK');
