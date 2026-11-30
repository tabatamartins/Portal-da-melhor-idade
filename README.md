# Portal da Melhor Idade — Hortolândia/SP

Aplicação web acessível (PWA) desenvolvida no **Instituto Federal de São Paulo (IFSP) – Campus Hortolândia**, na disciplina de *Prática em Sociedade e Informática III*, para facilitar o acesso de pessoas idosas a serviços públicos municipais, estaduais e federais em Hortolândia/SP (Saúde, Direitos e Benefícios, Transporte e Lazer e Canais de Emergência), com suporte a assistente virtual por texto e voz.

- **Aplicação publicada:** https://portal-melhor-idade.onrender.com
- **Repositório:** https://github.com/tabatamartins/Portal-da-melhor-idade

---

## Tecnologias utilizadas

- **Linguagem e Backend:** Java 17, Spring Boot 3.3.4 (Web, Thymeleaf, Spring Data JPA)
- **Banco de Dados e Migrações:** H2 em memória (perfil `dev`), PostgreSQL (perfil `prod`) e Flyway
- **Frontend e Acessibilidade:** HTML5, CSS3, JavaScript (SPA leve), PWA (`manifest.json` + Service Worker), diretrizes WCAG 2.1 (A/AA) e e-MAG, fonte Atkinson Hyperlegible, alto contraste, leitura em voz alta (`SpeechSynthesis`) e reconhecimento de voz (`SpeechRecognition`)
- **Inteligência Artificial:** Google Gemini (`gemini-3.5-flash-lite`) com *Structured Outputs*, validação estrita de ferramentas (`ValidadorTools`) e contingência offline (`LlmSimulado`)
- **Infraestrutura e Testes:** Apache Maven, JUnit 5, MockMvc, Docker, Render e GitHub Actions (keep-alive)

---

## Como executar localmente

1. Instale **Java 17+** e **Apache Maven**.
2. Clone o repositório e acesse a pasta do projeto:

   ```bash
   git clone https://github.com/tabatamartins/Portal-da-melhor-idade.git
   cd Portal-da-melhor-idade
   ```

3. Execute a aplicação:

   ```bash
   mvn spring-boot:run
   ```

4. Abra **http://localhost:8080** no navegador.
   - O perfil padrão `dev` utiliza H2 em memória (escutando apenas em `127.0.0.1`), aplica as migrações Flyway automaticamente e popula o catálogo inicial (4 seções, 12 serviços e 5 canais de emergência).

---

## Como testar

Na raiz do projeto, execute:

```bash
mvn test
```

A suíte executa **43 testes automatizados** cobrindo o orquestrador do agente (`AgenteServiceTest`), motor local (`LlmSimuladoTest`), catálogo e banco H2/Flyway (`CatalogoServiceTest`), resiliência do cliente Gemini (`GeminiLlmClientTest`) e endpoints web e `/health` (`PaginaControllerTest`).

---

## Variáveis de ambiente

Configure as variáveis abaixo no ambiente de hospedagem (ex.: Render — definidas em [`render.yaml`](render.yaml)). **Nunca** versione senhas ou chaves de API no Git.

| Variável | Obrigatória (prod) | Descrição |
| --- | --- | --- |
| `DB_HOST` | Sim (via `render.yaml`) | Host do banco PostgreSQL no Render |
| `DB_PORT` | Sim (via `render.yaml`) | Porta do banco PostgreSQL (padrão `5432`) |
| `DB_NAME` | Sim (via `render.yaml`) | Nome do banco PostgreSQL (`pmi`) |
| `DB_USER` | Sim | Usuário do banco PostgreSQL |
| `DB_PASS` | Sim | Senha do banco PostgreSQL |
| `DB_URL` | Opcional | URL JDBC completa (`jdbc:postgresql://HOST:PORTA/BANCO`), caso não use `DB_HOST`/`DB_PORT`/`DB_NAME` |
| `GEMINI_API_KEY` | Opcional | Chave de API do Google AI Studio (`sync: false` no Render). Sem ela, o sistema usa `LlmSimulado` |
| `GEMINI_MODEL` | Opcional | Modelo do Gemini utilizado (padrão: `gemini-3.5-flash-lite`) |
| `PORT` | Opcional | Porta HTTP fornecida automaticamente pelo Render (padrão: `8080`) |

> **Privacidade e segurança:** a chave do Gemini é enviada exclusivamente pelo cabeçalho `x-goog-api-key` (nunca na URL). Quando o Gemini está habilitado, o texto enviado ao assistente é transmitido ao Google para interpretação; não informe dados pessoais ou sensíveis. O endpoint `/api/agente` aplica limite básico de 20 requisições por minuto por endereço IP.

---

## Estrutura principal

- `controller/PaginaController`: entrega a página inicial (`GET /`) e o catálogo em `window.PMI_CATALOGO`.
- `controller/AgenteController`: endpoint `POST /api/agente` com limite básico por IP.
- `service/GeminiLlmClient`: cliente HTTP para o Google Gemini com timeout limitado e fallback automático.
- `service/LlmSimulado`: motor local de contingência offline por regras e expressões regulares.
- `service/ValidadorTools`: whitelist de ferramentas (`ajustarFonte`, `alterarContraste`, `navegarParaSecao`, `executarLeituraVoz`) e validação de parâmetros.
- `service/AgenteService`: orquestração do assistente, limiar de confiança (`0,80`) e fluxo alternativo `FA01`.
- `service/CatalogoService` e `service/DataInitializer`: consulta via JPA e carga inicial dos serviços de Hortolândia/SP.

---

## Equipe

- **Tabata Vitória Martins de Jesus** — Desenvolvimento de Software, Arquitetura e Acessibilidade
- **Luis Fernando Esteves Quintela** — Pesquisa, Levantamento de Requisitos e Desenvolvimento
- **Sarah Alves Soares** — Pesquisa e Design de Experiência do Usuário (UX)
- **Prof. Carlos Eduardo Pagani** — Orientação e Coordenação Pedagógica (IFSP Campus Hortolândia)

---

## Licença

**Licença:** o código-fonte é licenciado sob a Apache License 2.0 (arquivo [`LICENSE`](LICENSE)). Os dados do catálogo de serviços (endereços, telefones e horários de serviços públicos) são dedicados ao domínio público sob CC0 1.0 (arquivo [`LICENSE-DADOS`](LICENSE-DADOS)).
