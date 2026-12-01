// Exercita lógica do formulário sem rede e sem registrar pedidos reais.
const fs = require('fs'), vm = require('vm'), assert = require('assert');
const html=fs.readFileSync(__dirname+'/../app/src/main/assets/renovacao-premium.html','utf8');
const script=html.match(/<script>([\s\S]*?)<\/script>/)[1].replace('__INITIAL__',Buffer.from(JSON.stringify({name:'Nome local',renew:true})).toString('base64'));
const els={};
function el(id){ return els[id] ||= {value:'', textContent:'', className:'', style:{}, disabled:false, dataset:{}, classList:{add(){},remove(){},toggle(){}}, addEventListener(event,fn){this['on'+event]=fn}} }
const plans=[0,1,2,3].map(i=>{let b=el('plan'+i);b.dataset.index=String(i);return b});
const doc={getElementById:el,querySelectorAll:()=>plans,body:el('body')};
let consultaCount=0, sent=0;
const context={document:doc,TextDecoder,Uint8Array,atob:s=>Buffer.from(s,'base64').toString('binary'), PremiumForm:{consultar(){consultaCount++},enviar(){sent++},fechar(){}}};vm.createContext(context);vm.runInContext(script,context);
vm.runInContext('consulta({name:"Nome servidor", message:"", uncertain:false, error:false, pending:false})',context);
assert.equal(el('name').value,'Nome servidor');assert.equal(el('status').style.display,'none');
vm.runInContext('consulta({message:"Resposta inconclusiva", uncertain:true, error:false, pending:false})',context);assert(el('status').className.includes('warning'));assert.equal(el('status').style.display,'block');
plans[0].onclick();assert.equal(el('continue').disabled,false);
el('name').value='Nome digitado';el('name').oninput();vm.runInContext('consulta({name:"Outro", message:"Resposta", error:false, pending:false})',context);assert.equal(el('name').value,'Nome digitado');
vm.runInContext('consulta({message:"Pendente", pending:true, error:false})',context);assert.equal(el('continue').disabled,true);
vm.runInContext('consulta({message:"Falhou", error:true})',context);assert.equal(el('continue').disabled,true);el('retry').onclick();assert.equal(consultaCount,1);assert.equal(sent,0);
console.log('Renovação: nome, edição, resposta incerta e bloqueio de pendência OK');
