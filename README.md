# PSYRA — Psychological Relief Assistant

> **Tagline:** *"The Chatbot That Holds Space for Every Emotion"*

PSYRA is a full-stack emotional wellness and self-reflection web application built with **HTML5, CSS3, Vanilla JavaScript, Java 17, Spring Boot, Spring Security, Spring Data JPA/Hibernate, MySQL**, and the **xAI Grok API**.

> **Disclaimer:** PSYRA is a gentle wellness-support and self-reflection tool. It is **not** a doctor, therapist, clinical diagnostic system, or replacement for professional mental health care.

---

## Project Structure

```text
PSYRA/
├── backend/
│   ├── pom.xml
│   └── src/
│       ├── main/
│       │   ├── java/com/psyra/
│       │   │   ├── PsyraApplication.java
│       │   │   ├── config/          # AssessmentProperties, GrokProperties
│       │   │   ├── controller/      # REST controllers (/api/auth, /api/assessments, /api/chat, ...)
│       │   │   ├── dto/             # Validated request & response records
│       │   │   ├── entity/          # JPA entities mapped to MySQL tables
│       │   │   ├── exception/       # GlobalExceptionHandler & custom exceptions
│       │   │   ├── repository/      # Spring Data JPA repositories
│       │   │   ├── security/        # SecurityConfig, BCrypt, RateLimitFilter, UserDetails
│       │   │   ├── service/         # Business logic, Scoring, GrokService, CrisisSafetyService
│       │   │   └── util/            # SecurityUtils
│       │   └── resources/
│       │       ├── application.properties
│       │       └── static/          # HTML5, CSS3, Vanilla JS frontend + SVG mascot
│       └── test/
│           ├── java/com/psyra/      # Repository, Service, Grok & MockMvc integration tests
│           └── resources/
│               └── application.properties
├── database/
│   └── schema.sql                   # Complete MySQL 8.0+ schema with constraints & indexes
├── .env.example                     # Environment variable template
└── README.md
```

---

## Core Features

1. **Modern Landing Page (`/`)**: Warm cream/pastel aesthetic, custom animated SVG robot mascot (`PSYRA-Bot`), light/dark theme toggle, and all 7 informational sections with non-medical disclaimer.
2. **Spring Security Authentication (`/login.html`, `/register.html`)**: BCrypt password hashing (cost 12), duplicate email prevention, session-based login, CSRF protection (`XSRF-TOKEN`), rate limiting, and protected user pages.
3. **5-Question Emotional Assessment (`/assessment.html`)**: Step-by-step single-question wizard with progress bar, Previous/Next validation, and a configurable Java scoring & conflict-aware classification algorithm (`HAPPY`, `NEUTRAL`, `STRESSED`, `LOW`).
4. **Emotional Results Dashboard (`/dashboard.html`)**: Personalized greeting, category summary, supportive guidance, selectable/persisted preferred activities, quick module links, and recent check-in history.
5. **Grok-Powered AI Companion (`/chat.html`)**:
   - Requests flow securely: `Browser Fetch -> Spring Boot /api/chat -> xAI Grok API`.
   - Configurable `GROK_API_KEY` and `GROK_MODEL` environment variables (never exposed to frontend).
   - Consent toggles for sharing latest assessment mood & saving chat sessions.
   - Dedicated backend `CrisisSafetyService` detecting imminent self-harm intent and returning emergency/helpline guidance.
   - Displays a clear configuration notice if `GROK_API_KEY` is missing rather than faking AI responses.
6. **Music Recommendations (`/music.html`)**: 5 mood categories with external Spotify & YouTube links and automatic mood matching from the latest assessment.
7. **Interactive Doodle Board (`/doodle.html`)**: Offline-capable HTML5 Canvas supporting mouse & touch pointers, color picker, pastel swatches, brush size, eraser, undo stack, clear canvas, and PNG download.
8. **Personal Journal (`/journal.html`)**: Private CRUD journal with writing prompts, chronological sorting, date-range filtering, and strict user ownership checks.
9. **Assessment History (`/history.html`)**: Chronological timeline, category filters, and detailed modal showing all 5 Q&A responses.
10. **Profile & Settings (`/profile.html`)**: Display name & email updates, password change, theme/music/AI-consent preferences, logout, and password-confirmed account deletion.

---

## Prerequisites

- **Java 17** or later (`java -version`)
- **Apache Maven 3.9+** (`mvn -version`)
- **MySQL 8.0+** (running locally or remotely)
- **xAI Grok API Key** (from [console.x.ai](https://console.x.ai/) for live AI chat)

---

## Database Setup (MySQL)

1. Start your MySQL server.
2. Run the schema script to create `psyra_db` and all 7 tables (`users`, `assessments`, `assessment_answers`, `journal_entries`, `user_preferences`, `chat_sessions`, `chat_messages`):

```bash
mysql -u root -p < database/schema.sql
```

*(Spring Boot JPA is also configured with `hibernate.ddl-auto=update` and `createDatabaseIfNotExist=true` in `DB_URL`, while `database/schema.sql` provides the full explicit SQL DDL with CHECK constraints and indexes.)*

---

## Configuration (Environment Variables)

Copy `.env.example` or set the following environment variables in your shell before running the application:

### Windows PowerShell

```powershell
$env:DB_URL="jdbc:mysql://localhost:3306/psyra_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_mysql_password"
$env:GROK_API_KEY="your_xai_grok_api_key"
$env:GROK_MODEL="grok-3-mini"
```

### Linux / macOS Bash

```bash
export DB_URL="jdbc:mysql://localhost:3306/psyra_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
export DB_USERNAME="root"
export DB_PASSWORD="your_mysql_password"
export GROK_API_KEY="your_xai_grok_api_key"
export GROK_MODEL="grok-3-mini"
```

---

## Running the Application

From the `backend` directory:

```bash
cd backend
mvn spring-boot:run
```

Then open **http://localhost:8080** in your browser.

To build an executable JAR:

```bash
cd backend
mvn clean package
java -jar target/psyra-backend-1.0.0.jar
```

---

## Running Automated Tests

The test suite uses an isolated in-memory H2 database configured in `MODE=MySQL` so tests can run cleanly anywhere without requiring a live MySQL server or live xAI API key:

```bash
cd backend
mvn test
```

---

## REST API Reference

| Group | Method & Endpoint | Description |
| :--- | :--- | :--- |
| **Auth** | `POST /api/auth/register` | Register a new user (BCrypt hash + session login) |
| | `POST /api/auth/login` | Authenticate user and create session |
| | `POST /api/auth/logout` | Invalidate session and clear SecurityContext |
| | `GET /api/auth/me` | Check authentication status and assessment state |
| | `GET /api/auth/csrf` | Retrieve CSRF token for Fetch API |
| **Assessment** | `GET /api/assessments/questions` | Fetch the 5 assessment questions and options |
| | `POST /api/assessments` | Submit 5 answers, score, classify, and persist |
| | `GET /api/assessments/history` | List user assessments (optional `?category=`) |
| | `GET /api/assessments/latest` | Retrieve user's most recent assessment |
| | `GET /api/assessments/{id}` | Retrieve full Q&A breakdown for one assessment |
| **Chat** | `GET /api/chat/status` | Check whether `GROK_API_KEY` is configured |
| | `POST /api/chat` | Send message via Spring Boot -> Crisis Guard -> Grok API |
| | `POST /api/chat/new-session` | Create a consent-based saved chat session |
| | `GET /api/chat/sessions` | List user's saved chat sessions |
| | `GET /api/chat/sessions/{id}/messages` | Fetch messages for a saved session |
| | `DELETE /api/chat/sessions/{id}` | Delete a saved chat session |
| **Journal** | `GET /api/journal/prompts` | Get friendly journaling prompts |
| | `GET /api/journal` | List user's entries (`?sort=desc\|asc&from=&to=`) |
| | `POST /api/journal` | Create a new private journal entry |
| | `PUT /api/journal/{id}` | Update an owned journal entry |
| | `DELETE /api/journal/{id}` | Delete an owned journal entry |
| **Music** | `GET /api/music/recommendations` | Mood-aware playlists with Spotify/YouTube links |
| **Profile** | `GET /api/profile` | View user profile and activity counts |
| | `PUT /api/profile` | Update display name and email |
| | `PUT /api/profile/password` | Change password with current password verification |
| | `DELETE /api/profile` | Delete account with password confirmation |
| **Preferences** | `GET /api/preferences` | Fetch theme, music, activities, and AI consent flags |
| | `PUT /api/preferences` | Update user preferences |
