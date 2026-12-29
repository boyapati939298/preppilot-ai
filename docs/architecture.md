# PrepPilot AI — Architecture

PrepPilot AI uses a modular monolith architecture separated into clear frontend, backend, database, and AI integration layers.

## Repository Layout

```text
preppilot-ai/
├── backend/       # Spring Boot 4 REST API (Maven, Java 25, Spring Security, Spring Data MongoDB, Spring AI)
├── frontend/      # React + Vite SPA (JavaScript, HTML5, CSS3)
├── docs/          # Architecture and API documentation
├── README.md
├── .gitignore
└── LICENSE
```

## Backend Module Boundaries (`com.preppilot.ai`)

| Package | Responsibility |
| --- | --- |
| `config` | Security filter chain, CORS rules, MongoDB auditing |
| `security` | JWT signing/validation, servlet auth filter, `UserDetails` adapter |
| `user` | `User` MongoDB document, `Role` enum (`STUDENT`, `ADMIN`), repository |
| `auth` | Registration, login, current-user endpoint, DTOs, auth service |
| `health` | Public `/api/health` readiness endpoint |
| `ai` | Thin `AiGatewayService` wrapper around Spring AI OpenAI `ChatClient` |
| `common` | Shared `ApiError`, `ApiException`, and `GlobalExceptionHandler` |

Future feature modules (`lms`, `questions`, `mockinterview`, `coding`, `resume`, `quizzes`, `analytics`, `admin`) will follow the same package-by-feature convention.

## Authentication Flow

1. Client calls `POST /api/auth/register` or `POST /api/auth/login`.
2. Public registration always assigns `Role.STUDENT`; credentials are hashed with BCrypt.
3. Server issues a signed HS256 JWT containing the user ID (`sub`), email, and role claim.
4. Client stores the token and sends `Authorization: Bearer <token>` on subsequent requests.
5. `JwtAuthenticationFilter` validates the token per request (stateless session policy) and populates `SecurityContextHolder`.
6. Role-based access control protects `/api/admin/**` (`ROLE_ADMIN`) and authenticated routes (`/api/auth/me`, etc.).

## AI Integration Layer

Spring AI is configured with the OpenAI starter (`spring-ai-starter-model-openai`). Feature modules depend on `AiGatewayService` rather than calling `ChatClient` directly, keeping prompts, retries, and provider config centralized. If `OPENAI_API_KEY` is not set, the application still boots and fails gracefully only when an AI endpoint is invoked.

## Environment Variables

### Backend (`backend/.env.example`)
- `MONGODB_URI` — MongoDB connection URI (default: `mongodb://localhost:27017/preppilot_ai`)
- `JWT_SECRET` — Base64 or plain string secret (minimum 32 bytes for HS256)
- `JWT_EXPIRATION_MS` — Token lifetime in milliseconds (default: `86400000`, 24h)
- `OPENAI_API_KEY` — OpenAI API key used by Spring AI
- `OPENAI_MODEL` — OpenAI chat model (default: `gpt-4o-mini`)
- `CORS_ALLOWED_ORIGINS` — Comma-separated allowed origins (default: `http://localhost:5173`)
- `SERVER_PORT` — Backend port (default: `8080`)

### Frontend (`frontend/.env.example`)
- `VITE_API_BASE_URL` — Optional API base URL (leave empty in dev to use the Vite proxy to `http://localhost:8080`)
