const assert=require('node:assert/strict'),fs=require('fs'),{JSDOM}=require('jsdom');let saved;
const d=new JSDOM(fs.readFileSync('android-wca/app/src/main/assets/tarefas-editor.html','utf8'),{runScripts:'dangerously',beforeParse(w){w.scrollTo=()=>{};w.confirm=()=>true;w.FluxosBridge={carregar(){},salvar(s){saved=JSON.parse(s)}}}}),w=d.window;
const b=s=>[...w.document.querySelectorAll('button')].find(x=>x.textContent===s);
w.iniciar();assert(w.document.querySelector('.catalog-icon svg'));assert.equal(b('CRIAR PERFIL').disabled,true);[...w.document.querySelectorAll('.catalog-item')].find(x=>x.querySelector('strong').textContent==='Texto específico').click();assert.equal(b('CRIAR PERFIL').disabled,false);b('CRIAR PERFIL').click();assert(w.document.querySelector('.trigger-icon svg'));assert(b('+ ADICIONAR GATILHO').classList.contains('btn-gatilho'));assert(b('+ ADICIONAR TAREFA DE ENVIO').classList.contains('btn-tarefa'));
// adiciona imagem e escolhe formatos
b('+ ADICIONAR GATILHO').click();
assert(![...w.document.querySelectorAll('.catalog-item strong')].some(x=>x.textContent==='Horário marcado'));
[...w.document.querySelectorAll('.catalog-item')].find(x=>x.querySelector('strong').textContent==='Imagem').click();
assert.deepEqual([...w.eval('atual.gatilhos.map(g=>g.tipo)')],['TEXTO','IMAGEM']);
assert.equal(w.document.querySelectorAll('.trigger-tab').length,2);
const linhaAdd=w.document.querySelector('.trigger-add-row');assert(linhaAdd);
assert.equal(linhaAdd.firstElementChild.textContent,'+ ADICIONAR GATILHO');
assert.equal(linhaAdd.lastElementChild.className,'help');
let chips=[...w.document.querySelectorAll('.trigger-card')][1].querySelectorAll('.format-chip');
assert.equal(chips.length,4);chips[1].click();chips=([...w.document.querySelectorAll('.trigger-card')][1].querySelectorAll('.format-chip'));
assert.equal(chips[1].getAttribute('aria-pressed'),'true');assert.deepEqual([...w.eval('atual.gatilhos[1].formatos')],['.png']);
// E com tipos distintos bloqueia com erro junto ao campo
[...w.document.querySelectorAll('.trigger-tab')].find(x=>x.textContent.includes('(E)')).click();
w.eval("atual.nome='T';atual.conta='1';atual.dispositivo='d';atual.gatilhos[0].texto='oi';atual.etapas[0].acoes.push({tipo:'TEXTO',conteudo:'x',opcoes:[]})");w.salvar();
assert(!saved);assert.match(w.document.querySelector('.erro-campo').textContent,/dois tipos/);
w.eval("atual.operadorGatilhos='OU'");w.salvar();
assert.deepEqual(saved.fluxos[0].gatilhos.map(g=>g.tipo),['TEXTO','IMAGEM']);assert.equal(saved.fluxos[0].operadorGatilhos,'OU');assert.equal(saved.fluxos[0].tipoGatilho,'QUALQUER');w.salvo(true,'OK');
// faixa de horário pelo catálogo
w.eval('solicitarEditor(documento.fluxos[0])');b('+ ADICIONAR GATILHO').click();
[...w.document.querySelectorAll('.catalog-item')].find(x=>x.querySelector('strong').textContent==='Faixa de horário').click();
assert(w.eval('atual.horarioAtivo'));assert(w.document.body.textContent.includes('09:00'));
// documento com extensão inválida e válida
b('+ ADICIONAR GATILHO').click();
[...w.document.querySelectorAll('.catalog-item')].find(x=>x.querySelector('strong').textContent==='Documento ou arquivo').click();
let doc=[...w.document.querySelectorAll('.trigger-card')].find(x=>x.textContent.includes('Documento ou arquivo'));
let ext=doc.querySelector('input');ext.value='pdf';ext.dispatchEvent(new w.Event('input'));
doc.querySelectorAll('button');[...doc.querySelectorAll('button')].find(x=>x.textContent==='ADICIONAR').click();
assert.match(w.document.querySelector('#status').textContent,/extensão válida/);
// remove gatilho com confirmação identificada
doc.querySelector('[aria-label="Remover gatilho"]').click();
assert(w.document.querySelector('.remove-overlay').textContent.includes('Documento ou arquivo'));
w.document.querySelector('.remove-overlay button.danger').click();
assert(!w.eval('atual.gatilhos.some(g=>g.tipo==="DOCUMENTO")'));
// faixa sozinha na criação; horário marcado legado migra para gatilhos de mensagem
w.iniciar();
assert(![...w.document.querySelectorAll('.catalog-item strong')].some(x=>x.textContent==='Horário marcado'));
[...w.document.querySelectorAll('.catalog-item')].find(x=>x.querySelector('strong').textContent==='Faixa de horário').click();
b('CRIAR PERFIL').click();
assert.equal(w.eval('atual.tipoGatilho'),'QUALQUER');assert.deepEqual([...w.eval('atual.gatilhos')],[]);assert.equal(w.eval('atual.horarioAtivo'),true);
assert.equal(w.eval('atual.intervaloFaixaMin'),60);assert(w.document.querySelector('.resumo-faixa').textContent.includes('a cada'));
assert(![...w.document.querySelectorAll('.notice')].some(x=>x.textContent.includes('gatilho')));
// sem A cada e sem gatilho, o aviso orienta a ativar a repetição
let chkRep=w.document.querySelector('.repeat-row input[type=checkbox]');chkRep.checked=false;chkRep.dispatchEvent(new w.Event('change',{bubbles:true}));
assert([...w.document.querySelectorAll('.notice')].some(x=>x.textContent.includes('ative o A cada')));
w.eval("atual.nome='F';atual.conta='1';atual.dispositivo='d'");w.salvar();assert.match(w.document.querySelector('.erro-campo').textContent,/ative o A cada/);
w.carregar(JSON.stringify({versao:1,fluxos:[{id:'h',nome:'Legado',conta:'c',dispositivo:'d',origem:'INDIVIDUAL',tipoGatilho:'HORARIO',comparacao:'IGUAL',gatilho:'',horaAgendada:'08:00',modoAgendamento:'SEMANAL',diasAgendamento:[],inicio:'e',ativo:false,etapas:[{id:'e',acoes:[{tipo:'TEXTO',conteudo:'x',opcoes:[]}],opcoes:[],mostrarMenu:false}]}]}));
w.eval('solicitarEditor(documento.fluxos[0])');assert.match(w.document.body.textContent,/Horário marcado/);
b('USAR GATILHOS DE MENSAGEM').click();assert.deepEqual([...w.eval('atual.gatilhos.map(g=>g.tipo)')],['QUALQUER']);
// legado desconhecido oferece substituição
w.carregar(JSON.stringify({versao:1,fluxos:[{id:'l',nome:'Antigo',conta:'c',dispositivo:'d',origem:'INDIVIDUAL',tipoGatilho:'RESPOSTA_ENQUETE',comparacao:'IGUAL',gatilho:'A',inicio:'e',ativo:false,etapas:[{id:'e',acoes:[{tipo:'TEXTO',conteudo:'x',opcoes:[]}],opcoes:[]}]}]}));
w.eval('solicitarEditor(documento.fluxos[0])');assert(!w.eval('perfilTexto(atual)'));
b('ESCOLHER GATILHOS').click();[...w.document.querySelectorAll('.catalog-item')].find(x=>x.querySelector('strong').textContent==='Qualquer mensagem').click();
b('SUBSTITUIR GATILHOS').click();assert(w.eval('perfilTexto(atual)'));
assert.deepEqual([...w.eval('atual.gatilhos.map(g=>g.tipo)')],['QUALQUER']);
d.window.close();console.log('Catálogo: formatos, E/OU, faixa unificada e legado OK');
