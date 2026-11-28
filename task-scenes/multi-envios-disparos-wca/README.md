# Multi Envios Disparos WCA — Cena V2

Arquivo de trabalho: `multi-envio-disparos-wca-1.66.html`, com HTML, CSS e JavaScript no mesmo arquivo. Esta versão publicada ainda precisa de validação no Tasker/Android antes de substituir a cena anterior.

A versão 1.63 reforça o fechamento do seletor ao tocar fora e trata a tecla Voltar quando entregue ao WebView; o botão físico depende também do evento configurado na cena Tasker.

A versão 1.62 mantém o seletor de Usuário, Grupo e LID junto ao botão nos modais, mesmo com rolagem, pilha de modais e animação.

A versão 1.60 organiza as ações das campanhas, adiciona ícones SVG incorporados e feedback de toque, corrige o espaçamento e o alinhamento dos destinatários nos editores, e mantém a atualização dos dispositivos em um botão de ícone com indicador de carregamento.

A versão 1.56 ajusta o cálculo do tempo do vídeo para permitir a minificação do pacote, preservando a formatação exibida.

A versão 1.57 padroniza os editores de campanha: enquetes usam campos individuais de opções (até 12), e mensagens usam o mesmo interruptor de encaminhamento do editor individual. Nas enquetes individuais e de campanha, o prazo opcional em minutos permanece visível para qualquer destinatário, com aviso ao definir um valor; campo vazio ou zero mantém a votação sem prazo. O prazo é calculado a partir de cada envio, apenas para JIDs `@g.us`, e encerra a votação, não apaga a mensagem. A API instalada precisa suportar `end_time`. Para envios agendados, é necessário instalar separadamente o Java 1.11; versões anteriores ignoram esse prazo. Os arquivos Java não são publicados junto com a cena. Validação em Android e WhatsApp real ainda necessária.

A seleção de imagens, vídeos e arquivos usa o gerenciador interno: grade ou lista, tamanhos, navegação de pastas, busca por tipo e toque prolongado para selecionar arquivos compatíveis em subpastas. A filtragem testa a existência de arquivos por extensão e mantém pastas inacessíveis visíveis, com falha no terminal. Pastas muito grandes podem ultrapassar o limite de seleção recursiva.

A aba Vídeos grava os vídeos para destinatários em `json-videos.json`, separados de `json-images.json`. Status continuam em `json-status.json`. Não é realizada migração automática; vídeos antigos em `json-images.json` não são exibidos na nova aba e geram aviso no terminal.

Envios de arquivo, imagem e vídeo usam `Tasker.httpRequest` com `fileToSend` e os endpoints multipart originais. É necessário validar no aparelho o formato da requisição, os arquivos e as respostas para cada tipo; um envio com resposta incerta não é repetido automaticamente.

A Cena V2 precisa da ponte JS e do acesso ao telefone. Os JSONs são lidos via bridge; arquivos ilegíveis ficam protegidos contra gravação e erros são mostrados no terminal. Faça uma cópia dos JSONs de `system/central-disparos-wca` antes do teste. O botão voltar requer o handler Tasker com `cache_modal` e `return_modal`. Arquivos com nomes contendo quebras de linha não são suportados pela listagem.

As prévias de vídeo preservam a proporção da imagem, sem exibir a reserva ao mesmo tempo; campos flexíveis usam limites de largura para evitar transbordamento.

As prévias dos editores reservam espaço no fluxo do modal para não sobrepor os campos seguintes.

## Áudios e seleção

A aba Áudios mantém itens em `json-audios.json`, separados dos arquivos anteriores. O envio imediato usa `/send/audio` via ponte HTTP nativa, com opção de mensagem de voz e encaminhamento. O suporte real de cada formato de áudio depende da API e do dispositivo.

O editor permite configurar dias e horários. O perfil adaptado é fornecido separadamente, fora do repositório; precisa ser instalado manualmente no lugar do código antigo e testado no Tasker para executar os agendamentos de áudio e vídeo.

Ao abrir imagens, vídeos ou áudios, o filtro correspondente fica ativo. A pasta Android permanece visível e não é verificada automaticamente pelo filtro. A seleção individual atualiza somente o cartão tocado, preservando as miniaturas já carregadas.

## Navegador em tela cheia

O navegador de arquivos ocupa a área disponível da cena, com cartões ajustáveis, miniatura maior e espaço separado para nome e tamanho. O retorno à pasta anterior é feito pelo botão com seta.

## Navegação e grade 1.11

A listagem e o resultado da filtragem de pastas são reutilizados durante a sessão do navegador, inclusive ao voltar. Para refletir arquivos alterados fora da cena, use o botão Atualizar pasta; o cache também é limpo ao reabrir o navegador. A grade exibe miniaturas quadradas, nomes abaixo e abreviação central para nomes longos.

## Seleção e duplicatas 1.12

A filtragem automática não varre a pasta Android nem suas subpastas; elas continuam navegáveis, sujeitas às permissões do aparelho. Ao adicionar, caminhos já existentes na mesma seção são ignorados e informados no terminal. Itens já duplicados anteriormente não são removidos. O mesmo caminho pode existir em seções diferentes. A seleção para ações em lote tem contorno e marcação mais visíveis.

## Destinatários em lote 1.13

Nas abas Imagens, Vídeos, Áudios, Mensagens, Enquetes e Arquivos, selecione os itens e toque em Destinatários. A opção padrão substitui mediante confirmação; Acrescentar preserva os destinatários existentes e evita duplicatas. Utilize Marcar todos para aplicar à aba inteira. A ação grava os destinatários e não envia mensagens; Status não participa.

## Seleção e progresso 1.14

A barra usa um único botão para marcar ou desmarcar todos. Arquivos e áudios exibem o nome do arquivo. O progresso mostra cada item, confirmações, falhas e ignorados; confirmação da API não significa entrega ao destinatário. O envio não é repetido automaticamente em caso de resultado incerto.

## Contatos antecipados e cabeçalhos 1.15

Contatos e grupos do primeiro dispositivo online selecionado são carregados em segundo plano ao iniciar, sem bloquear a interface. As listas ficam em memória durante a sessão, inclusive quando vazias; pesquisas reutilizam a requisição em andamento e os dados carregados. Para buscar alterações, use Atualizar contatos e grupos na busca; falhas são registradas no terminal. Quando o dispositivo utilizado muda, os dados de outra conta não são misturados. Os vídeos decorativos foram retirados da cena; o arquivo do aparelho não é apagado.

## Busca e edição em tela cheia 1.16

O editor de imagem/vídeo e a busca rápida ocupam a área disponível, com rolagem independente e controles fixos. O botão de atualizar contatos é representado por ícone; exibe carregamento, resultado ou falha, com detalhes no terminal.

## Integração do perfil 1.17

Para executar os agendamentos de áudio e vídeo, use a versão atualizada do código do perfil do Tasker em conjunto com a cena; o código do perfil não está incluído no repositório. O Java lê `json-videos.json` e `json-audios.json`, enviando multipart aos endpoints `/send/video` e `/send/audio` com os campos correspondentes e PTT; o arquivo de status permanece o mesmo. Foi compilado e exercitado com servidor HTTP simulado, mas não foi executado no Tasker nem testado com a API real. Não habilite o perfil antigo e o novo simultaneamente: risco de envios repetidos. Antes de ativar, faça backup dos dados e teste com um destinatário controlado. A lógica herdada de cache por item pode reenviar a destinatários já atendidos após falha parcial ou resposta incerta; em caso de falha, confira o histórico antes da próxima execução.

## Nome e compatibilidade

O pacote extrai esta cena para `/storage/emulated/0/Tasker/projects_task/projects/whats-connect-api/web-view/task-scenes/multi-envios-disparos-wca/multi-envio-disparos-wca.html`. Se a cena do Tasker ainda estiver configurada com o caminho antigo, atualize manualmente o conteúdo do elemento WebView; a extração não altera o XML ou o endereço configurado no Tasker. O download não remove automaticamente a pasta anterior.

O nome visível é Multi Envios Disparos WCA; o novo nome da tarefa no Tasker é `008-MULTI_ENVIOS_DISPAROS [wca]`. Os dados ficam em `system/central-disparos-wca/`. A cena não move automaticamente os dados da pasta anterior; confirme que o diretório, os arquivos e o cache foram transferidos antes de atualizar o perfil e a cena. A alteração do HTML não atualiza automaticamente o perfil do Tasker.

## Diretório de dados 1.19

Os arquivos JSON e o histórico são lidos em `system/central-disparos-wca/`. O código do perfil fornecido separadamente usa o mesmo diretório para os JSONs e `send-cache`. Não existe migração automática; uma pasta ou arquivo ausente pode ser criado vazio pela cena. Preserve o cache original para evitar repetição de agendamentos já processados.

## Destinatários em lote 1.20

Após a confirmação da gravação, os itens que receberam a alteração são desmarcados. Em caso de cancelamento ou falha, a seleção permanece. A operação não envia mensagens.

## Editores em tela cheia 1.21

Todos os editores de status, imagens, vídeos, mensagens, enquetes, arquivos e áudios ocupam a área disponível. Os formulários de inclusão de status, mensagens e enquetes usam o mesmo padrão, com corpo rolável e ações fixas.

## Agendamento em lote 1.23

Selecione itens da mesma aba e toque em Agendamento para aplicar dias e horários iguais. Se algum item já tiver agendamento, a substituição é confirmada; cancelamento ou falha mantém a seleção. Após gravação confirmada, os itens são desmarcados. A operação apenas configura os itens e não envia mensagens; a execução automática depende do perfil instalado.

## Leitura de arquivos 1.24

A cena tenta novamente leituras malsucedidas e usa alternativas de leitura antes de bloquear o arquivo. Uma verificação temporariamente indisponível não impede a tentativa de leitura. Se todas falharem, a gravação permanece bloqueada para proteger os dados e o terminal indica que os itens não foram carregados; reabra a cena para tentar novamente.

## Voltar no gerenciador 1.25

O botão Voltar do Android sobe uma pasta por vez enquanto o gerenciador estiver no topo; na raiz, fecha o gerenciador. Seleções e cache permanecem ao navegar; outros modais continuam recebendo Voltar primeiro.

## Ícone de voltar 1.26

O item para retornar à pasta anterior mostra a pasta azul e, no lugar do nome, uma seta de voltar.

## Estilo Central WCA 1.27

Bordas luminosas animadas nos painéis, brilho discreto e acabamento nos controles seguem a identidade visual da Central WCA. A opção de reduzir movimento do sistema desativa as animações decorativas. Não há alteração de dados, endpoints ou lógica de envio.

## Bordas da Central WCA 1.28

As bordas seguem a referência da Central: traço de 2 px, gradiente cônico azul e verde-limão e rotação em cinco segundos; modais não integrais também recebem a borda, sem alterar os formulários em tela cheia.

## Compatibilidade da animação 1.29

A borda usa movimento de traço SVG, que não depende de propriedade CSS animada registrada; controles permanecem clicáveis e a opção de reduzir movimento é respeitada.

## Revisão da borda 1.30

As implementações de borda concorrentes foram substituídas por um único traço móvel em SVG, sem gradiente referenciado por ID, com cores azul e verde e fundo estático. Os testes comparam a imagem da borda em vários momentos; o movimento reduzido do sistema continua respeitado.

## Borda da Central WCA 1.31

Removidos os traços SVG e aplicada a mesma estrutura da Central WCA: camada externa com gradiente cônico giratório e camada interna de fundo, usando a mesma sequência de cores e duração.

## Borda e movimento reduzido 1.32

A regra exclusiva do Multi Envios Disparos que desativava a rotação da borda com movimento reduzido foi removida, reproduzindo o comportamento da borda da Central WCA. As demais opções de movimento reduzido permanecem inalteradas.

## Preparação dos filtros 1.33

Ao abrir ou atualizar o gerenciador, uma varredura inicial reúne os tipos de arquivos das pastas e subpastas, com indicador de andamento indeterminado. Ao navegar, os filtros usam o índice preparado, sem refazer a busca por subpasta. A pasta Android continua fora da varredura automática. Se a preparação for incompleta, o terminal informa e o gerenciador volta à filtragem anterior, sem esconder pastas por um índice incompleto.

## Indicador de espera 1.34

Durante a preparação dos filtros, é exibido apenas “Carregando...”.

## Progresso de envio 1.36

O modal mostra uma barra e os itens com operações por destinatário e dispositivo, atualizadas após cada resposta. “Enviado” representa a confirmação da API, não a entrega. Falhas e itens ignorados ficam destacados; detalhes de erros continuam no terminal. O mesmo fluxo atende envios selecionados e envios de todas as abas.

## Texto do progresso 1.37

O progresso apresenta “Enviado” quando a API confirma a operação; essa resposta não garante entrega ao destinatário.

## Miniaturas de imagens e vídeos 1.38

Os cartões e os elementos de miniatura são mantidos ao trocar de aba; inclusões, edições e exclusões atualizam somente os cartões afetados. A filtragem oculta cartões sem reconstruir suas miniaturas. Ao reordenar, a preservação da mídia depende do suporte do navegador ao movimento de elementos sem reinicialização.

## Campanhas 1.39

A aba Campanhas organiza cópias independentes de itens existentes, destinatários, dispositivo e agendamento semanal no arquivo campaigns.json. Campanhas podem ser editadas e excluídas. O envio automático requer o código Java atualizado fornecido separadamente; o Java não é publicado. A programação permanece recorrente e o executor deve estar instalado e ativo no Tasker.

## Conteúdo direto nas campanhas 1.40

Cada campanha pode selecionar imagens, vídeos, áudios e arquivos pelo mesmo gerenciador ou criar mensagens e enquetes sem preencher as abas individuais. Os itens da campanha também podem ser editados sem alterar os originais; itens já cadastrados continuam disponíveis como opção. O Java de envio 1.4 é necessário e não é publicado.

## Acesso direto e abas 1.41

A navegação apresenta as oito abas em duas linhas de quatro. Ao criar ou editar campanha, seis botões visíveis abrem diretamente o gerenciador ou os formulários de mensagem e enquete; itens cadastrados continuam opcionais.

## Campanhas 1.42

Os itens da campanha mostram um ícone e um rótulo por tipo. Campanhas são gravadas em `campaigns.json`, na pasta de dados da Central. Use o executor Java 1.5 fornecido separadamente, que lê esse mesmo arquivo. Arquivos `json-campaigns.json` de versões anteriores não são migrados automaticamente: com a automação parada, faça uma cópia de segurança e renomeie apenas se ainda não houver `campaigns.json`; se ambos existirem, não sobrescreva.

## Leitura e diagnóstico 1.43

Um arquivo de campanhas contendo apenas `[]` é reconhecido como vazio, sem ser modificado até salvar uma campanha. Outros formatos inválidos continuam protegidos. A consulta de grupos dispõe de prazo maior e informa falhas da ponte e do navegador no terminal. O executor Java 1.6 separado também reconhece `[]` vazio.

## Campanhas sem agendamento 1.44

É possível salvar campanhas sem dias e horários; nesse caso o executor não envia automaticamente. Um agendamento parcial continua inválido. O retorno de limite 429 na consulta de grupos suspende tentativas de grupos por cinco minutos nesta sessão e preserva a lista anterior, quando disponível; esse intervalo não garante liberação do limite externo.

## Gerenciador e itens de campanha 1.45

A listagem da pasta é carregada sem esperar o índice recursivo, que é preparado em segundo plano. Pastas ainda não verificadas permanecem acessíveis; concluído o índice, os filtros são aplicados. Os itens da campanha ficam em abas por tipo, com área de lista rolável e miniaturas locais de imagens e vídeos quando suportadas.

## Operações de campanha 1.46

A lista permite enviar uma campanha salva imediatamente, usando o mesmo progresso por item, destinatário e dispositivo. A ação não altera nem cancela o agendamento; pode haver outro envio no horário. O editor oferece visualização de todos os itens e seleção por toque prolongado para remoção em lote; alterações são efetivadas ao salvar. O Java 1.6 existente já lê `campaigns.json` e executa itens agendados; não é necessário substituí-lo.

## Itens independentes e contadores 1.47

Os itens copiados das seções individuais mantêm conteúdo e opções, mas não seus destinatários, dispositivos ou agendamento: a campanha usa seus próprios dados. O item original e seu agendamento permanecem inalterados. Cópias antigas são ajustadas ao salvar a campanha. Cada aba mostra a quantidade de itens daquele tipo.

## Alternância por gesto 1.48

O gesto horizontal para trocar abas funciona também sobre botões, cartões e controles da tela principal. A rolagem vertical permanece ativa; gestos dentro de modais não mudam a aba principal.

## Editor de campanhas 1.49

O campo de identificação usa o nome “Nome da campanha”. Nas abas Mensagens e Enquetes, os itens são criados diretamente na campanha; a opção de usar itens cadastrados permanece nos demais tipos.

## Mídia nas campanhas 1.50

As abas de itens da campanha aceitam gesto horizontal. Miniaturas permanecem conectadas ao alternar abas; alterações atualizam somente o item afetado. O editor da campanha apresenta a imagem ou vídeo, e os editores de vídeo da campanha e individual incluem controle de posição além dos controles do player.

## Seleção de itens da campanha 1.51

O botão de seleção alterna entre Marcar todos e Desmarcar todos para a aba atual, ou todos os itens no modal Exibir todos. Eliminar selecionados usa fundo vermelho e continua pedindo confirmação.

## Lista de itens na campanha 1.52

Cada aba do editor limita a área visível aos quatro primeiros itens, com altura máxima adicional de 22 rem. Os demais itens permanecem acessíveis rolando dentro da lista; o limite é recalculado ao alterar a lista ou o tamanho da tela.

## Duração nos itens de campanha 1.53

O campo de duração usa os mesmos botões do editor individual, mantendo os valores e a persistência já existentes.

## Animações de modal 1.54

Os modais usam o mesmo efeito de foco de entrada e saída da Central WCA. Ao fechar, a pilha de modais e o botão Voltar são atualizados imediatamente; o efeito de saída é apenas visual e não bloqueia interações. A animação dos modais acompanha o comportamento da Central WCA também quando há preferência por movimento reduzido.

## Animação de modal 1.55

A regra e a condição que desativavam o efeito dos modais com movimento reduzido foram removidas para manter o mesmo comportamento da Central WCA. As demais regras de acessibilidade não foram alteradas.

## Filtragem do navegador 1.65

Na 1.65, o navegador verificava as pastas visíveis e mostrava a barra ao navegar; esse comportamento foi substituído pela preparação única da 1.66. Pastas inacessíveis continuam visíveis e a falha é registrada no terminal; se a verificação demorar mais de 18 segundos, as pastas não verificadas também permanecem visíveis e o terminal avisa; Android continua fora da varredura automática. Na seção Arquivos, imagens e vídeos não aparecem nem são incluídos em seleções de pastas; áudios e outros arquivos continuam disponíveis. A filtragem usa extensões, não inspeciona o conteúdo. Teste no Tasker/Android antes de substituir a versão anterior.

## Preparação única dos filtros 1.66

Ao abrir o navegador é preparado um índice de imagens, vídeos, áudios e PDFs uma única vez; a barra bloqueia a interação até terminar a preparação e a listagem inicial. Navegar ou mudar filtros reutiliza o índice sem repetir varreduras ou exibir a preparação novamente. A atualização manual reconstrói o índice. A pasta Android não é varrida automaticamente; suas pastas continuam visíveis. Se a varredura falhar, exceder 60.000 arquivos, 6 MB ou o prazo, as pastas permanecem visíveis, há aviso no navegador e no terminal, e a filtragem dos arquivos da pasta continua funcionando. A listagem de uma pasta ainda pode levar tempo, especialmente na primeira visita.
