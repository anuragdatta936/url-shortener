# URL Shortener

A fully functional URL shortener built in plain Java — no frameworks required.
Paste any long URL and get a short link that redirects in your browser instantly.

Built as a learning project covering **DSA** (Base62 encoding, hashing),
**OOP** (interfaces, dependency injection, service abstraction),
and **System Design** (caching strategies, database sharding, rate limiting).

![Java](https://img.shields.io/badge/Java-8%2B-orange?style=flat-square&logo=java)
![License](https://img.shields.io/badge/license-MIT-blue?style=flat-square)
![Status](https://img.shields.io/badge/status-active-brightgreen?style=flat-square)

---

## Demo

> Paste a long URL → get a short one → click it → browser redirects

```
http://localhost:8080
```

---

## Features

- Shorten any valid HTTP/HTTPS URL to a compact Base62 code
- Browser redirect via HTTP 302 on short link click
- Expiry links with configurable TTL (days)
- Click tracking / analytics per short code
- Clean web UI with one-click copy to clipboard
- Swappable storage backends: in-memory, MySQL, Redis
- Input validation with helpful error messages
- No external dependencies to run locally

---

## Project Structure

```
url-shortener/
├── src/
│   ├── main/java/com/urlshortener/
│   │   ├── Main.java                         # Entry point + CLI demo
│   │   ├── server/
│   │   │   └── SimpleHttpServer.java         # Built-in HTTP server + web UI
│   │   ├── model/
│   │   │   └── UrlMapping.java               # POJO: shortCode, longUrl, expiresAt
│   │   ├── service/
│   │   │   ├── UrlService.java               # Interface: shorten(), resolve()
│   │   │   ├── UrlServiceImpl.java           # Core business logic
│   │   │   ├── StorageService.java           # Interface: save(), get()
│   │   │   ├── InMemoryStorageService.java   # HashMap backend (default)
│   │   │   ├── RedisStorageService.java      # Redis cache-aside pattern
│   │   │   └── DbStorageService.java         # MySQL via JDBC
│   │   ├── util/
│   │   │   └── Base62Encoder.java            # encode(long) / decode(String)
│   │   ├── controller/
│   │   │   └── UrlController.java            # REST endpoint handlers
│   │   ├── exception/
│   │   │   ├── InvalidUrlException.java      # HTTP 400
│   │   │   └── UrlExpiredException.java      # HTTP 410
│   │   └── config/
│   │       └── AppConfig.java                # Wires all components together
│   ├── test/java/com/urlshortener/
│   │   ├── Base62EncoderTest.java            # Unit tests for encoder
│   │   └── UrlServiceIntegrationTest.java    # End-to-end flow tests
│   └── main/resources/
│       └── application.properties
└── pom.xml
```

---

## Getting Started

### Prerequisites

- Java 8 or higher
- No other tools required

Check your version:
```powershell
java -version
```

### Clone the repo

```powershell
git clone https://github.com/YOUR_USERNAME/url-shortener.git
cd url-shortener
```

### Compile

**Windows (PowerShell):**
```powershell
mkdir out
javac -d out (Get-ChildItem -Recurse -Filter "*.java" src\main\java | ForEach-Object { $_.FullName })
```

**Mac / Linux:**
```bash
mkdir out
find src/main/java -name "*.java" | xargs javac -d out
```

### Run the web server

```powershell
java -cp out com.urlshortener.server.SimpleHttpServer
```

Then open **http://localhost:8080** in your browser.

### Run the CLI demo (no browser needed)

```powershell
java -cp out com.urlshortener.Main
```

### Run the tests

**Windows:**
```powershell
javac -cp out -d out (Get-ChildItem -Recurse -Filter "*.java" src\test\java | ForEach-Object { $_.FullName })
java -cp out com.urlshortener.Base62EncoderTest
java -cp out com.urlshortener.UrlServiceIntegrationTest
```

**Mac / Linux:**
```bash
find src/test/java -name "*.java" | xargs javac -cp out -d out
java -cp out com.urlshortener.Base62EncoderTest
java -cp out com.urlshortener.UrlServiceIntegrationTest
```

---

## How It Works

### URL Shortening Flow

```
User submits long URL
        |
        v
  Validate URL (scheme, format)
        |
        v
  Generate unique ID (AtomicLong)
        |
        v
  Encode ID to Base62  ->  e.g. 1000042 -> "4c92Lm"
        |
        v
  Store mapping: "4c92Lm" -> "https://original-url.com"
        |
        v
  Return: http://localhost:8080/4c92Lm
```

### Redirect Flow

```
Browser hits GET /4c92Lm
        |
        v
  Look up "4c92Lm" in storage
        |
   _____|_____
  |           |
Found      Not found
  |           |
  v           v
Check      HTTP 404
expiry
  |
  v
HTTP 302 -> original URL
```

### Why Base62?

Base62 uses `[0-9a-zA-Z]` — 62 characters. With just 7 characters:

```
62^7 = 3,521,614,606,208  (~3.5 trillion unique codes)
```

Converting a database auto-increment ID to Base62 gives unique codes with zero collision risk — no hashing, no retries needed.

---

## Switching Storage Backend

Edit one line in `AppConfig.java`:

```java
// Default — in-memory, zero setup, data lost on restart
return new InMemoryStorageService();

// Redis — ultra-fast reads, cache-aside pattern
return new RedisStorageService();

// MySQL — full persistence
return new DbStorageService(
    "jdbc:mysql://localhost:3306/urlshortener",
    "root",
    "yourpassword"
);
```

### MySQL Setup

```sql
CREATE DATABASE urlshortener;
USE urlshortener;

CREATE TABLE urls (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    short_code  VARCHAR(16)  NOT NULL UNIQUE,
    long_url    TEXT         NOT NULL,
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at  DATETIME     NULL,
    click_count BIGINT       NOT NULL DEFAULT 0
);

CREATE INDEX idx_short_code ON urls(short_code);
```

---

## API Reference

| Method | Path | Description |
|--------|------|-------------|
| `GET` | `/` | Web UI homepage |
| `POST` | `/shorten` | Shorten a URL (form submission) |
| `GET` | `/{shortCode}` | Redirect to original URL |

### Shorten a URL (curl)

```bash
curl -X POST http://localhost:8080/shorten \
  -d "longUrl=https://github.com/octocat/Hello-World"
```

### Redirect

```bash
curl -L http://localhost:8080/4c92Lm
# HTTP 302 -> https://github.com/octocat/Hello-World
```

---

## Key Design Decisions

| Decision | Reason |
|----------|--------|
| Base62 over MD5 hashing | Auto-increment IDs guarantee uniqueness — no collision handling needed |
| `StorageService` interface | Storage backend can be swapped without changing any business logic |
| `UrlService` interface | Business logic can be tested in isolation with a mock storage |
| Cache-aside with Redis | Reads dominate in a URL shortener — caching hot codes cuts DB load significantly |
| Atomic SQL `UPDATE` for click counts | Avoids race conditions that a read-modify-write in Java would cause |
| Stateless `UrlServiceImpl` | Safe to use as a singleton — thread-safety is delegated to the storage layer |
| `com.sun.net.httpserver` | Zero dependencies — runs on any JDK 8+ install with no setup |

---

## Roadmap

- [ ] Custom aliases (e.g. `/my-link` instead of a random code)
- [ ] QR code generation for each short URL
- [ ] Analytics dashboard (clicks over time, referrers)
- [ ] Rate limiting per IP
- [ ] Spring Boot migration
- [ ] Docker support

---

## License

MIT — free to use, modify, and distribute.
