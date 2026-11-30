# TODO — Portal da Melhor Idade

Lista de tarefas concluídas e pendências registradas para evolução contínua e entrega do projeto.

## Concluído

- [x] Corrigir falhas no motor local (`LlmSimulado`) para comandos compostos, negação/leitura ("não consigo ler"), falso positivo de `"direito"` ("enxergando direito") e acionamento do fluxo alternativo `FA01` em frases ambíguas (`ct05`).
- [x] Alinhar `ValidadorTools.SECOES` (4 seções do catálogo) e `SECOES_NAVEGACAO` (`home`, `busca`), corrigindo `CatalogoServiceTest` e alcançando 42/42 testes automatizados passando (`mvn test`).
- [x] Atualizar modelo padrão do Gemini para `gemini-3.5-flash-lite` no código e no `render.yaml`.
- [x] Remover envio da chave Gemini por query string (`?key=`), mantendo apenas o cabeçalho `x-goog-api-key`, e evitar vazamento de detalhes de exceção nos logs.
- [x] Ajustar timeouts do backend (`3 s` conexão + `4 s` leitura) e do frontend (`8 s` no `portal.js`) para respeitar o limite do requisito `RNF03` (8 s).
- [x] Alinhar endereço e telefone do CCMI no prompt do `GeminiLlmClient` com os dados cadastrados em `DataInitializer`.
- [x] Configurar `.gitignore` completo (`target/`, `.env`, `*.log`, `.idea/`, `*.iml`) garantindo que artefatos de build não sejam versionados.
- [x] Adicionar licenças do projeto: `LICENSE` (Apache License 2.0) e `LICENSE-DADOS` (CC0 1.0 Universal) e atualizar o `README.md`.

## Pendente (validação, produção e evolução futura)

- [ ] Atualizar `GEMINI_MODEL=gemini-3.5-flash-lite` no painel *Environment* do Render, conferir logs sem erro do Gemini e medir a taxa de acerto (20 frases) e tempo médio (5 pedidos).
- [ ] Executar o checklist manual completo de acessibilidade (teclado Tab/Enter, zoom 200%, alto contraste e tema escuro, voz/microfone em múltiplos navegadores, instalação PWA no celular e tempo de primeiro acesso) e coletar evidências (prints).
- [ ] Realizar a validação de extensão com 3 a 5 pessoas idosas nas três tarefas definidas (UPA Jardim Rosolém, aumentar letra e número do SAMU) e registrar depoimentos e sugestões de melhoria.
- [ ] Revisar periodicamente (a cada 3 meses) endereços, telefones, horários e URLs oficiais do catálogo diretamente nos canais da Prefeitura de Hortolândia e órgãos públicos.
- [ ] Avaliar restrição do texto livre gerado pelo Gemini na tela/voz (substituindo por confirmações fixas ou filtros adicionais quando necessário) e suporte a exibir múltiplas seções em comandos compostos na interface SPA.
- [ ] Evoluir o controle de limite de uso (`/api/agente`, hoje 20 req/min por IP em memória) para rate limiting distribuído/persistente e controles de cota no provedor em caso de escala em produção.
