# MULA — AI-Powered Volunteering Platform

**Find your purpose. Match your skills. Make an impact.**

MULA is an AI-first web volunteering platform built to simplify how youth discover, match with, register for, and manage verified volunteering opportunities. Instead of manually searching scattered listings and repeatedly filling out forms, volunteers interact with **RAFIQ** (the Volunteer AI Assistant), while Super Admins use the **MULA AI Diagnostic Copilot & Review Assistant** to vet NGO proposals, coordinate event logistics, and enforce community safety.

---

## Key Features

### 1. Volunteer Portal & RAFIQ AI Assistant
* **Conversational Discovery & Suitability Matching:** Natural-language programme search powered by LLM Function Calling and a weighted Java suitability scoring algorithm (`0–100%`) evaluating interests, skills, Klang Valley transit location, and availability.
* **AI-Assisted Auto-Fill & Human-in-the-Loop (HITL) Confirmation:** Automatically retrieves saved volunteer profile details, prompts conversationally for any missing mandatory fields, and requires explicit user confirmation before committing or cancelling registrations.
* **Proactive Nudges:** 24-hour last-minute slot rescue alerts for nearby volunteers and 2-hour post-event safety/vibe check-ins that update NGO Trust Scores.
* **Digital Volunteer QR Pass:** Generates a unique token-based QR code upon confirmed registration for instant event-day check-in.

### 2. Zero-Password NGO Partner Portal
* **Statutory Registration & Email OTP:** NGOs submit ROS/SSM registration details and verification documents without managing login passwords, verifying identity via a 6-digit email OTP gateway.
* **6-Stage Programme Proposal Submission:** Organisers submit detailed event proposals, safety permits, volunteer duties, and T-shirt/catering requirements for administrative review.

### 3. Admin Command Suite & AI Diagnostic Copilot (Advisory Only)
* **Proposal Safety & Compliance Vetting:** Automatically inspects NGO proposals for safety omissions, evacuation protocol gaps, and unverified permits, calculating a diagnostic quality index score (e.g., `94/100`).
* **AI-Generated Proposal Decision & Logistics Emails:** Pre-drafts editable email templates for Admins to approve, request revisions, or reject NGO proposals, as well as aggregated Logistics Dispatch Emails (dry-fit T-shirt counts, Halal/Vegetarian/Vegan meal ratios, and severe allergy rosters).
* **Event-Day Web QR Scanner & 3-Strike Governance:** Browser-based QR scanner validating 6 check-in states, paired with automated 3-strike unexcused absence flagging and appeal review dossiers.

---

## Project Architecture & FOP Constraints

This project connects a **Web Frontend (HTML/CSS/JS or React)** to a **Pure Java Backend** built strictly within **Fundamentals of Programming (FOP)** constraints:
* **No SQL Databases or Java Collections:** All runtime entities are stored in fixed-capacity plain arrays (`[]`) paired with integer logical-size counters (`count++`).
* **OOP Design:** Uses inheritance (`User` $\rightarrow$ `Volunteer` / `Admin`) and both runtime (method overriding) and compile-time (method overloading) polymorphism.
* **Custom Exceptions:** Enforces business rules via `ProgrammeFullException`, `UnverifiedProgrammeException`, `DuplicateRegistrationException`, `IncompleteProfileException`, and `DataPersistenceException`.
* **File I/O Persistence:** Uses `BufferedReader` and `BufferedWriter` with pipe (`|`) delimiters across `.txt` files in `/data`, protected by `synchronized` methods to prevent concurrency overwrites.
* **Lightweight HTTP Bridge:** Exposes REST/JSON endpoints using Java's built-in `com.sun.net.httpserver.HttpServer`.

---

## Repository Structure

```text
MULA-Volunteering-Platform/
├── .gitignore                  # Excludes .class files, .env, and secret API keys
├── README.md                   # Project documentation and setup guide
│
├── data/                       # Pipe-delimited (|) .txt persistence files
│   ├── users.txt               # Volunteer & Admin profiles, 3-strike flags
│   ├── ngos.txt                # Partner NGOs, ROS/SSM status, Trust Scores
│   ├── programmes.txt          # Event listings, slots, isVerified status
│   ├── registrations.txt       # Bookings, QR tokens, statuses
│   ├── feedback.txt            # Post-event check-in comments & sentiment
│   └── attendance.txt          # Event-day QR scan timestamps
│
├── backend/                    # Pure Java FOP Backend & HTTP Server
│   ├── MainServer.java         # Entry point starting HttpServer on port 8080
│   ├── FileManager.java        # Startup loadAllData() & atomic saveAllData()
│   ├── GeminiClient.java       # LLM API client & Function Calling router
│   ├── models/                 # OOP domain classes (User, Volunteer, Admin, NGO, etc.)
│   ├── exceptions/             # Custom Exception classes
│   └── services/
│       ├── DiscoveryAndRafiqService.java   # Member 1: Search, Matching, RAFIQ AI, QR
│       ├── UserAndGovernanceService.java   # Member 2: Auth, 5-Step Onboarding, Appeals
│       └── AdminAndNgoService.java         # Member 3: NGO Portal, AI Copilot, Emails
│
└── frontend/                   # Web UI (Plus Jakarta Sans, pastel squircle theme)
    ├── shared/                 # Global CSS tokens & collapsible navigation drawer
    ├── member1-discovery/      # Landing, Explore, Details, RAFIQ Chat, QR Pass/Scanner
    ├── member2-account/        # Auth, 5-Step Onboarding, Profile, 3-Strike Governance
    └── member3-admin-ngo/      # NGO Portal, Admin Dashboard, AI Copilot, Prep Emails
```

---

## Team Division of Responsibilities

| Member | Branch Name | Core Ownership |
| :--- | :--- | :--- |
| **Member 1** | `member1-rafiq` | Landing Page, Explore Programmes, Programme Details, **RAFIQ Volunteer AI**, Registration Modal, Digital QR Pass & Event-Day QR Scanner (`33.5%`) |
| **Member 2** | `member2-account` | Shared Design System & Navigation Drawer, Base OOP/File I/O Setup, Sign Up/Login, **5-Step Onboarding**, Profile/Settings & 3-Strike Disciplinary/Appeal System (`33.0%`) |
| **Member 3** | `member3-admin` | Zero-Password NGO Portal & Email OTP, Admin Login/2FA, **MULA AI Diagnostic Copilot**, Proposal Decision Emails & Volunteer Logistics Dispatch (`33.5%`) |

---

## How to Run Locally

### Prerequisites
* **Java Development Kit (JDK) 17 or higher**
* A **Google Gemini API Key** (from [Google AI Studio](https://aistudio.google.com/)) or OpenAI API Key
* A modern web browser (Chrome, Edge, or Safari)

### Step 1: Clone the Repository
```bash
git clone https://github.com/<your-username>/MULA-Volunteering-Platform.git
cd MULA-Volunteering-Platform
```

### Step 2: Configure Your API Key
Never hardcode your API key in Java files. Set it as an environment variable in your terminal:
* **Windows (Command Prompt):**
  ```cmd
  set GEMINI_API_KEY=your_api_key_here
  ```
* **Windows (PowerShell):**
  ```powershell
  $env:GEMINI_API_KEY="your_api_key_here"
  ```
* **Mac / Linux:**
  ```bash
  export GEMINI_API_KEY="your_api_key_here"
  ```

### Step 3: Compile and Run the Java Backend
```bash
javac -cp "lib/sqlite-jdbc.jar" -d out backend/*.java backend/core/*.java backend/models/*.java backend/exceptions/*.java backend/services/*.java
java -cp "out;lib/sqlite-jdbc.jar;lib/slf4j-api.jar;lib/slf4j-nop.jar" MainServer
```
You should see: `MULA Server running at http://localhost:8080`

### Step 3b: SQLite Database (free & safe)
MULA persists its primary data in the pipe-delimited `.txt` files under `data/` (FOP requirement). Every save is also mirrored into a real SQL database — **SQLite** at `data/mula.db`:

* **Free**: the SQLite engine is public domain and the JDBC driver (`lib/sqlite-jdbc.jar`, org.xerial) is Apache 2.0 — no license fees, no server to rent.
* **Safe**: the database is a single file inside your project folder. No network daemon, no passwords in code, no cloud dependency. Deleting the file is always safe — it is rebuilt from the `.txt` sources on the next save.

The mirror refreshes on every data-changing API call, on a 5-minute timer, and once more on graceful shutdown. Tables: `users`, `organisations`, `programmes`, `registrations`, `proposals`, `attendance`, `feedback`, `appeals`, `audit_logs`.

Query it with any SQLite tool, e.g.:
```bash
java -cp "lib/sqlite-jdbc.jar;lib/slf4j-api.jar;lib/slf4j-nop.jar" org.sqlite.SQLiteCLI data/mula.db
```
or open `data/mula.db` in the "SQLite Viewer" VS Code extension / DB Browser for SQLite.

### Step 4: Launch the Frontend
* Open `frontend/member1-discovery/index.html` in your browser (or use VS Code **Live Server**).
* Ensure the Java backend remains running on port `8080` so `fetch()` requests and AI chats connect properly.

---

## GitHub Collaboration Workflow

1. **Pull latest `main` before starting work:**
   ```bash
   git checkout main
   git pull origin main
   ```
2. **Switch to your assigned feature branch:**
   ```bash
   git checkout -b member1-rafiq   # Use your assigned branch name
   ```
3. **Commit and push changes regularly:**
   ```bash
   git add .
   git commit -m "Add RAFIQ suitability score calculation"
   git push origin member1-rafiq
   ```
4. **Stay inside your assigned folders** (`member1-*`, `member2-*`, `member3-*`) to avoid merge conflicts, and open a Pull Request into `main` once tested.