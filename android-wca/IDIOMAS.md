# Idiomas do WCA

Os catálogos locais em `app/src/main/assets/idiomas/{pt,en,it,fr,ru}.json` não usam rede. O português é a chave de origem e alternativa quando o idioma do dispositivo não for suportado. A preferência é privada e não altera a configuração da API.

**Cobertura ainda parcial:** os catálogos cobrem as configurações do aplicativo, informações do dispositivo, abas, menu e alguns diálogos/textos comuns. Diversos textos dinâmicos, conexões, caixa postal, permissões, Premium, recebimentos e erros ainda precisam de tradução explícita e revisão. Não anunciar o aplicativo como totalmente localizado enquanto essa cobertura não for concluída.

Para novas funcionalidades: adicionar cada texto de interface nos cinco catálogos, usar `IdiomaWca.t(context, chave)` para texto nativo, e testar nos cinco idiomas. Não traduzir nomes, números, mensagens, conteúdo recebido ou dados editáveis de usuários. Não usar tradução de rede em tempo de execução. `python3 -m unittest discover -s tools -p 'test_*.py'` valida que os catálogos tenham chaves iguais; essa verificação por si só não detecta todos os literais ainda não migrados.

O seletor de animações afeta somente a entrada e saída de janelas do WCA. A animação contínua das bordas é independente; as preferências de acessibilidade do dispositivo podem influenciá-la.
