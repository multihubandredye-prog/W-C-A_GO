// Pedido do usuário (print de RECEBIMENTOS): a borda animada do cartão grande gira,
// mas cada mini cartão de recebimento ficava parado.
//
// Causa: a animação dos cartões estava dentro de @media(prefers-reduced-motion:no-preference).
// Com "remover animações" ligado no aparelho, a media query não casa e o cartão nunca
// anima. A moldura da janela é nativa (BordaDialogo), então continua girando — era
// exatamente o que aparecia na tela.
const assert = require('node:assert/strict'), fs = require('fs'), {JSDOM} = require('jsdom');
const html = fs.readFileSync('android-wca/app/src/main/assets/receiver-eventos.html', 'utf8');
const css = (html.match(/<style>([\s\S]*?)<\/style>/) || [, ''])[1].replace(/\/\*[\s\S]*?\*\//g, '');

// 1) nada de animação do cartão presa a prefers-reduced-motion
assert.equal(/@media\s*\(\s*prefers-reduced-motion/.test(css), false,
  'a borda dos cartões não pode depender da preferência de movimento do aparelho');

// 2) o cartão anima e o keyframes existe fora de media query
const regraCartao = (css.match(/\.card\{[^}]*\}/g) || []).find(r => /animation:\s*perfil-borda/.test(r));
assert(regraCartao, 'faltou a animação da borda no .card');
assert.match(css, /@keyframes perfil-borda\{from\{background-position/,
  'o keyframes precisa declarar início e fim para a faixa viajar');
assert.match(regraCartao, /background-size:100% 100%,\s*\d+%/, 'a segunda camada do fundo precisa ser maior que o cartão');

// 3) a faixa é repetida: o movimento fica visível em qualquer cartão, grande ou pequeno
assert.match(regraCartao, /repeating-linear-gradient/,
  'sem faixas repetidas o degradê de 250% passa quase imperceptível num cartão pequeno');

// 4) o cartão mostra a borda (largura > 0) e o fundo interno cobre o miolo
assert.match(css, /\.card\{[^}]*border:[^;}]*solid/, 'o cartão precisa continuar com borda sólida');
assert.match(regraCartao, /padding-box/, 'o fundo interno precisa ficar só no miolo para a borda aparecer');

// 5) o ajuste de animações do app manda: nada de animar com "sem animação" ligado
assert.match(css, /body\.sem-animacao \.card\{animation:none!important\}/,
  'o cartão precisa respeitar o ajuste de animações do app');

// 6) a página recebe o ajuste e aplica no body
assert.match(html, /window\.wcaAnimacoes/, 'a página precisa ler o ajuste de animações do app');
function abrir(extra) {
  return new JSDOM(html, {runScripts: 'dangerously', beforeParse(w) { w.scrollTo = () => {}; Object.assign(w, extra || {}); }});
}
const comAnimacao = abrir({wcaAnimacoes: true}), doc = comAnimacao.window.document;
comAnimacao.window.mostrar(JSON.stringify([{recebido_no_apk: Date.now(), variaveis: {event: 'message', message_text: 'oi'}, dados: {}}]));
assert.equal(doc.querySelectorAll('.card').length, 1, 'o cartão do recebimento precisa ser montado');
assert.equal(doc.body.classList.contains('sem-animacao'), false, 'com animações ligadas o cartão anima');

const semAnimacao = abrir({wcaAnimacoes: false});
semAnimacao.window.mostrar('[]');
assert.equal(semAnimacao.window.document.body.classList.contains('sem-animacao'), true,
  'com animações desligadas no app o cartão não pode animar');

// 7) a tela nativa entrega o ajuste antes da página rodar
const tela = fs.readFileSync('android-wca/app/src/main/java/com/wca/independente/receiver/TelaReceiver.kt', 'utf8');
assert.match(tela, /window\.wcaAnimacoes=\$\{com\.wca\.independente\.IdiomaWca\.animacoes\(activity\)\}/,
  'TelaReceiver precisa injetar o ajuste de animações');

console.log('Borda dos recebimentos: faixa animada em cada cartão, sem depender do sistema OK');
