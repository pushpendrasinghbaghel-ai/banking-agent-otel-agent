# Banking AI Agent - OpenTelemetry Java Agent Version

A Spring Boot AI-powered banking agent with **zero built-in instrumentation**. Observability is provided entirely by the OpenTelemetry Java Agent at runtime.

## 🎯 Key Features

- **Spring AI Integration** - Uses Ollama (llama3.2) for natural language banking operations
- **Zero Code Instrumentation** - No OTel SDK dependencies in the codebase
- **OTel Java Agent** - Automatic bytecode injection at runtime
- **HTTP/JDBC Visibility** - Agent captures HTTP requests and database queries

## ⚠️ Important Limitation

The OTel Java Agent provides **HTTP-level visibility only** for LLM calls:

| What Agent Captures | What Agent Misses |
|---------------------|-------------------|
| `POST http://localhost:11434/api/chat` | Prompt content |
| HTTP status codes | Completion content |
| Request duration | Token counts |
| JDBC queries | Model name (beyond URL parsing) |
| Spring MVC calls | Spring AI semantic spans |

**For full Spring AI observability, use the OTel SDK version.**

## 🚀 Quick Start

### Prerequisites

- Java 21+
- Maven 3.8+
- Ollama with llama3.2 model
- Dynatrace environment with OTLP endpoint
- OpenTelemetry Java Agent (included in `agents/` folder)

### Setup

1. **Download the OTel Java Agent (if not present):**

```powershell
# PowerShell
Invoke-WebRequest -Uri "https://github.com/open-telemetry/opentelemetry-java-instrumentation/releases/latest/download/opentelemetry-javaagent.jar" -OutFile "agents/opentelemetry-javaagent.jar"
```

```bash
# Bash
curl -L -o agents/opentelemetry-javaagent.jar https://github.com/open-telemetry/opentelemetry-java-instrumentation/releases/latest/download/opentelemetry-javaagent.jar
```

2. **Build the application:**

```bash
mvn clean package -DskipTests
```

3. **Run with OTel Agent:**

```bash
# Set environment variables
export OTEL_SERVICE_NAME=banking-agent-otel-agent
export OTEL_EXPORTER_OTLP_ENDPOINT=https://{your-env}.live.dynatrace.com/api/v2/otlp
export OTEL_EXPORTER_OTLP_HEADERS="Authorization=Api-Token dt0c01.xxx"
export OTEL_TRACES_EXPORTER=otlp
export OTEL_METRICS_EXPORTER=otlp
export OTEL_LOGS_EXPORTER=otlp

# Run with agent
java -javaagent:agents/opentelemetry-javaagent.jar \
  -jar target/banking-agent-0.0.1-SNAPSHOT.jar
```

4. **Test the API:**

```bash
# Health check
curl http://localhost:8080/actuator/health

# List accounts
curl http://localhost:8080/api/accounts

# Chat with AI agent
curl -X POST http://localhost:8080/api/agent/chat \
  -H "Content-Type: application/json" \
  -d '{"message": "What is the balance of account ACC001?"}'
```

## 📁 Project Structure

```
src/main/java/com/banking/agent/
├── service/
│   ├── SimpleChatService.java      # Simple chat (no tracing)
│   ├── AccountService.java         # Account operations
│   └── TransactionService.java     # Transaction operations
├── agent/
│   └── BankingAgent.java           # AI agent logic
└── controller/
    └── BankingAgentController.java # REST API

agents/
└── opentelemetry-javaagent.jar     # OTel Java Agent
```

**Note:** No `DynatraceMonitoringConfig.java`, `LlmMonitoringService.java`, or other OTel SDK classes!

## 🔍 Dynatrace Visibility

In Dynatrace, you'll see:

- **Service: `banking-agent-otel-agent`** with HTTP traces
- **Span types:** `GET /api/accounts`, `POST` (to Ollama), `SELECT` (JDBC)
- **Missing:** `spring.ai.chat.*`, `llm.provider`, `llm.tokens.*`

### Example Trace Comparison

**OTel Agent sees:**
```
Span: POST
├── http.url: http://localhost:11434/api/chat
├── http.method: POST
├── http.status_code: 200
└── Duration: 1905ms
```

**OTel SDK would see:**
```
Span: spring.ai.chat.llama3.2
├── llm.provider: ollama
├── llm.model: llama3.2
├── gen_ai.prompt: "What is the balance..."
├── gen_ai.completion: "Your account balance is..."
├── llm.tokens.input: 145
├── llm.tokens.output: 42
└── Duration: 1905ms
```

## 📈 Comparison

This repo is part of a 3-repo POV comparing observability approaches:

| Repo | Approach | Spring AI Visibility |
|------|----------|---------------------|
| banking-agent-otel-sdk | OTel SDK | ✅ Full |
| **banking-agent-otel-agent** (this) | OTel Java Agent | ❌ HTTP only |
| spring-ai-observability-pov | Whitepaper & Tests | N/A |

## 📄 License

MIT License
