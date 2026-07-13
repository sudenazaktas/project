# 🪙 CryptoPal — AI-Powered Crypto Trading Platform

CryptoPal is a full-stack cryptocurrency trading platform that combines real-time market data, trading operations, and AI-powered insights. Built as a modular monolith with Spring Boot backend and React frontend.

## 🏗️ Architecture

```
┌─────────────────────────────────────────────────────────┐
│                   CryptoPal Web App                      │
│               (React SPA - Vite)                         │
│  ┌──────────┐ ┌──────────┐ ┌─────────┐ ┌─────────────┐ │
│  │  Auth UI │ │  Market  │ │ Trading │ │  AI Chat    │ │
│  │  Pages   │ │  Prices  │ │ Modals  │ │  Interface  │ │
│  └──────────┘ └──────────┘ └─────────┘ └─────────────┘ │
└───────────────────────┬─────────────────────────────────┘
                        │ REST API
┌───────────────────────┴─────────────────────────────────┐
│                   CryptoPal Core                         │
│             (Spring Boot - Java 21)                      │
│  ┌──────────┐ ┌──────────┐ ┌─────────┐ ┌─────────────┐ │
│  │   Auth   │ │  Market  │ │ Trading │ │ AI Insights │ │
│  │  Module  │ │  Module  │ │ Module  │ │   Module    │ │
│  └────┬─────┘ └────┬─────┘ └────┬────┘ └──────┬──────┘ │
└───────┼─────────────┼───────────┼──────────────┼────────┘
        │             │           │              │
   ┌────┴────┐   ┌────┴────┐  ┌──┴───┐    ┌─────┴─────┐
   │  Redis  │   │ Ticker  │  │ Post │    │  Google   │
   │ (Cache) │   │ Engine  │  │ greSQL│   │  Gemini   │
   └─────────┘   └─────────┘  └──────┘    └───────────┘
```

## 🚀 Quick Start

Follow these steps in order — after the last one the app is running at `http://localhost:5173`.

### Prerequisites

Install these first if you don't have them:

- **Java 21+** JDK (tested on 21 and 23) — [Download](https://adoptium.net/)
- **Node.js 18+** and npm — [Download](https://nodejs.org/)
- **Docker Desktop** (includes Docker Compose) — [Download](https://www.docker.com/products/docker-desktop/)
- A free **Google Gemini API key** — sign in at [aistudio.google.com/apikey](https://aistudio.google.com/apikey) and click "Create API key"

> Maven is **not** required — the project ships with the Maven wrapper (`mvnw`), which downloads everything on first run.

### 1. Clone the Repository

```bash
git clone https://github.com/sudenazaktas/project.git
cd project
```

### 2. Set Up Environment Variables

```bash
# Copy the example env file (Windows PowerShell: copy .env.example .env)
cp .env.example .env
```

Then open `.env` in any editor and replace `your-gemini-api-key-here` with **your own** Gemini API key. Everything else can stay at its default for local use.

### 3. Start Infrastructure (PostgreSQL + Redis)

Make sure Docker Desktop is running, then:

```bash
docker compose up -d
```

This starts **PostgreSQL 16** (port `5432`) and **Redis 7** (port `6379`), and automatically creates all database tables from `schema.sql` on first startup.

### 4. Start the Backend

Open a terminal in the project folder:

```powershell
# Windows PowerShell
cd cryptopal-core
$env:GEMINI_API_KEY = "your-gemini-api-key-here"   # same key you put in .env
.\mvnw spring-boot:run
```

```bash
# macOS / Linux
cd cryptopal-core
export GEMINI_API_KEY="your-gemini-api-key-here"
./mvnw spring-boot:run
```

The backend is ready when the log says `Started CryptoPalApplication`. It runs at `http://localhost:8080`.

- Swagger UI (interactive API docs): [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)

### 5. Start the Frontend

Open a **second** terminal in the project folder:

```bash
cd cryptopal-webapp
npm install
npm run dev
```

Open `http://localhost:5173` in your browser, register an account (you get a random starting balance), and start trading. 🎉

## 📋 Environment Variables

| Variable | Description | Default |
|----------|-------------|---------|
| `DB_URL` | PostgreSQL JDBC URL | `jdbc:postgresql://localhost:5432/cryptopal` |
| `DB_USERNAME` | Database username | `cryptopal` |
| `DB_PASSWORD` | Database password | `cryptopal123` |
| `REDIS_HOST` | Redis host | `localhost` |
| `REDIS_PORT` | Redis port | `6379` |
| `GEMINI_API_KEY` | Google Gemini API key | *(required)* |
| `GEMINI_MODEL` | Gemini model name | `gemini-flash-lite-latest` |

## 🧩 Modules

### Auth Module
- User registration with random starting balance ($10,000 - $100,000)
- Login with session token (stored in Redis)
- Token-based authentication for protected endpoints

### Market Data Module
- Ticker Engine: simulates realistic crypto price fluctuations
- 15-second price refresh cycle
- Redis caching for sub-millisecond price reads
- Historical price snapshots in PostgreSQL

### Trading Module
- Buy/Sell with full transactional integrity (ACID)
- Balance and portfolio validation
- Complete transaction history logging

### AI Insights Module
- Google Gemini integration
- Context-aware prompts (portfolio, transactions, market data)
- Resilient error handling with fallbacks

## 🔌 API Endpoints

| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| POST | `/api/auth/register` | — | Register new user (assigns a random starting balance) |
| POST | `/api/auth/login` | — | Login, returns a session token cached in Redis |
| POST | `/api/auth/logout` | Bearer | Logout, invalidates the session token |
| GET | `/api/market/prices` | — | Get all current prices (served from Redis) |
| GET | `/api/market/prices/{symbol}` | — | Get single price |
| GET | `/api/market/prices/history` | — | Get price history (optional `?symbol=BTC`) |
| POST | `/api/trading/buy` | Bearer | Buy cryptocurrency |
| POST | `/api/trading/sell` | Bearer | Sell cryptocurrency |
| GET | `/api/trading/portfolio` | Bearer | Get user portfolio |
| GET | `/api/trading/history` | Bearer | Get transaction history |
| POST | `/api/ai/chat` | Bearer | Chat with AI assistant |

Protected endpoints expect an `Authorization: Bearer <token>` header; the token is returned by the register/login endpoints and validated against Redis on every request.

## 🛠️ Tech Stack

- **Backend**: Spring Boot 3.3.5, Java 21
- **Frontend**: React 18, Vite 6
- **Database**: PostgreSQL 16
- **Cache**: Redis 7
- **AI**: Google Gemini (gemini-flash-lite-latest)
- **API Docs**: Swagger / OpenAPI 3
- **Infrastructure**: Docker Compose

## 🔧 Troubleshooting

### Backend crashes with `Unable to connect to Redis` / `failed to create a child event loop`

On some Windows machines the JDK cannot create its internal selector pipe because
Unix-domain socket files under the user profile directory are blocked (typically by
antivirus or folder-sync software). The full error chain ends with
`java.net.SocketException: Invalid argument: connect`.

**Fix:** point the JDK's socket temp directory to a simple path before starting the backend:

```powershell
# PowerShell — create the folder once, then set the option for the session
mkdir C:\Temp -Force
$env:JAVA_TOOL_OPTIONS = "-Djdk.net.unixdomain.tmpdir=C:/Temp"
mvn spring-boot:run
```

To make it permanent, add `JAVA_TOOL_OPTIONS` with that value to your user
environment variables.

## 📁 Supported Cryptocurrencies

BTC (Bitcoin), ETH (Ethereum), BNB, SOL (Solana), ADA (Cardano), XRP, DOGE (Dogecoin), DOT (Polkadot), AVAX (Avalanche), MATIC (Polygon)

## 📝 License

This project is developed as part of the i2i Academy training program.
