# AI-Powered Hiring Intelligence Platform

A full-stack, AI-driven recruitment platform designed to automate resume screening, semantic candidate ranking, and hiring analytics. The system uses Large Language Models (LLMs) via OpenRouter and Vector Embeddings to match candidates with job requirements based on semantic similarity, moving beyond simple keyword matching.

## 🚀 Key Features

### For Recruiters
- **Job Management**: Create and manage job postings with specific weights for skills, experience, and education.
- **AI Screening**: Automatically rank applicants using semantic similarity between job descriptions and parsed resumes.
- **AI Explanations**: Get detailed, natural language explanations for why a candidate was ranked high or low, including identified "skill gaps".
- **Hiring Analytics**: Dashboard to track application trends, views, and recruitment pipeline efficiency.
- **Candidate Pipeline**: Move candidates through statuses (e.g., pending, shortlisted, rejected).

### For Applicants
- **Profile Management**: Upload resumes (PDF/DOCX) and manage professional details.
- **Automated Resume Parsing**: AI-powered extraction of skills, experience, and education from uploaded documents to auto-fill the profile.
- **Job Discovery**: Browse and apply for open positions.
- **Application Tracking**: Monitor the status of your applications in real time.

## 🛠️ Tech Stack

### Backend
- **Framework**: FastAPI (Python 3.10+)
- **Database & Auth**: Supabase (PostgreSQL + GoTrue JWT Authentication)
- **Storage**: Supabase Storage for storing resume files.
- **Rate Limiting**: SlowAPI

### AI / Machine Learning
- **Resume Parsing & Explainability**: OpenRouter LLM (`nvidia/nemotron-3-super-120b-a12b:free`) via the `openai` Python client.
- **Semantic Search**: Sentence-Transformers (`all-MiniLM-L6-v2`) running locally to generate vector embeddings.
- **Scoring Engine**: Custom weighted cosine similarity algorithm based on skills, experience, and education matching.

### Android Client
- **UI Framework**: Jetpack Compose
- **Architecture**: MVVM with Clean Architecture principles
- **Dependency Injection**: Hilt
- **Networking**: Retrofit + OkHttp
- **Data Persistence**: DataStore Preferences for secure session and token management
- **Navigation**: Jetpack Navigation Compose

## 📁 Repository Structure

```text
AI_Resume/
├── backend/            # FastAPI source code
│   ├── auth/           # Authentication logic & schemas
│   ├── jobs/           # Job management service & router
│   ├── resumes/        # Resume upload, PyMuPDF extraction
│   ├── screening/      # AI screening, embedding generation & matching
│   ├── llm/            # OpenRouter LLM integration for parsing/explaining
│   ├── analytics/      # Aggregation for recruiter dashboards
│   └── main.py         # App entry point
├── android/            # Native Android application
│   ├── app/src/main/   # Source code (Kotlin + Compose)
│   └── build.gradle    # Build configuration
└── supabase/           # Database schemas and migrations
```

## 🏁 Setup and Installation

### Prerequisites
- Python 3.10+
- Android Studio (Hedgehog or newer)
- Supabase Project (URL, anon key, and service role key)
- OpenRouter API Key

### 1. Backend Setup

1. **Navigate to the backend directory:**
   ```bash
   cd backend
   ```
2. **Create and activate a virtual environment:**
   ```bash
   python -m venv venv
   source venv/bin/activate  # On Windows use `venv\Scripts\activate`
   ```
3. **Install dependencies:**
   ```bash
   pip install -r requirements.txt
   ```
4. **Environment Variables:**
   Create a `.env` file in the `backend/` directory (use `.env.example` as a template):
   ```env
   SUPABASE_URL=your_supabase_url
   SUPABASE_SERVICE_KEY=your_supabase_service_key
   SUPABASE_STORAGE_BUCKET=resumes
   JWT_SECRET=your_jwt_secret_min_32_chars
   JWT_EXPIRE_DAYS=7
   OPENROUTER_API_KEY=your_openrouter_api_key
   OPENROUTER_MODEL=nvidia/nemotron-3-super-120b-a12b:free
   EMBEDDING_MODEL=all-MiniLM-L6-v2
   ALLOWED_ORIGINS=http://10.0.2.2:8000,http://localhost:3000,http://localhost:8000
   ```
5. **Run the FastAPI server:**
   ```bash
   uvicorn main:app --reload --host 0.0.0.0 --port 8000
   ```

### 2. Android Client Setup

1. Open the `android` folder in **Android Studio**.
2. **Configure the Base URL:**
   Update the `BASE_URL` in `app/build.gradle.kts` or your Network Module. 
   *(Note: Use `http://10.0.2.2:8000/api/v1/` to connect to the local FastAPI backend from the Android Emulator).*
3. **Build and Run:**
   Sync the Gradle project, then build and run the application on an emulator or a physical device.

## 🧠 AI Screening Pipeline

When an applicant applies for a job, the system executes a multi-step screening pipeline:

1. **Text Extraction**: Raw text is extracted from PDF/DOCX using `PyMuPDF` or `python-docx`.
2. **LLM Parsing**: OpenRouter structures the raw text into a standardized JSON format (Skills, Experience, Education).
3. **Embedding Generation**: Both the job description and the candidate's profile are converted into dense vector embeddings using `all-MiniLM-L6-v2`.
4. **Semantic Matching**: Cosine similarity is computed between the applicant's skills and the required job skills.
5. **Heuristic Verification**: Experience level and educational requirements are cross-referenced programmatically.
6. **Score Aggregation**: A final weighted score is calculated based on predefined weights set by the recruiter.
7. **Explainability**: The LLM generates a human-readable justification of the score and highlights specific "skill gaps".
8. **Persistence**: The final score and explanation are saved to Supabase, making it instantly available on the recruiter's dashboard.

## 📄 License
This project is for demonstration purposes. All rights reserved.
