# Tarefas e fluxos de atendimento — implementação em andamento

## Objetivo e escopo escolhido
Nova aba própria do APK. O gerador Tasker atual baixa `task-project/id_number.prj.xml` e gera um projeto para cada conta; não será necessário gerar nem alterar projetos Tasker. Usuário escolheu comparação configurável (igual, contém, começa com), conta e escopo individual/grupo por fluxo, e primeira entrega ampla com texto, imagens, áudio, vídeo e enquete. Menus de quantos níveis forem necessários; várias ações por etapa.

## Estado atual

- Aba Tarefas ligada ao editor local, com seleção de conta conectada, etapas, opções e ações; seleção de arquivos Android copia mídias privadas. O armazenamento valida o grafo e grava atomicamente. A interface ainda está em português e algumas ações do editor precisam de refinamento.
- `MotorFluxo.java` decide navegação e isola configuração por conta e origem. `InterpretadorEvento.java` exige campos de origem explícitos e usa `OriginalMessageID` e `PollVotes` (não `PollOptions`). Testes sintéticos passaram, mas não substituem webhook real.
- `BancoTarefas.kt`, `LeitorFluxos.kt`, `DespachanteFluxos.kt` e `GerenciadorFluxos.kt` preparam deduplicação persistente, sessões privadas, controle de falhas e envios às rotas da API. A chamada do receiver autenticado está instalada, porém **`EXECUCAO_LIBERADA = false` bloqueia todos os envios automáticos**; a interface salva somente rascunhos inativos.
- APK debug compilou com sucesso no SDK Android 35. Os testes Python/Java e DOM passaram, mas não houve instalação nem teste em aparelho, nem testes funcionais do banco, mídias e envios reais. APK debug não deve substituir a instalação assinada existente.

**Ainda não pronto para publicação:** revisar execução transacional, erros e concorrência, fornecer opção segura de ativação/desativação e painel de atendimentos bloqueados/reset com confirmação, traduzir interface, testar persistência e mídias em Android e verificar envios reais em conta de teste. A execução permanece desabilitada até validação.

## Dados e fontes examinados
- Gerador: `task-scenes/gerar-tarefa-envio-wca/README.md`; tarefas efetivas no `task-project/id_number.prj.xml`.
- Receiver já autentica HMAC antes de registrar eventos; parser fornece `device_id`, `chat_id`, `sender_number`, `message_id`, `is_from_me`, `is_group`, `type_message` e `poll_response_options_json` quando disponíveis. Não confiar nos padrões `false` do parser para tomar decisões de envio: confirmar no payload real se campos de origem existem.
- Rotas disponíveis no código da API: `POST /send/message`, `/send/json/image`, `/send/json/audio`, `/send/json/video` e `/send/poll`. Verificar campos, limites e comportamento na versão do núcleo em uso antes de enviar. Para enquetes, `phone`, `question`, `options` e `max_answer`. Imagem/áudio/vídeo usam caminhos/URLs, além de outras variantes JSON/multipart, conforme contrato; não presumir que caminho externo Android seja acessível ao processo da API.

## Trabalho restante e requisitos de segurança
1. Editor com criação/edição/exclusão mediante confirmação; seletor explícito de conta e conversas, gatilhos, grafo arbitrário de opções e ações ordenadas, prévia, validação e botão ativar/desativar. Adicionar traduções aos cinco catálogos. Não expor recurso incompleto como funcional.
2. Persistir definições e estados em área privada, escritas atômicas e versão de esquema; importar e copiar mídia selecionada para área privada, limites e tipos validados, limpeza apenas quando não referenciada. Não utilizar diretórios Tasker.
3. Integrar ao webhook autenticado sem atrasar nem comprometer o histórico, e usar serviço em primeiro plano existente enquanto a API estiver ativa. Sem prometer execução após encerramento forçado pelo Android ou se a API estiver offline.
4. Isolar cada atendimento por conta + conversa + remetente (inclusive em grupos), evitar respostas a mensagens próprias e eventos incompletos, filtrar eventos relevantes, persistir IDs para deduplicação, ordenar por sessão e limitar fila/taxa. Expiração configurável e cancelamento explícito; decidir política para conflitos entre fluxos. Não tratar evento antigo como novo após reinício.
5. Executar ações pela API existente, verificar respostas e registrar falhas sem registrar conteúdo privado em logs. Não avançar cegamente após falha. Redes podem falhar depois de a API ter aceitado um envio: reenvio automático pode duplicar mensagem; tratar estado incerto e não prometer exatamente uma entrega sem confirmação/idempotência real.
6. Para resposta a enquete, o código atual da API indica `OriginalMessageID` e `PollVotes`, e o envio retorna `results.message_id`; verificar no webhook real e em todas as versões do núcleo em uso. Associar voto somente à enquete da etapa aguardada, inclusive quando várias estiverem abertas; não interpretar várias opções como uma só arbitrariamente.
7. Testes de grafo e escopo, eventos duplicados e concorrentes, isolamento entre usuários/grupos/contas, retomada, interrupção, falhas parciais, limites de mídia e teste de ponta a ponta em aparelho. Publicar prévia assinada somente após compilação e testes; relatar o que ainda requer validação real.

Testes: `python3 -m unittest discover -s android-wca/tools -p 'test_*.py'`. Teste do interpretador exige JDK e org.json em `/home/user/.cache/wca-java/json.jar` (fora do APK; sem ele o teste é pulado); teste do editor requer jsdom e `NODE_PATH`, com `node android-wca/tools/test_tarefas_editor_dom.cjs`.
