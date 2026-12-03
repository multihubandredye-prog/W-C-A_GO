// Regressão do print dev126: a ponte Kotlin manda a lista de contas como STRING JSON
// (carregarContas('[...]')), mas o JS avulso exigia um array e descartava tudo.
const assert=require('node:assert/strict'),fs=require('fs'),{JSDOM}=require('jsdom');
const html=fs.readFileSync('android-wca/app/src/main/assets/tarefas-avulsas.html','utf8');
const pedidosCatalogo=[];
const CONTAS=JSON.stringify([
  {conta:'558197573129',dispositivo:'d1',nome:'Principal',estado:'CONECTADO',principal:true},
  {conta:'5581911112222',dispositivo:'d2',nome:'Secundária',estado:'CONECTADO'}
]);
const d=new JSDOM(html,{runScripts:'dangerously',beforeParse(w){w.scrollTo=()=>{};w.confirm=()=>true;
  w.AvulsoBridge={carregarContas(){},buscarCatalogo(dev,tipo){pedidosCatalogo.push([dev,tipo])},
    enviar(){},escolherMidia(){},permissaoLocalizacao:()=>true,localizacaoLigada:()=>true};}});
const w=d.window,doc=w.document;
// exatamente o que o Android faz: uma string, não um array
w.carregarContas(CONTAS);
const sel=doc.querySelector('#app select');
assert(sel,'select de conta não apareceu');
assert.equal(sel.disabled,false,'seletor de conta ficou desabilitado');
const opcoes=[...sel.querySelectorAll('option')].map(o=>o.textContent);
assert.equal(opcoes.length,2,'deveriam aparecer as 2 contas: '+JSON.stringify(opcoes));
assert(opcoes[0].includes('558197573129'),'conta principal ausente');
assert.equal(doc.querySelector('#app').textContent.includes('Nenhuma conta conectada'),false,
  'tela ainda diz que não há conta conectada');
// o catálogo só é pedido quando o seletor abre (não mais ao carregar as contas)
assert.deepEqual(pedidosCatalogo,[]);
[...doc.querySelectorAll('button')].find(b=>b.textContent.includes('ESCOLHER CONTATOS')).click();
assert.deepEqual(pedidosCatalogo,[['d1','contatos'],['d1','grupos']]);
[...doc.querySelectorAll('button')].find(b=>b.textContent.includes('CANCELAR')).click();
// lista vazia também é uma resposta válida (não pode quebrar)
w.carregarContas(JSON.stringify([]));
assert(doc.querySelector('#app').textContent.includes('Nenhuma conta conectada'));
// e o formato antigo (array) segue aceito, para o teste t2 e a ponte antiga
w.carregarContas([{conta:'5581900000000',dispositivo:'d9',nome:'Terceira',estado:'CONECTADO'}]);
assert.equal(doc.querySelectorAll('#app select option').length,1);
console.log('Contas avulsas: string JSON, array, vazio e catálogo OK');
