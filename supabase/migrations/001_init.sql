-- ============================================================
-- AI-Powered Hiring Intelligence Platform
-- Database Migration: 001_init.sql
-- Creates all tables, indexes, and constraints
-- ============================================================

-- Enable pgcrypto for gen_random_uuid()
CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- ─────────────────────────────────────────────────────────────
-- Table: users
-- ─────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS users (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name          TEXT NOT NULL,
    email         TEXT UNIQUE NOT NULL,
    password_hash TEXT NOT NULL,
    role          TEXT NOT NULL CHECK (role IN ('Recruiter', 'Applicant')),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_users_email ON users (email);
CREATE INDEX IF NOT EXISTS idx_users_role ON users (role);

-- ─────────────────────────────────────────────────────────────
-- Table: jobs
-- ─────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS jobs (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    recruiter_id    UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title           TEXT NOT NULL,
    description     TEXT NOT NULL,
    required_skills JSONB NOT NULL,
    min_experience  INTEGER NOT NULL,
    required_degree TEXT NOT NULL,
    w_skill         FLOAT NOT NULL DEFAULT 0.5,
    w_experience    FLOAT NOT NULL DEFAULT 0.3,
    w_education     FLOAT NOT NULL DEFAULT 0.2,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_jobs_recruiter ON jobs (recruiter_id);
CREATE INDEX IF NOT EXISTS idx_jobs_created ON jobs (created_at DESC);

-- ─────────────────────────────────────────────────────────────
-- Table: resumes
-- ─────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS resumes (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id        UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    file_url       TEXT NOT NULL,
    raw_text       TEXT,
    parsed_profile JSONB NOT NULL,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_resumes_user ON resumes (user_id);
CREATE INDEX IF NOT EXISTS idx_resumes_created ON resumes (user_id, created_at DESC);

-- ─────────────────────────────────────────────────────────────
-- Table: job_applications
-- ─────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS job_applications (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    job_id     UUID NOT NULL REFERENCES jobs(id) ON DELETE CASCADE,
    resume_id  UUID NOT NULL REFERENCES resumes(id) ON DELETE CASCADE,
    status     TEXT NOT NULL DEFAULT 'applied'
               CHECK (status IN ('applied', 'screened', 'shortlisted', 'rejected')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (job_id, resume_id)
);

CREATE INDEX IF NOT EXISTS idx_applications_job ON job_applications (job_id);
CREATE INDEX IF NOT EXISTS idx_applications_resume ON job_applications (resume_id);
CREATE INDEX IF NOT EXISTS idx_applications_status ON job_applications (status);

-- ─────────────────────────────────────────────────────────────
-- Table: embeddings
-- ─────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS embeddings (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_type TEXT NOT NULL CHECK (owner_type IN ('job', 'resume')),
    owner_id   UUID NOT NULL,
    vector     JSONB NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_embeddings_owner ON embeddings (owner_type, owner_id);

-- ─────────────────────────────────────────────────────────────
-- Table: screening_results
-- ─────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS screening_results (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    job_application_id UUID NOT NULL REFERENCES job_applications(id) ON DELETE CASCADE,
    skill_fit_score    FLOAT NOT NULL,
    experience_score   FLOAT NOT NULL,
    education_score    FLOAT NOT NULL,
    final_score        FLOAT NOT NULL,
    explanation_text   TEXT NOT NULL,
    skill_gap_text     TEXT NOT NULL,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (job_application_id)
);

CREATE INDEX IF NOT EXISTS idx_screening_application ON screening_results (job_application_id);
CREATE INDEX IF NOT EXISTS idx_screening_score ON screening_results (final_score DESC);
