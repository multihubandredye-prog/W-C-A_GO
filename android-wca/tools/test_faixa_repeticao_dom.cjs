const assert=require('node:assert/strict'),fs=require('fs'),{JSDOM}=require('jsdom');
const html=fs.readFileSync('android-wca/app/src/main/assets/tarefas-editor.html','utf8');
const d=new JSDOM(html,{runScripts:'dangerously',beforeParse(w){w.scrollTo=()=>{};w.confirm=()=>true;w.FluxosBridge={carregar(){},salvar(){}}}}),w=d.window;
const b=s=>[...w.document.querySelectorAll('button')].find(x=>x.textContent===s);
// cabeçalho espaçado por CSS e resumo com gancho próprio
for(const regra of ['.trigger-head strong{display:flex','.trigger-head .stage-toggle{gap:','.trigger-head .stage-toggle>span.muted{flex:'])assert(html.includes(regra),regra);
w.iniciar();b('CRIAR PERFIL').click();
b('+ ADICIONAR GATILHO').click();
[...w.document.querySelectorAll('.catalog-item')].find(x=>x.querySelector('strong').textContent==='Faixa de horário').click();
const resumo=()=>w.document.querySelector('.resumo-faixa').textContent;
assert.match(resumo(),/09:00–18:00/);
// resumo atualiza ao editar horas e dias, sem render geral
const tempos=[...w.document.querySelectorAll('.trigger-card input[type=time]')];
const antes=w.document.querySelector('.resumo-faixa');
tempos[0].value='10:30';tempos[0].dispatchEvent(new w.Event('input',{bubbles:true}));
assert.match(resumo(),/10:30–18:00/);assert.equal(w.document.querySelector('.resumo-faixa'),antes);
const dias=[...w.document.querySelectorAll('.week-grid .week-day input')];
dias[2].checked=true;dias[2].dispatchEvent(new w.Event('change',{bubbles:true}));
dias[4].checked=true;dias[4].dispatchEvent(new w.Event('change',{bubbles:true}));
assert.match(resumo(),/Qua Sex/);
// A cada estilo Tasker: marcado mostra valor + unidade
let chk=w.document.querySelector('.repeat-row input[type=checkbox]');
assert.equal(chk.checked,false);
assert.equal(w.document.querySelectorAll('.repeat-row input[type=number]').length,0);
chk.checked=true;chk.dispatchEvent(new w.Event('change',{bubbles:true}));
assert.equal(w.eval('atual.intervaloFaixaMin'),60);
assert.match(resumo(),/a cada 1 h/);
let num=w.document.querySelector('.repeat-row input[type=number]');
assert.equal(num.value,'1');
[...w.document.querySelectorAll('.unit-tabs .trigger-tab')].find(x=>x.textContent==='Minutos').click();
num=w.document.querySelector('.repeat-row input[type=number]');
assert.equal(num.value,'1');assert.equal(w.eval('atual.intervaloFaixaMin'),1);
num.value='90';num.dispatchEvent(new w.Event('input',{bubbles:true}));
assert.equal(w.eval('atual.intervaloFaixaMin'),90);
assert.match(resumo(),/a cada 90 min/);
// validação: repetição fora da faixa e bloco inicial sem destinatários fixos
w.eval("atual.conta='5511';atual.dispositivo='dev1';atual.gatilhos[0].texto='oi'");
num.value='0';num.dispatchEvent(new w.Event('input',{bubbles:true}));
assert.throws(()=>w.eval('validar(atual)'),/repetição/);
num.value='30';num.dispatchEvent(new w.Event('input',{bubbles:true}));
assert.throws(()=>w.eval('validar(atual)'),/destinatários/);
w.eval("atual.etapas[0].acoes.push({tipo:'TEXTO',conteudo:'Oi',opcoes:[],tarefaTexto:{destino:'USUARIOS',destinatarios:['5581999999999'],encaminhada:false,duracao:0,digitando:0}})");
w.eval('validar(atual)');
assert(w.eval('perfilTexto(atual)'));
// aviso antigo some ao adicionar gatilho
w.eval("$('status').textContent='Escolha ao menos um gatilho.'");
b('+ ADICIONAR GATILHO').click();
[...w.document.querySelectorAll('.catalog-item')].find(x=>x.querySelector('strong').textContent==='Imagem').click();
assert.equal(w.document.querySelector('#status').textContent,'');
// desmarcar remove a repetição e o resumo volta ao filtro
chk=w.document.querySelector('.repeat-row input[type=checkbox]');
chk.checked=false;chk.dispatchEvent(new w.Event('change',{bubbles:true}));
assert(!('intervaloFaixaMin' in w.eval('atual')));
assert(!resumo().includes('a cada'));
d.window.close();console.log('Faixa: resumo vivo, A cada horas/minutos, validação e aviso OK');
