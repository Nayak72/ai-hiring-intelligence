# 🧠 HireIQ — AI-Powered Recruitment & Resume Screening Platform

> An end-to-end intelligent hiring platform that eliminates manual resume sifting. Upload a resume, and a multi-stage AI pipeline instantly parses, embeds, scores, ranks, and explains every candidate — so recruiters can focus on people, not paperwork.

---

## Table of Contents

- [Overview](#overview)
- [Key Features](#key-features)
- [System Architecture](#system-architecture)
- [AI Screening Pipeline — Deep Dive](#ai-screening-pipeline--deep-dive)
- [Tech Stack](#tech-stack)
- [Repository Structure](#repository-structure)
- [Setup & Installation](#setup--installation)
- [Environment Variables](#environment-variables)
- [API Reference](#api-reference)
- [Database Schema](#database-schema)
- [License](#license)

---

## Overview

HireIQ is a full-stack recruitment platform built around a **10-step AI screening pipeline**. When a candidate applies for a job, their resume is automatically extracted, parsed by a Large Language Model into structured data, converted into dense vector embeddings, and scored across three dimensions — **skill fit**, **experience**, and **education** — using a recruiter-defined weighting system. The final output is a ranked candidate list with human-readable AI explanations and identified skill gaps, all available in real time on the recruiter's dashboard.

The platform ships with a **native Android application** (Jetpack Compose) and a **FastAPI backend**, backed by **Supabase** for database, authentication, and file storage.

---

## Key Features

### For Recruiters

| Feature | Description |
|---|---|
| **Job Management** | Create job postings with custom skill/experience/education weights that control how the AI scores candidates |
| **One-Click AI Screening** | Trigger batch screening across all applicants for a job with a single API call |
| **Ranked Candidate Pipeline** | Candidates are ranked by final score (highest first); unscreened candidates appear at the bottom |
| **AI Explanations** | Each candidate receives a 3–5 sentence plain-language justification of their score from the LLM |
| **Skill Gap Analysis** | The LLM identifies exactly which required skills or qualifications the candidate is missing |
| **Status Management** | Move candidates through `applied → screened → shortlisted / rejected` |
| **Hiring Analytics** | Dashboard tracking application volume, pipeline velocity, and screening trends |

### For Applicants

| Feature | Description |
|---|---|
| **Resume Upload** | Upload PDF or DOCX resumes (up to 10 MB) |
| **Automatic Profile Parsing** | AI extracts skills, work history, and education from the raw resume and auto-fills the profile |
| **Job Discovery** | Browse open positions and apply directly from the Android app |
| **Application Tracking** | Live status updates: `applied → screened → shortlisted / rejected` |

---

## System Architecture

The platform is split into three independent layers that communicate over HTTPS.

```
┌─────────────────────────────────────────────────────────────────┐
│                        Android Client                           │
│         Jetpack Compose · MVVM · Hilt · Retrofit               │
└───────────────────────────┬─────────────────────────────────────┘
                            │ REST API (JSON)
                            ▼
┌─────────────────────────────────────────────────────────────────┐
│                      FastAPI Backend                            │
│  ┌──────────┐ ┌──────────┐ ┌──────────┐ ┌──────────────────┐  │
│  │   auth   │ │   jobs   │ │ resumes  │ │    screening     │  │
│  └──────────┘ └──────────┘ └──────────┘ └────────┬─────────┘  │
│                                                   │             │
│           ┌───────────────────────────────────────┤             │
│           ▼                                       ▼             │
│  ┌──────────────────┐                 ┌───────────────────────┐ │
│  │  llm/ (OpenRouter│                 │ screening/embeddings  │ │
│  │  Nemotron-120B)  │                 │ (SentenceTransformers)│ │
│  └──────────────────┘                 └───────────────────────┘ │
└───────────────────────┬─────────────────────────────────────────┘
                        │ Supabase SDK
                        ▼
┌─────────────────────────────────────────────────────────────────┐
│                         Supabase                                │
│   PostgreSQL · GoTrue Auth · Storage (PDF/DOCX files)          │
└─────────────────────────────────────────────────────────────────┘
```

---

## AI Screening Pipeline — Deep Dive

This is the core intelligence of the platform. When a recruiter triggers screening for a job, every applicant with status `applied` is passed through the following 10-step pipeline sequentially.

### Pipeline Flow Diagram

```mermaid
flowchart TD
    A([🧑‍💼 Recruiter Triggers Screening]) --> B

    subgraph INPUT ["📥 Input Gathering"]
        B[Fetch Resume Record\nfrom Supabase] --> C
        C{parsed_profile\nalready exists?}
        C -- Yes --> D[Use Cached\nParsed Profile]
        C -- No --> E[Extract Raw Text\nPyMuPDF / python-docx]
        E --> F[LLM Parse via OpenRouter\nNemotron-120B]
        F --> G[Structured JSON Profile\nskills · experiences · education]
        D --> G
    end

    subgraph EMBED ["🔢 Embedding & Similarity"]
        G --> H[Build Candidate Text\nskills + responsibilities]
        H --> I{Embedding\ncached in DB?}
        I -- Yes --> J[Load Cached Vector]
        I -- No --> K[Generate Embedding\nall-MiniLM-L6-v2]
        K --> L[Store Vector\nin Supabase]
        L --> J

        M[Build Job Description Text] --> N{Job Embedding\ncached?}
        N -- Yes --> O[Load Cached Job Vector]
        N -- No --> P[Generate Job Embedding\nall-MiniLM-L6-v2]
        P --> Q[Store Job Vector]
        Q --> O

        J --> R[Cosine Similarity\nCandidate ↔ Job]
        O --> R
        R --> S[🎯 Skill Fit Score\n0.0 – 1.0]
    end

    subgraph SCORE ["📊 Scoring Engine"]
        G --> T[Extract Experience Years\nfrom parsed_profile]
        T --> U[Experience Score\ncandidate_years / min_required\nclamped to 1.0]

        G --> V[Identify Highest Degree\nfrom education list]
        V --> W[Education Score\ndegree_level / required_level\nclamped to 1.0]

        S --> X
        U --> X
        W --> X
        X["⚖️ Weighted Final Score\nw_skill × skill_fit\n+ w_experience × exp\n+ w_education × edu"]
    end

    subgraph EXPLAIN ["💬 LLM Explainability"]
        X --> Y[Send Scores + Profile\nto OpenRouter LLM]
        Y --> Z[LLM Returns JSON\nexplanation + skill_gaps list]
        Z --> AA[Format Skill Gaps\nas Bulleted Text]
    end

    subgraph PERSIST ["💾 Persistence & Status"]
        X --> AB
        AA --> AB
        AB{screening_result\nalready exists?}
        AB -- Yes --> AC[UPDATE screening_results\nall scores + texts]
        AB -- No --> AD[INSERT into\nscreening_results]
        AC --> AE[Update job_applications\nstatus = screened]
        AD --> AE
    end

    AE --> AF([✅ Recruiter Dashboard\nRanked Candidates + Explanations])

    style INPUT fill:#1e3a5f,color:#fff,stroke:#4a9eff
    style EMBED fill:#1a3d2b,color:#fff,stroke:#4ade80
    style SCORE fill:#3d1f00,color:#fff,stroke:#fb923c
    style EXPLAIN fill:#2d1b4e,color:#fff,stroke:#c084fc
    style PERSIST fill:#1f2937,color:#fff,stroke:#94a3b8
```

### Step-by-Step Explanation

**Step 1 — Resume Fetch**
The service fetches the applicant's resume record from the `resumes` table in Supabase. If a `parsed_profile` JSON already exists (from a prior upload), it is reused directly — skipping the expensive LLM parse call.

**Step 2 — Text Extraction**
If no parsed profile exists, the raw resume file (stored in Supabase Storage) is downloaded and its text is extracted:
- **PDF** → `PyMuPDF` (`fitz`) page-by-page text extraction
- **DOCX** → `python-docx` paragraph-level text extraction

**Step 3 — LLM Resume Parsing**
The extracted text (capped at 8,000 characters) is sent to `nvidia/nemotron-3-super-120b-a12b` via the OpenRouter API. The LLM is given a strict system prompt requiring it to return **only** valid JSON with this exact schema:

```json
{
  "skills": ["Python", "FastAPI", "PostgreSQL"],
  "experiences": [
    {
      "company": "Acme Corp",
      "title": "Backend Engineer",
      "start_date": "2021-06",
      "end_date": "present",
      "responsibilities": "Built REST APIs and managed CI/CD pipelines."
    }
  ],
  "education": [
    {
      "degree": "B.Tech Computer Science",
      "institute": "IIT Bombay",
      "start_year": 2017,
      "end_year": 2021
    }
  ],
  "summary": "Experienced backend engineer...",
  "total_experience_years": 3.5
}
```

If the first LLM call returns malformed JSON, the service automatically retries once with an amended prompt before raising an error.

**Step 4 — Embedding Generation (with Caching)**
The candidate's skills list and job responsibilities are concatenated into a single text blob and passed to `sentence-transformers/all-MiniLM-L6-v2` running locally. This model converts the text into a **384-dimensional dense vector**. Embeddings are cached in the `embeddings` table keyed by `(owner_type, owner_id)` — so a candidate's embedding is only computed once, even across multiple job applications.

**Step 5 — Skill Fit Score (Cosine Similarity)**
The candidate's embedding vector is compared against the job description's embedding vector using **cosine similarity**, clamped to `[0.0, 1.0]`. A score of `1.0` means the candidate's skills are semantically identical to the job requirements; `0.0` means no semantic overlap at all. This goes far beyond keyword matching — a candidate listing "PyTorch" will match a job requiring "deep learning frameworks" even without exact word overlap.

**Step 6 — Experience Score (Heuristic)**
A simple ratio is computed:

```
experience_score = min(candidate_years / min_required_years, 1.0)
```

If the job has no minimum experience (`min_experience ≤ 0`), the score defaults to `1.0`. If the candidate has zero years of experience, the score is `0.0`.

**Step 7 — Education Score (Degree Ladder)**
Degrees are mapped to a numeric ladder (0–5):

| Level | Degrees |
|---|---|
| 0 | None |
| 1 | High School |
| 2 | Associate's |
| 3 | Bachelor's / B.Tech / B.E. / B.Sc |
| 4 | Master's / M.Tech / MBA / M.Sc |
| 5 | PhD / Doctorate |

The candidate's highest identified degree is compared to the job's `required_degree`:
```
education_score = min(candidate_level / required_level, 1.0)
```

**Step 8 — Weighted Final Score**
The recruiter defines three weights when creating a job posting (`w_skill`, `w_experience`, `w_education`). The final score is a weighted sum:

```
final_score = (w_skill × skill_fit) + (w_experience × experience) + (w_education × education)
```

This lets a recruiter heavily weight skills for a senior IC role but lean toward education for a graduate scheme.

**Step 9 — LLM Explainability**
All scores plus the candidate's profile and job details are sent back to the LLM with a new prompt, asking for:
1. A **3–5 sentence plain-English explanation** of why the candidate received this score
2. A **list of specific skill gaps** — skills or qualifications the candidate is missing

The skill gaps list is formatted as a bulleted string for display in the Android app.

**Step 10 — Persistence**
The final scores and LLM text are upserted into `screening_results` (update if a prior screening exists, insert otherwise). The application's status is then set to `screened` in `job_applications`. The recruiter's dashboard immediately reflects the new ranked order.

---

## Tech Stack

### Backend

| Component | Technology |
|---|---|
| Framework | FastAPI (Python 3.10+) |
| Database | Supabase (PostgreSQL) |
| Authentication | Supabase GoTrue (JWT, HS256) |
| File Storage | Supabase Storage |
| Rate Limiting | SlowAPI |
| PDF Parsing | PyMuPDF (`fitz`) |
| DOCX Parsing | python-docx |
| LLM Inference | OpenRouter → `nvidia/nemotron-3-super-120b-a12b:free` |
| Semantic Embeddings | `sentence-transformers/all-MiniLM-L6-v2` (local) |
| Embedding Similarity | NumPy (cosine similarity) |

### Android Client

| Component | Technology |
|---|---|
| UI | Jetpack Compose |
| Architecture | MVVM + Clean Architecture |
| Dependency Injection | Hilt |
| Networking | Retrofit + OkHttp |
| Session Management | DataStore Preferences |
| Navigation | Jetpack Navigation Compose |

---

## Repository Structure

```
ai-hiring-intelligence/
├── backend/
│   ├── auth/               # JWT auth: register, login, token refresh
│   ├── jobs/               # Job CRUD: create, list, update, delete
│   ├── resumes/            # Resume upload, text extraction, LLM parsing
│   ├── screening/
│   │   ├── service.py      # 10-step pipeline orchestration
│   │   ├── scoring.py      # Experience, education & final score formulas
│   │   ├── embeddings.py   # SentenceTransformer wrapper + cosine similarity + cache
│   │   └── router.py       # POST /screen, GET /candidates
│   ├── llm/
│   │   ├── parser.py       # OpenRouter resume → structured JSON
│   │   └── explainer.py    # OpenRouter scores → explanation + skill gaps
│   ├── analytics/          # Aggregated metrics for recruiter dashboard
│   ├── config.py           # Pydantic settings (loads .env)
│   ├── database.py         # Supabase client singleton
│   ├── main.py             # FastAPI app entry point + embedding model load
│   └── requirements.txt
│
├── android/
│   └── app/src/main/java/com/hiringintelligence/app/
│       ├── auth/           # Login & Register screens + ViewModel
│       ├── applicant/      # Job browse, apply, resume upload, my applications
│       ├── recruiter/      # Job management, candidate pipeline, analytics
│       ├── shared/         # ProfileScreen, ScoreGauge, SkillChip, StatusBadge
│       ├── core/
│       │   ├── models/     # Application, Job, Resume, ScreeningResult, User
│       │   └── network/    # Retrofit ApiService + AuthInterceptor
│       └── navigation/     # NavGraph + Routes
│
└── supabase/
    ├── migrations/001_init.sql     # Full schema: users, jobs, resumes, applications, results
    └── storage-policies.sql        # RLS policies for resume file access
```

---

## Setup & Installation

### Prerequisites

- Python 3.10+
- Android Studio (Hedgehog 2023.1.1 or newer)
- A Supabase project (free tier is fine)
- An [OpenRouter](https://openrouter.ai) account and API key

---

### 1. Supabase Setup

1. Create a new project at [supabase.com](https://supabase.com).
2. Navigate to the **SQL Editor** and run the migration:
   ```sql
   -- Run the full contents of:
   supabase/migrations/001_init.sql
   supabase/storage-policies.sql
   ```
3. In **Storage**, create a bucket named `resumes`.
4. Note your **Project URL**, **anon key**, and **service role key** from _Project Settings → API_.

---

### 2. Backend Setup

```bash
# 1. Navigate to the backend
cd backend

# 2. Create and activate virtual environment
python -m venv venv
source venv/bin/activate        # Windows: venv\Scripts\activate

# 3. Install dependencies
pip install -r requirements.txt

# 4. Create the environment file
cp .env.example .env
# Edit .env with your credentials (see Environment Variables below)

# 5. Start the server
uvicorn main:app --reload --host 0.0.0.0 --port 8000
```

The API will be available at `http://localhost:8000`. Interactive docs are at `http://localhost:8000/docs`.

> **Note:** On first startup, `main.py` loads the `all-MiniLM-L6-v2` model from Hugging Face. This may take 30–60 seconds and requires an internet connection the first time (the model is then cached locally).

---

### 3. Android Client Setup

1. Open the `android/` folder in **Android Studio**.
2. In `app/build.gradle.kts`, update the `BASE_URL` to point to your backend:
   ```kotlin
   // For Android Emulator connecting to local backend:
   buildConfigField("String", "BASE_URL", "\"http://10.0.2.2:8000/api/v1/\"")

   // For physical device on the same network:
   buildConfigField("String", "BASE_URL", "\"http://<YOUR_LOCAL_IP>:8000/api/v1/\"")
   ```
3. Click **Sync Project with Gradle Files**, then **Run** on your emulator or device.

---

## Environment Variables

Create a `.env` file in the `backend/` directory:

```env
# Supabase
SUPABASE_URL=https://your-project-id.supabase.co
SUPABASE_SERVICE_KEY=your-supabase-service-role-key
SUPABASE_STORAGE_BUCKET=resumes

# JWT (must be at least 32 characters)
JWT_SECRET=your-super-secret-jwt-key-at-least-32-chars
JWT_EXPIRE_DAYS=7

# OpenRouter LLM
OPENROUTER_API_KEY=sk-or-v1-your-openrouter-key
OPENROUTER_MODEL=nvidia/nemotron-3-super-120b-a12b:free

# Local Embedding Model (downloaded from HuggingFace on first run)
EMBEDDING_MODEL=all-MiniLM-L6-v2

# CORS (comma-separated list of allowed origins)
ALLOWED_ORIGINS=http://10.0.2.2:8000,http://localhost:3000,http://localhost:8000
```

---

## API Reference

All endpoints are prefixed with `/api/v1`. Protected endpoints require `Authorization: Bearer <jwt_token>`.

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| `POST` | `/auth/register` | ❌ | Register a new user (role: `applicant` or `recruiter`) |
| `POST` | `/auth/login` | ❌ | Login and receive a JWT token |
| `GET` | `/auth/me` | ✅ | Get current authenticated user |
| `GET` | `/jobs` | ✅ | List all open job postings |
| `POST` | `/jobs` | ✅ Recruiter | Create a new job posting |
| `GET` | `/jobs/{id}` | ✅ | Get a specific job |
| `PUT` | `/jobs/{id}` | ✅ Recruiter | Update a job posting |
| `DELETE` | `/jobs/{id}` | ✅ Recruiter | Delete a job posting |
| `POST` | `/resumes/upload` | ✅ Applicant | Upload a PDF/DOCX resume (triggers LLM parse) |
| `GET` | `/resumes/me` | ✅ Applicant | Get the current user's resume and parsed profile |
| `POST` | `/applications/{job_id}/apply` | ✅ Applicant | Apply for a job |
| `GET` | `/applications/me` | ✅ Applicant | List all of the current user's applications |
| `POST` | `/screening/{job_id}/run` | ✅ Recruiter | **Trigger AI screening** for all applicants on a job |
| `GET` | `/screening/{job_id}/candidates` | ✅ Recruiter | Get ranked candidates + scores + explanations |
| `PATCH` | `/screening/{job_id}/applications/{app_id}/status` | ✅ Recruiter | Move candidate to `shortlisted` or `rejected` |
| `GET` | `/analytics/summary` | ✅ Recruiter | Get aggregated hiring analytics |

---

## Database Schema

The core tables in Supabase (PostgreSQL):

```
users               → id, name, email, role (applicant | recruiter), created_at

jobs                → id, recruiter_id, title, description, required_skills[],
                      min_experience, required_degree,
                      w_skill, w_experience, w_education,   ← recruiter-defined weights
                      status (open | closed), created_at

resumes             → id, user_id, file_url, raw_text, parsed_profile (jsonb), created_at

job_applications    → id, job_id, resume_id, applicant_id,
                      status (applied | screened | shortlisted | rejected), created_at

screening_results   → id, job_application_id,
                      skill_fit_score, experience_score, education_score, final_score,
                      explanation_text, skill_gap_text, created_at

embeddings          → id, owner_type (job | resume), owner_id, vector (float[]), created_at
```

---

## License

This project is for demonstration purposes. All rights reserved.
