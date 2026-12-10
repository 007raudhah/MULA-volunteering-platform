# MULA — Quick Start

Run the platform in under 5 minutes. Full details are in `README.md`.

## Prerequisites

- **JDK 17+** — [adoptium.net](https://adoptium.net/) (`java -version` to verify)
- **Git** (`git --version` to verify)
- **Gemini API key** (free) — get one at [aistudio.google.com](https://aistudio.google.com/)
- Any modern browser

## 1. Clone

```bash
git clone https://github.com/007raudhah/MULA-volunteering-platform.git
cd MULA-volunteering-platform
```

## 2. Add your Gemini key

Create a file named `.env` in the project root containing:

```
GEMINI_API_KEY=your_key_here
```

> Without it the site still works — RAFIQ just falls back to keyword matching instead of live AI.

## 3. Compile

```bash
javac -cp "lib/sqlite-jdbc.jar" -d out backend/*.java backend/core/*.java backend/models/*.java backend/exceptions/*.java backend/services/*.java
```

All required JARs are already in `lib/` — nothing else to install.

## 4. Run the server

```bash
java -cp "out;lib/sqlite-jdbc.jar;lib/slf4j-api.jar;lib/slf4j-nop.jar" MainServer
```

> Mac/Linux: use `:` instead of `;` in the classpath.

Keep this window open. Success looks like:

```
MULA Server running at http://localhost:8080
Gemini Live API: ENABLED
```

## 5. Open the site

Go to **http://localhost:8080/member1-discovery/index.html**

(Do not double-click the HTML files — the backend must serve them for API calls to work.)

## 6. Demo accounts

| Role | Email | Password | Extra |
|---|---|---|---|
| Volunteer | `nicole.tan@student.um.edu.my` | `Mula2026!` | — |
| Admin | `sarah.chen@mula.org.my` | `AdminMula2026!` | 2FA code: `123456` |

## Quick smoke test

Ask RAFIQ *"Find a beach cleanup"* — a live Gemini reply with a pre-fill card means everything works.

## Troubleshooting

| Problem | Fix |
|---|---|
| Port 8080 in use | Close the other app or change the port in `backend/MainServer.java` |
| RAFIQ replies feel canned | Gemini key missing/invalid — check `.env`, restart the server |
| API calls all fail | Open the site via `http://localhost:8080/...`, not the file system |
| `mula.db` missing | Normal — it regenerates from `data/*.txt` automatically |
