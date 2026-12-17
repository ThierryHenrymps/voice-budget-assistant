# Orçamento por Voz com Spring AI

API de orçamento pessoal controlada por **comandos de voz**. Você envia um áudio como
*"gastei trinta e cinco e noventa no almoço hoje"*. A API transcreve o áudio, a IA entende
o pedido, chama uma **função real da aplicação** (Tool Calling), salva ou consulta as
transações no banco e devolve a resposta em texto ou em áudio.

Projeto feito para o desafio da DIO sobre Spring AI.

## O que o projeto faz

```
áudio (mp3, wav, m4a...)
   │
   ▼  OpenAI Whisper (TranscriptionModel)
texto: "gastei 35,90 no almoço hoje"
   │
   ▼  ChatClient + system prompt + tools
IA decide: registerTransaction(description="Almoço", amount=35.90, type=EXPENSE, category="alimentação")
   │
   ▼  BudgetTools → TransactionService (validações) → banco H2
   │
   ▼  IA monta a resposta final
"Registrei R$ 35,90 em alimentação."
   │
   ▼  (opcional) OpenAI TTS (TextToSpeechModel) → resposta em MP3
```

A IA **não acessa o banco diretamente**. Ela só escolhe qual ferramenta chamar e com quais
argumentos. Quem executa é o nosso código, passando pelas mesmas validações dos endpoints REST.

## Tecnologias

- Java 21
- Spring Boot 4.2 (Web MVC, Data JPA, Validation)
- Spring AI 2.1 com OpenAI:
  - `ChatClient` com Tool Calling (`@Tool` e `@ToolParam`)
  - `TranscriptionModel` (Whisper): áudio para texto
  - `TextToSpeechModel` (TTS): texto para áudio
- H2 Database (em arquivo, não precisa instalar nada)
- JUnit 5, Mockito, MockMvc e `@DataJpaTest`

## Como executar

### Pré-requisitos

- Java 21
- Uma chave da API da OpenAI ([platform.openai.com/api-keys](https://platform.openai.com/api-keys))
  com crédito. A transcrição, o chat e a voz são cobrados por uso, mas um teste custa centavos.

### Passos

```bash
# 1. Defina a chave (nunca coloque a chave no código ou no Git)
export OPENAI_API_KEY=sk-...

# 2. Rode a aplicação
./mvnw spring-boot:run
```

A API sobe em `http://localhost:8080`. Os dados ficam em `./data/` (ignorado pelo Git).

Os modelos podem ser trocados por variáveis de ambiente, sem mexer no código:

| Variável | Padrão |
|---|---|
| `OPENAI_CHAT_MODEL` | `gpt-4.1-mini` |
| `OPENAI_TRANSCRIPTION_MODEL` | `whisper-1` |
| `OPENAI_SPEECH_MODEL` | `tts-1` |

## Como testar o fluxo principal

A pasta [`exemplos/`](exemplos) tem dois áudios gerados por sintetizador de voz.

**1. Comando de voz → resposta em JSON**

```bash
curl -F "audio=@exemplos/gastei-almoco.mp3" http://localhost:8080/api/assistant/voice
```

Exemplo de resposta (o texto exato varia, porque vem da IA):

```json
{
  "transcription": "Gastei trinta e cinco reais e noventa centavos no almoço hoje.",
  "answer": "Registrei um gasto de R$ 35,90 com almoço em alimentação."
}
```

**2. Comando de voz → resposta falada (MP3)**

```bash
curl -F "audio=@exemplos/onde-mais-gastei.mp3" \
     http://localhost:8080/api/assistant/voice/speech -o resposta.mp3
```

**3. Mesmo fluxo por texto (sem gravar áudio)**

```bash
curl -X POST http://localhost:8080/api/assistant/text \
     -H "Content-Type: application/json" \
     -d '{"command": "recebi 3000 de salário dia 5"}'
```

**4. Conferir o que a IA gravou, pelos endpoints REST normais**

```bash
curl http://localhost:8080/api/transactions
curl http://localhost:8080/api/transactions/balance
curl http://localhost:8080/api/transactions/by-category
```

Para gravar seu próprio comando: no celular, use o gravador de voz e envie o arquivo `.m4a`.
No Linux, use `arecord -d 5 -f cd comando.wav`.

## Endpoints

| Método | Caminho | O que faz |
|---|---|---|
| `POST` | `/api/assistant/voice` | Recebe o áudio (`multipart`, campo `audio`) e devolve a transcrição e a resposta |
| `POST` | `/api/assistant/voice/speech` | Igual ao anterior, mas devolve a resposta em MP3 |
| `POST` | `/api/assistant/text` | Recebe `{"command": "..."}` e devolve a resposta |
| `GET` | `/api/assistant/interactions` | Auditoria: as últimas 50 conversas com a IA |
| `GET` | `/api/transactions?start=&end=` | Lista transações (padrão: mês atual) |
| `POST` | `/api/transactions` | Cria uma transação sem IA |
| `DELETE` | `/api/transactions/{id}` | Remove uma transação |
| `GET` | `/api/transactions/balance` | Entradas, gastos e saldo do período |
| `GET` | `/api/transactions/by-category` | Gastos somados por categoria |

As datas usam o formato `AAAA-MM-DD`. Os erros seguem o padrão `ProblemDetail` (RFC 9457).

## Ferramentas (Tool Calling)

| Tool | Quando a IA usa |
|---|---|
| `registerTransaction` | "gastei", "paguei", "recebi"... |
| `listTransactions` | "o que eu gastei ontem?" |
| `getBalance` | "qual meu saldo do mês?" |
| `getExpensesByCategory` | "onde eu mais gastei?" (**melhoria**) |

## Melhorias implementadas

### 1. Nova consulta: gastos por categoria

Nova tool `getExpensesByCategory` e novo endpoint `GET /api/transactions/by-category`.
A IA passa a responder perguntas como *"onde eu mais gastei este mês?"* ou *"quanto gastei com
transporte?"*. A soma é feita no banco com uma consulta JPQL `group by`.

As categorias são padronizadas (minúsculas e sem espaços extras), então "Transporte" e
"transporte " caem na mesma categoria.

### 2. Validações antes de salvar uma transação

Ficam no `TransactionService`, então valem **tanto para a API REST quanto para a IA**:

- o valor precisa ser maior que zero, ter no máximo R$ 1.000.000,00 e no máximo 2 casas decimais;
- a descrição e a categoria são obrigatórias e têm tamanho máximo;
- a data não pode estar no futuro nem ser de mais de um ano atrás (sem data, usa hoje);
- nas consultas, a data inicial não pode ser depois da final e o período máximo é de um ano.

Quando uma tool recusa os dados, o Spring AI devolve o erro para o modelo, e a IA explica o
problema para a pessoa em vez de quebrar a requisição.

### 3. Auditoria das interações com a IA

Cada comando fica salvo na tabela `assistant_interactions`, com canal (texto ou voz), comando,
resposta, sucesso ou erro e tempo de resposta. Dá para ver tudo em `GET /api/assistant/interactions`.
Erros da OpenAI são guardados só pelo tipo, porque a mensagem original pode conter parte da chave.

### Outros cuidados

- **System prompt** com a data de hoje e o dia da semana, para a IA entender "ontem" e "segunda passada".
- **Limite de 10 chamadas de tool por pedido** (`spring.ai.tools.limits.max-total-tool-calls`), para evitar loops caros.
- Validação do formato e do tamanho do áudio (até 25 MB, o limite da OpenAI) antes de chamar a API.
- Falhas da OpenAI viram `502 Bad Gateway` com uma mensagem clara, sem expor detalhes internos.

## Testes

```bash
./mvnw test
```

Os 17 testes **não chamam a OpenAI**, então rodam sem chave e sem custo:

- `TransactionServiceTest`: validações, saldo e soma por categoria, com banco H2 em memória e data fixa;
- `BudgetToolsTest`: confere as tools e o JSON Schema que o modelo recebe;
- `AssistantControllerTest`: endpoints de texto e voz com a IA substituída por mocks;
- `OrcamentoVozApplicationTests`: sobe a aplicação inteira.

## Estrutura

```
src/main/java/br/com/dio/orcamento/
├── assistant/     ChatClient, tools da IA e serviço de voz
├── audit/         Registro das interações com a IA
├── transaction/   Entidade, repositório, regras de negócio e DTOs
├── web/           Controllers REST e tratamento de erros
└── config/        Relógio (Clock) da aplicação
```

## Limitações

- Não tem login: é um orçamento único, para fins de estudo.
- O endpoint de auditoria é aberto. Em produção, ele precisaria de autenticação.
- O H2 serve para estudo. Em produção, o caminho seria PostgreSQL com migrations (Flyway).
