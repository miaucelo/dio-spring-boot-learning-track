# Assistente financeiro por voz com Spring AI

Entrega do Desafio de Projeto da DIO. A base é o projeto final do módulo 05 (Spring AI) da trilha
[dio-spring-boot-learning-track](https://github.com/digitalinnovationone/dio-spring-boot-learning-track).
A documentação original do projeto está mais abaixo, na seção [Projeto base](#projeto-base-documentação-original).

## O que o projeto faz

É uma API de orçamento pessoal. A pessoa envia um áudio como *"gastei 50 reais na farmácia"* e a API:

1. transcreve o áudio em texto (`TranscriptionModel`, Whisper);
2. envia o texto ao modelo de linguagem pelo `ChatClient`;
3. o modelo escolhe e chama uma ferramenta da aplicação (*Tool Calling*): registrar um gasto, listar gastos de uma categoria ou resumir os gastos;
4. o caso de uso grava ou consulta as transações no MySQL;
5. a resposta final do modelo vira áudio MP3 (`TextToSpeechModel`).

Os mesmos casos de uso também são expostos como endpoints REST comuns.

## Melhoria implementada

Escolhi uma evolução pequena, que mexe nas três camadas sem quebrar a arquitetura:

### 1. Validações antes de salvar uma transação

Antes, a API aceitava gasto com valor zero ou negativo, sem descrição ou sem categoria.
Agora a própria entidade de domínio `Transaction` valida os dados ao ser criada e lança `InvalidTransactionException`:

| Regra | Mensagem |
|---|---|
| descrição vazia | A descrição da transação é obrigatória. |
| descrição com mais de 255 caracteres | A descrição da transação deve ter no máximo 255 caracteres. |
| valor menor ou igual a zero | O valor da transação deve ser maior que zero. |
| categoria ausente | A categoria da transação é obrigatória. |

A regra fica no domínio, então vale para os dois caminhos de entrada:

- **REST:** o `ApiExceptionHandler` devolve `400 Bad Request` no formato Problem Details (RFC 9457);
- **IA:** o erro volta para o modelo como resultado da ferramenta, e o prompt do sistema orienta o assistente a explicar o motivo em vez de dizer que registrou o gasto.

### 2. Nova consulta: resumo de gastos

Novo caso de uso `SummarizeExpensesUseCase`, que devolve o total por categoria, a quantidade de transações e o total geral.
Ele é exposto de duas formas:

- endpoint `GET /transactions/summary`;
- ferramenta `summarize-expenses` para o *Tool Calling*, usada em perguntas como *"quanto eu gastei no total?"*.

### 3. Correção: valores em reais na resposta

Os valores são gravados em **centavos** (`long`), mas a resposta devolvia o mesmo número como se fosse reais:
um gasto de R$ 15,00 (1500 centavos) aparecia como `1500.0`. Agora a conversão é feita em um só lugar (`Money.centsToReais`)
e a resposta mostra `15.0`.

### 4. Prompt do sistema

O arquivo `prompts/system-message.st` agora explica ao modelo que os valores vão em centavos, quando usar o resumo,
como agir quando uma transação for recusada e que a resposta deve ser curta, porque vira áudio.
O arquivo também passou a ser lido em UTF-8, para os acentos não dependerem da configuração da máquina.

### Arquivos alterados

| Camada | Arquivo | O que mudou |
|---|---|---|
| domínio | `Transaction.java` | validações na criação |
| domínio | `InvalidTransactionException.java` | novo |
| domínio | `TransactionRepository.java` | novo método `findAll()` |
| aplicação | `SummarizeExpensesUseCase.java` | novo caso de uso e ferramenta |
| aplicação | `output/Money.java`, `output/ExpenseSummaryOutput.java` | novos |
| aplicação | `output/TransactionOutput.java` | valor convertido para reais |
| infraestrutura | `TransactionController.java` | endpoint `/summary` e nova ferramenta no `ChatClient` |
| infraestrutura | `handler/ApiExceptionHandler.java` | novo, erro 400 |
| infraestrutura | `JpaTransactionRepository.java` | implementação de `findAll()` |
| recursos | `prompts/system-message.st` | novas instruções |

## Tecnologias

- Java 25
- Spring Boot 4.0.5 (Web, Data JPA, Docker Compose)
- Spring AI 2.0.0-M4 com OpenAI: `gpt-4o-mini` (chat), `whisper-1` (transcrição), `gpt-4o-mini-tts` (voz)
- MySQL 9.6 via Docker Compose
- Lombok
- JUnit 5 e AssertJ
- Gradle 9.4.1

## Como executar

Pré-requisitos: JDK 25, Docker Desktop rodando e uma chave da API da OpenAI.

```bash
export OPENAI_API_KEY="sua_chave_aqui"   # no PowerShell: $env:OPENAI_API_KEY="sua_chave_aqui"
./gradlew bootRun
```

O Spring Boot sobe o MySQL automaticamente pelo `compose.yml`. A API fica em `http://localhost:8080`.

## Como testar

### Testes automatizados

```bash
./gradlew test
```

Os testes de domínio e de casos de uso usam um repositório em memória e **não precisam** de banco nem da OpenAI:

- `TransactionTest`: cada regra de validação;
- `PersistTransactionUseCaseTest`: grava com valor em reais e não grava quando o dado é inválido;
- `SummarizeExpensesUseCaseTest`: total por categoria e total geral.

Os testes `*IT` e o `BudgetingApplicationTests` só rodam quando `OPENAI_API_KEY` está definida; sem ela, são ignorados.

### Fluxo REST

```bash
# Registrar um gasto (valor em centavos)
curl -X POST http://localhost:8080/transactions \
  -H "Content-Type: application/json" \
  -d '{"description": "Compras do mês", "category": "GROCERIES", "amount": 15000}'

# Gasto inválido: responde 400
curl -X POST http://localhost:8080/transactions \
  -H "Content-Type: application/json" \
  -d '{"description": "Remédio", "category": "PHARMA", "amount": 0}'

# Listar por categoria (GROCERIES, PHARMA ou AUTO)
curl http://localhost:8080/transactions/GROCERIES

# Resumo de gastos
curl http://localhost:8080/transactions/summary
```

Exemplo de erro de validação:

```json
{
  "detail": "O valor da transação deve ser maior que zero.",
  "instance": "/transactions",
  "status": 400,
  "title": "Transação inválida"
}
```

Exemplo de resumo:

```json
{
  "categories": [
    { "category": "GROCERIES", "transactionCount": 2, "total": 162.5 },
    { "category": "PHARMA", "transactionCount": 1, "total": 49.9 }
  ],
  "transactionCount": 3,
  "total": 212.4
}
```

### Fluxo por voz

Envie um áudio (há exemplos em `src/test/resources/audio`) e salve a resposta em MP3:

```bash
curl -X POST http://localhost:8080/transactions/ai \
  -F "file=@src/test/resources/audio/recording-1.m4a" \
  -o resposta.mp3
```

Grave também um áudio perguntando *"quanto eu gastei no total?"* para ver a nova ferramenta de resumo em ação.

> **Status:** os testes automatizados e todos os endpoints REST foram executados com sucesso localmente (MySQL via Docker).
> O fluxo por voz chegou até a OpenAI, mas não pôde ser concluído porque a conta usada estava sem créditos (`insufficient_quota`).

## O que aprendi

- **A IA escolhe a ferramenta pela descrição.** O `ChatClient` envia ao modelo o nome, a descrição e os parâmetros de cada método `@Tool`. Uma descrição clara ("use quando a pessoa perguntar quanto gastou no total") faz diferença na escolha certa.
- **IA não substitui regra de negócio.** Pedir no prompt para "não registrar valores negativos" não garante nada. A validação precisa estar no código, no domínio, para valer igual para a API REST e para a IA.
- **Arquitetura em camadas ajuda a evoluir.** Como os casos de uso ficam separados da infraestrutura, a nova consulta de resumo virou ao mesmo tempo endpoint REST e ferramenta da IA, sem duplicar lógica.
- **Dinheiro em centavos.** Guardar valores como `long` em centavos evita erros de arredondamento do `double`. Encontrei um bug justamente nessa conversão, e um teste automatizado deixou o problema evidente.
- **Testar sem depender de serviços externos.** Com um repositório em memória, testei as regras sem banco e sem gastar chamadas na OpenAI. Os testes que dependem da API ficam isolados e só rodam quando há chave configurada.
- **Custos e credenciais.** A chave da OpenAI fica em variável de ambiente, nunca no código, e a API cobra por uso: sem crédito na conta, o fluxo por voz responde erro mesmo com a chave válida.

---

# Projeto base (documentação original)

## Introduction

This final module applies Spring AI in a budgeting API while preserving the same layered architecture used across the track.

The goal is to integrate AI capabilities without bypassing domain and use case boundaries.

## Code Context

The project processes voice commands to create and query financial transactions.

Primary flow:

1. Client uploads an audio file.
2. Audio is transcribed into text.
3. The model selects an application tool/use case.
4. The use case persists or queries transaction data.
5. The final response is converted to audio.

## Project Structure

- `src/main/java/dio/budgeting/domain`
  - Domain model and repository contract.
- `src/main/java/dio/budgeting/application`
  - Use cases used by both REST and AI tool calling.
- `src/main/java/dio/budgeting/infrastructure`
  - HTTP adapters, JPA adapters, and integration glue.

## Module-Specific Topics

### Speech-to-text

- Uses `TranscriptionModel` for audio transcription.
- Model settings are configured in `application.properties`.

### Tool calling

- `ChatClient` registers use-case tools.
- `@Tool` methods expose business capabilities to the model.

### Text-to-speech

- `TextToSpeechModel` produces MP3 output from final text.
- AI endpoint returns generated audio.

## Spring AI Documentation

- Spring AI Reference: https://docs.spring.io/spring-ai/reference/index.html
- ChatModel API: https://docs.spring.io/spring-ai/reference/api/chatmodel.html
- ChatClient API: https://docs.spring.io/spring-ai/reference/api/chatclient.html
- Tools API: https://docs.spring.io/spring-ai/reference/api/tools.html
- Audio Transcriptions API: https://docs.spring.io/spring-ai/reference/api/audio/transcriptions.html
- Audio Speech API: https://docs.spring.io/spring-ai/reference/api/audio/speech.html

## Shared Architecture References

Common architecture concepts are documented in the root README:

- [DDD layers](../README.md#ddd-layered-architecture)
- [Class vs record](../README.md#java-class-vs-java-record-in-domain-modeling)
- [Strong typed identifiers](../README.md#strong-typed-identifiers)
- [Repository pattern](../README.md#repository-pattern)
- [Use cases and Clean Architecture](../README.md#use-cases-and-clean-architecture)
- [Docker Compose support](../README.md#docker-compose-support-in-development)

## How to Run

Set your OpenAI API key:

```bash
export OPENAI_API_KEY="your_api_key_here"
```

Run the application and tests:

```bash
./gradlew bootRun
./gradlew test
```

## Notes

- Educational final project focused on AI plus architectural discipline.
- External provider integration tests may require active credentials.
