const assert=require('node:assert/strict'),fs=require('fs'),{JSDOM}=require('jsdom');
let saved,dom=new JSDOM(fs.readFileSync('android-wca/app/src/main/assets/tarefas-editor.html','utf8'),{runScripts:'dangerously',beforeParse(w){w.FluxosBridge={carregar(){},salvar(s){saved=JSON.parse(s)},escolherMidia(){}};w.confirm=()=>true}}),w=dom.window;
w.iniciar();let f=w.atual; // global lexical binding is not a window property
w.eval("atual.nome='Suporte';atual.conta='5511';atual.dispositivo='dev1';atual.gatilho='Oi';atual.etapas[0].acoes.push({tipo:'TEXTO',conteudo:'Olá',opcoes:[]});atual.etapas.push({id:'destino',acoes:[],opcoes:[]});atual.etapas[0].opcoes.push({resposta:'1',destino:'destino'});render();salvar()");
assert.equal(saved.fluxos[0].nome,'Suporte');assert.equal(saved.fluxos[0].ativo,false);assert.equal(saved.fluxos[0].etapas[0].opcoes[0].destino,'destino');w.salvo(true,'OK');assert.match(w.document.body.textContent,/Suporte/);
w.carregar(JSON.stringify({versao:1,fluxos:[{...saved.fluxos[0],nome:'<img src=x onerror=alert(1)>'}]}));assert.equal(w.document.querySelectorAll('img').length,0);
w.carregar(JSON.stringify({versao:1,fluxos:saved.fluxos}));w.eval('excluir(documento.fluxos[0])');assert.equal(saved.fluxos.length,0);w.salvo(true,'OK');assert.match(w.document.body.textContent,/Nenhum rascunho criado/);
w.close();console.log('Editor: rascunhos, etapas, ações e proteção de conteúdo OK');
