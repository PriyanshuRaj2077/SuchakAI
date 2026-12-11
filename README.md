# SuchakAI (सूचक AI) — AI-Powered Citizen Scheme Discovery Portal

[![Next.js](https://img.shields.io/badge/Next.js-16-black?logo=next.js)](https://nextjs.org/)
[![Java](https://img.shields.io/badge/Java-21-007396?logo=openjdk)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.4-6db33f?logo=springboot)](https://spring.dev/)
[![Tailwind CSS](https://img.shields.io/badge/Tailwind_CSS-4-38bdf8?logo=tailwindcss)](https://tailwindcss.com/)
[![Supabase](https://img.shields.io/badge/Supabase-PostgreSQL-3ecf8e?logo=supabase)](https://supabase.com/)
[![Google Gemini](https://img.shields.io/badge/Google_Gemini-API-4285f4?logo=google)](https://ai.google.dev/)

> **"Don't make citizens search through hundreds of government schemes. SuchakAI automatically finds the schemes relevant to you, explains why you may qualify, and tells you what to do next."**

Built with **Next.js 16 (App Router)**, a **Java 21 Spring Boot 3.4 REST API** (`backend/`), **Google Gemini API**, **Supabase (PostgreSQL with RLS & FTS)**, and **Tailwind CSS**.

---

## Table of Contents

- [Key Innovations & USPs](#key-innovations--usps)
- [Quickstart & Running Locally](#quickstart--running-locally)
- [Environment Variables](#environment-variables)
- [Database Migrations](#database-migrations-supabase-postgresql)
- [Project Structure](#project-structure)
- [Tech Stack](#tech-stack)
- [Repository](#repository)

---

## Key Innovations & USPs

1. **Deterministic Matching First, Gemini Reasoning Second:**
   - Core filtering executes via a **6-factor weighted ranking engine** (State 25%, Category 20%, Occupation 20%, Income 15%, Age/Gender 10%, Freshness/Interest 10%).
   - Gemini is invoked to parse complex eligibility rules, generate plain-language explanations with checkmarks, and flag verification caveats—with an instant deterministic rule-based fallback when offline or unconfigured.
2. **Sub-Second Dashboard Loading & Response Caching:**
   - Deadlines, income caps, benefits, and official portals are strictly grounded in structured verified data across 130+ Central & State government schemes.
   - 24-hour explanation caching (`public.explanation_cache`) and 10-minute in-memory scheme caching preserve API quota and latency.
3. **Editorial Design System (`DESIGN.md`):**
   - Sage-tinted canvas (`#e8ebe6`), pure white `24px`-rounded cards (`#ffffff`), near-black ink (`#0e0f0c`), and high-contrast `#9fe870` CTAs.

---

## Quickstart & Running Locally

### 1. Frontend (Next.js)

```bash
git clone https://github.com/PriyanshuRaj2077/SuchakAI.git
cd SuchakAI
npm install
npm run dev
```

Open [http://localhost:3000](http://localhost:3000) in your browser.

### 2. Backend (Java 21 Spring Boot REST API)

```bash
cd backend
mvn spring-boot:run
```

Run backend tests:

```bash
cd backend
mvn test
```

---

## Environment Variables

### Frontend (`.env.local`)

```env
# Optional — falls back to same-origin /api/* routes when unset
NEXT_PUBLIC_API_URL=http://localhost:8080

# Optional — enables Supabase Auth & profile sync
NEXT_PUBLIC_SUPABASE_URL=https://your-project.supabase.co
NEXT_PUBLIC_SUPABASE_ANON_KEY=your_supabase_anon_key

# Used only when falling back to Next.js API routes
GEMINI_API_KEY=your_google_gemini_api_key_here
```

### Spring Boot Backend (`backend/.env.example`)

- `PORT` (default `8080`)
- `SUPABASE_DB_URL` (Supabase Session Pooler port `5432` with `?sslmode=require`)
- `SUPABASE_DB_USERNAME`
- `SUPABASE_DB_PASSWORD`
- `GEMINI_API_KEY` (optional; deterministic fallback active when omitted)
- `ALLOWED_ORIGINS` (comma-separated, e.g. `http://localhost:3000,https://suchakai.vercel.app`)

---

## Database Migrations (Supabase PostgreSQL)

Apply `supabase/migrations/001_initial_schema.sql` and `supabase/migrations/002_seed_schemes.sql` in your Supabase SQL Editor to create `profiles`, `schemes`, `saved_schemes`, and `explanation_cache` with Row Level Security (RLS) and GIN full-text search indexes.

---

## Project Structure

```
├── app/                               # Next.js App Router pages & legacy API routes
│   ├── auth/page.tsx                  # Google OAuth & Guest Demo Access
│   ├── dashboard/page.tsx             # Personalized citizen discovery dashboard
│   ├── onboarding/page.tsx            # 3-step profile onboarding flow
│   ├── search/page.tsx                # Catalog exploration & filtering
│   ├── scheme/[id]/page.tsx           # Full scheme detail page
│   └── api/                           # Auth callback & fallback route handlers
├── backend/                           # Java 21 Spring Boot 3.4 REST API
│   ├── pom.xml
│   └── src/main/java/com/suchakai/backend/
│       ├── client/GeminiClient.java
│       ├── config/CorsConfig.java
│       ├── controller/
│       ├── dto/
│       ├── entity/
│       ├── filter/RateLimitFilter.java
│       ├── repository/
│       └── service/
├── components/                        # Navbar, SchemeCard, AIEligibilityModal, ChatbotWidget
├── lib/                               # Types, deterministic matching engine, API config, 130 schemes
├── supabase/migrations/               # PostgreSQL schema, RLS policies & 130-scheme seed SQL
├── DESIGN.md                          # Design tokens & component specification
└── middleware.ts                      # Dashboard auth/guest guard & Supabase session refresh
```

---

## Tech Stack

| Layer | Technology |
|---|---|
| Frontend | Next.js 16 (App Router), React 19, TypeScript, Tailwind CSS 4 |
| Backend API | Java 21, Spring Boot 3.4, Spring Data JPA, Bucket4j |
| Database & Auth | Supabase PostgreSQL (RLS, FTS), Google OAuth |
| AI | Google Gemini REST API (`gemini-2.0-flash` / `gemini-1.5-flash`) |

---

## Repository

- **GitHub:** `https://github.com/PriyanshuRaj2077/SuchakAI`
