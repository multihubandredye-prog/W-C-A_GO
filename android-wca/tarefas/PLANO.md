# Tarefas e fluxos de atendimento — implementação em andamento

## Objetivo e escopo escolhido
Nova aba própria do APK. O gerador Tasker atual baixa `task-project/id_number.prj.xml` e gera um projeto para cada conta; não será necessário gerar nem alterar projetos Tasker. Usuário escolheu comparação configurável (igual, contém, começa com), conta e escopo individual/grupo por fluxo, e primeira entrega ampla com texto, imagens, áudio, vídeo e enquete. Menus de quantos níveis forem necessários; várias ações por etapa.

## Estado atual
Existe somente `MotorFluxo.java`: lógica pura de decisão para grafo de etapas, lista ordenada de ações, gatilhos de texto e tipo de mídia/enquete, escopo individual/grupo, opções de texto ou resposta de enquete e validação dos destinos. Os testes exercitam esses casos. **Não há editor, aba, persistência, integração receiver, seleção de mídia, despachante nem envios automáticos. Não é um recurso utilizável ou pronto para publicação.**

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
6. Para resposta a enquete, verificar no webhook real o formato das opções, identidade, pergunta e identificador da enquete. Associar voto somente à enquete da etapa aguardada, inclusive quando várias estiverem abertas; não interpretar várias opções como uma só arbitrariamente.
7. Testes de grafo e escopo, eventos duplicados e concorrentes, isolamento entre usuários/grupos/contas, retomada, interrupção, falhas parciais, limites de mídia e teste de ponta a ponta em aparelho. Publicar prévia assinada somente após compilação e testes; relatar o que ainda requer validação real.
