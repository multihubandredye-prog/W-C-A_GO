const assert=require('node:assert/strict'),fs=require('fs'),{JSDOM}=require('jsdom');
const html=fs.readFileSync('android-wca/app/src/main/assets/tarefas-avulsas.html','utf8');
let enviado=null, pedidosCatalogo=[], tipoPedido=null;
const d=new JSDOM(html,{runScripts:'dangerously',beforeParse(w){w.scrollTo=()=>{};w.confirm=()=>true;
  w.AvulsoBridge={carregarContas(){},buscarCatalogo(d,t){pedidosCatalogo.push([d,t])},
    enviar(j){enviado=JSON.parse(j)},permissaoLocalizacao:()=>true,localizacaoLigada:()=>true,
    escolherMidia(t){tipoPedido=t}}}}),w=d.window,doc=w.document;
const b=s=>[...doc.querySelectorAll('button')].find(x=>x.textContent.trim()===s);
const contem=s=>[...doc.querySelectorAll('button')].find(x=>x.textContent.includes(s));
// 1) contas
w.carregarContas([{conta:'558197573129',dispositivo:'d1',nome:'Principal',estado:'CONECTADO',principal:true}]);
assert(pedidosCatalogo.length>=1,'nao pediu catalogo');
w.catalogoRecebido(1,JSON.stringify([{jid:'5581999999999@s.whatsapp.net',nome:'Fulano'}]));
w.catalogoRecebido(2,JSON.stringify([{jid:'120363000000000000@g.us',nome:'Grupo X'}]));
console.log('OK contas + catalogo:',pedidosCatalogo);
// 2) caixa de destinatarios: numeros + grupo na mesma lista
const caixa=doc.querySelector('#destinos-caixa'); assert(caixa,'sem caixa');
caixa.value='5581888888888\n+55 (81) 97777-6666\n120363000000000000@g.us';
b('ADICIONAR À LISTA').click();
console.log('lista:', w.eval('JSON.stringify(destinosFinais())'));
// 3) adiciona uma tarefa de texto pelo seletor do editor
b('+ ADICIONAR TAREFA DE ENVIO').click();
const tiles=[...doc.querySelectorAll('.task-picker-tile strong')].map(x=>x.textContent);
console.log('tiles na aba avulsa:',tiles.length,tiles.slice(0,3));
[...doc.querySelectorAll('.task-picker-tile')].find(x=>x.querySelector('strong').textContent==='Texto').click();
w.eval("atual.etapas[0].acoes[0].conteudo='Olá a todos';render()");
// 4) enviar
w.eval("atual.etapas[0].acoes[0].conteudo='Olá a todos';render()");
const btn=[...doc.querySelectorAll('button')].find(x=>/ENVIAR AGORA/.test(x.textContent));
assert(btn,'sem botao enviar'); btn.click();
console.log('payload:',JSON.stringify(enviado));
assert(enviado,'nao enviou');
assert.equal(enviado.destinos.length,3);
assert.equal(enviado.acao.tipo,'TEXTO');
assert.equal(enviado.acao.conteudo,'Olá a todos');
assert.equal(enviado.conta,'558197573129');
console.log('OK envio montado');
// 5) resultado
w.envioProgresso(0,3,'Fulano');
w.envioResultado(true,'',2,3,JSON.stringify([{rotulo:'Grupo X',erro:'sem permissão'}]));
assert(doc.body.textContent.includes('Envio concluído'));
assert(doc.body.textContent.includes('2/3'));
// A aba avulsa nao herda a moldura do editor: sem rodape "SALVAR PERFIL" e sem o seletor
// "Enviar ... para" (o destino e a lista de cima).
const texto=doc.querySelector('#app').textContent;
assert.equal(texto.includes('SALVAR PERFIL'),false,'rodape do editor vazou para a aba avulsa');
assert.equal(texto.includes('Conversa que acionou'),false,'seletor de destino do editor vazou');
assert.equal(texto.includes('Buscando contas'),false,'cabecalho de contas do editor vazou');
assert.equal(doc.querySelector('#editor-footer').hidden,true,'rodape do editor deveria ficar oculto');
console.log('DOM OK: destinatarios, tarefa, envio, resultado e moldura limpa');
