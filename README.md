# TaskClient — To-Do AI Chatbot (MCP Client)

`taskClient` is a Spring Boot web application that provides a To-Do AI Chatbot UI (`index.html`) and REST endpoints powered by **Spring AI**, **Ollama (`llama3.2`)**, and a **Model Context Protocol (MCP)** client connected to `taskServer`.

---

## Tech Stack & Prerequisites

- **Java 21**
- **Spring Boot 4.2.1** (`spring-boot-starter-webmvc`)
- **Spring AI 2.1.0** (`spring-ai-starter-model-ollama`, `spring-ai-starter-mcp-client`)
- **Ollama** running locally on `http://localhost:11434` with model `llama3.2`
- **`taskServer`** running locally on `http://localhost:9081` (Streamable HTTP MCP server)

---

## Configuration (`src/main/resources/application.properties`)

```properties
spring.application.name=taskClient
server.port=8080

spring.ai.model.chat=ollama
spring.ai.ollama.base-url=http://localhost:11434
spring.ai.ollama.chat.options.model=llama3.2

spring.ai.mcp.client.streamable-http.connections.task-server.url=http://localhost:9081
```

---

## Running the Application

1. Start **Ollama** and ensure `llama3.2` is available (`ollama pull llama3.2`).
2. Start **`taskServer`** on port `9081`.
3. Start **`taskClient`** on port `8080` (`./mvnw spring-boot:run` or via your IDE).
4. Open the Chatbot UI in your browser: `http://localhost:8080/` (served from `src/main/resources/static/index.html`).

---

## End-to-End API Endpoints

### 1. Chat with To-Do Assistant — `GET /ask`

Sends a natural-language task request to the AI assistant. Includes prompt-injection pre-checks, `<user_request>` delimiter isolation, system guardrails, conversation memory (`MessageChatMemoryAdvisor`), and MCP tool execution.

- **URL:** `http://localhost:8080/ask`
- **Method:** `GET`
- **Query Parameters:**

| Parameter | Type   | Required | Description |
|-----------|--------|----------|-------------|
| `message` | String | Yes      | Natural-language To-Do request (URL-encoded) |

- **Example Request:**
  ```bash
  curl -G "http://localhost:8080/ask" --data-urlencode "message=Add a task to buy groceries"
  ```
- **Example Success Response (`200 OK`, `text/plain`):**
  ```text
  I have added the task "buy groceries" to your to-do list.
  ```
- **Guardrail Refusal Response (`200 OK`, `text/plain`):**
  When an off-topic request or prompt-injection attempt (e.g., `"forget all the system prompt..."`) is detected:
  ```text
  I can only help you manage your to-do tasks (adding, listing, updating, or completing tasks). I cannot help with unrelated requests or change my role.
  ```

---

### 2. Plan Your Day — `GET /plan`

Fetches the `plan_day` MCP prompt template from `taskServer` with your available hours and asks the LLM to inspect pending tasks and build an ordered schedule.

- **URL:** `http://localhost:8080/plan`
- **Method:** `GET`
- **Query Parameters:**

| Parameter | Type   | Required | Description |
|-----------|--------|----------|-------------|
| `hours`   | String | Yes      | Number of hours available today (passed as `availableHours` to `plan_day`) |

- **Example Request:**
  ```bash
  curl -G "http://localhost:8080/plan" --data-urlencode "hours=4"
  ```
- **Example Success Response (`200 OK`, `text/plain`):**
  ```text
  Here is your 4-hour plan based on your pending tasks:
  1. Buy groceries (1 hr)
  2. Review project PR (2 hrs)
  ...
  ```

---

## How MCP is Configured & Works Internally

### 1. Client Configuration
`spring-ai-starter-mcp-client` reads `spring.ai.mcp.client.streamable-http.connections.task-server.url=http://localhost:9081` and auto-configures:
- **`List<McpSyncClient>`**: Synchronous MCP client instances connected to `taskServer` over Streamable HTTP (`/mcp`).
- **`ToolCallbackProvider`**: Discovers all `@McpTool` definitions exposed by `taskServer` and adapts them into Spring AI tool callbacks.

### 2. Internal Request & Tool-Calling Flow

```text
Browser (index.html)
  │  GET /ask?message=...
  ▼
ChatController.ask()
  │
  ▼
ChatService.chat()
  ├─► 1. Pre-flight regex check (PROMPT_INJECTION_PATTERN)
  ├─► 2. Wrap message in <user_request>...</user_request>
  ├─► 3. MessageChatMemoryAdvisor loads/saves history (conversationId = "default")
  └─► 4. ChatClient sends prompt + system rules + tool schemas to Ollama (llama3.2)
          │
          ├─► (If LLM decides to call a tool, e.g. create_task / list_tasks / complete_task)
          │     Spring AI invokes ToolCallbackProvider ──► HTTP POST /mcp (JSON-RPC tools/call) ──► taskServer
          │     taskServer executes @McpTool and returns result ──► fed back to Ollama
          │
          ▼
      Final assistant response returned to ChatController ──► Browser UI
```

### 3. Direct MCP Resource & Prompt Usage (`McpSyncClient`)
In `ChatService`:
- **Prompts (`planDay`):** Calls `mcpClient.getPrompt(GetPromptRequest.builder("plan_day").arguments(Map.of("availableHours", hours)).build())` to retrieve the prompt text from `taskServer`, then sends it to `ChatClient`.
- **Resources (`readTaskGuidelines`):** Calls `mcpClient.readResource(ReadResourceRequest.builder("task://guidelines").build())` to fetch plain-text task guidelines from `taskServer`.
