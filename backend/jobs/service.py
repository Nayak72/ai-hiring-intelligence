"""
Jobs service — CRUD operations, weight validation, and embedding generation trigger.
"""

from fastapi import HTTPException, status
from database import supabase
from jobs.schemas import CreateJobRequest
from typing import Optional


def validate_weights(w_skill: float, w_experience: float, w_education: float) -> None:
    """Validate that scoring weights sum to 1.0 (±0.001 tolerance)."""
    total = w_skill + w_experience + w_education
    if abs(total - 1.0) > 0.001:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail=f"Scoring weights must sum to 1.0 (got {total:.4f})",
        )


def build_job_text(title: str, description: str, required_skills: list) -> str:
    """Build a combined text string for embedding generation."""
    skills_text = " ".join(required_skills) if required_skills else ""
    return f"{title} {description} {skills_text}"


def create_job(recruiter_id: str, body: CreateJobRequest) -> dict:
    """Create a new job posting and trigger embedding generation."""
    validate_weights(body.w_skill, body.w_experience, body.w_education)

    result = supabase.table("jobs").insert({
        "recruiter_id": recruiter_id,
        "title": body.title,
        "description": body.description,
        "required_skills": body.required_skills,
        "min_experience": body.min_experience,
        "required_degree": body.required_degree,
        "w_skill": body.w_skill,
        "w_experience": body.w_experience,
        "w_education": body.w_education,
    }).execute()

    if not result.data:
        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail="Failed to create job",
        )

    job = result.data[0]

    # Generate and store embedding for the job
    _generate_job_embedding(job)

    return job


def get_all_jobs() -> list:
    """Get all jobs, most recent first. Excludes weight fields."""
    result = (
        supabase.table("jobs")
        .select("id, recruiter_id, title, description, required_skills, min_experience, required_degree, created_at")
        .order("created_at", desc=True)
        .execute()
    )
    return result.data or []


def get_job_by_id(job_id: str) -> Optional[dict]:
    """Get a single job by ID. Returns full record (caller decides field filtering)."""
    result = supabase.table("jobs").select("*").eq("id", job_id).execute()
    if not result.data:
        return None
    return result.data[0]


def get_job_public(job_id: str) -> Optional[dict]:
    """Get a single job by ID — public view without weights."""
    result = (
        supabase.table("jobs")
        .select("id, recruiter_id, title, description, required_skills, min_experience, required_degree, created_at")
        .eq("id", job_id)
        .execute()
    )
    if not result.data:
        return None
    return result.data[0]


def update_job(job_id: str, recruiter_id: str, body: CreateJobRequest) -> dict:
    """Update an existing job. Re-generates embedding if content changed."""
    # Check ownership
    existing = get_job_by_id(job_id)
    if not existing:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Job not found")
    if existing["recruiter_id"] != recruiter_id:
        raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail="Not your job")

    validate_weights(body.w_skill, body.w_experience, body.w_education)

    update_data = {
        "title": body.title,
        "description": body.description,
        "required_skills": body.required_skills,
        "min_experience": body.min_experience,
        "required_degree": body.required_degree,
        "w_skill": body.w_skill,
        "w_experience": body.w_experience,
        "w_education": body.w_education,
    }

    result = supabase.table("jobs").update(update_data).eq("id", job_id).execute()
    if not result.data:
        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail="Failed to update job",
        )

    job = result.data[0]

    # Re-generate embedding if content changed
    content_changed = (
        existing["title"] != body.title
        or existing["description"] != body.description
        or existing["required_skills"] != body.required_skills
    )
    if content_changed:
        # Delete old embedding
        supabase.table("embeddings").delete().eq("owner_type", "job").eq("owner_id", job_id).execute()
        _generate_job_embedding(job)

    return job


def delete_job(job_id: str, recruiter_id: str) -> None:
    """Delete a job. Only the owner can delete."""
    existing = get_job_by_id(job_id)
    if not existing:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Job not found")
    if existing["recruiter_id"] != recruiter_id:
        raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail="Not your job")

    supabase.table("jobs").delete().eq("id", job_id).execute()


def _generate_job_embedding(job: dict) -> None:
    """Generate and store an embedding vector for a job posting."""
    from screening.embeddings import embed, store_embedding

    job_text = build_job_text(job["title"], job["description"], job["required_skills"])
    vector = embed(job_text)
    store_embedding("job", job["id"], vector)
