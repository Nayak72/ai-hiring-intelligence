"""
Applications service — create applications, check duplicates, query by user.
"""

from fastapi import HTTPException, status
from database import supabase


def apply_to_job(job_id: str, user_id: str) -> dict:
    """Apply to a job using the user's most recent resume."""
    # Check job exists
    job_result = supabase.table("jobs").select("id").eq("id", job_id).execute()
    if not job_result.data:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Job not found")

    # Get user's latest resume
    resume_result = (
        supabase.table("resumes")
        .select("id")
        .eq("user_id", user_id)
        .order("created_at", desc=True)
        .limit(1)
        .execute()
    )
    if not resume_result.data:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="No resume found. Please upload your resume first.",
        )

    resume_id = resume_result.data[0]["id"]

    # Check for duplicate application
    existing = (
        supabase.table("job_applications")
        .select("id")
        .eq("job_id", job_id)
        .eq("resume_id", resume_id)
        .execute()
    )
    if existing.data:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail="You have already applied to this job.",
        )

    # Create application
    result = supabase.table("job_applications").insert({
        "job_id": job_id,
        "resume_id": resume_id,
        "status": "applied",
    }).execute()

    if not result.data:
        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail="Failed to create application",
        )

    return result.data[0]


def get_my_application_for_job(job_id: str, user_id: str) -> dict | None:
    """Get the current user's application for a specific job, with screening results."""
    # Get user's resume IDs
    resumes = supabase.table("resumes").select("id").eq("user_id", user_id).execute()
    if not resumes.data:
        return None

    resume_ids = [r["id"] for r in resumes.data]

    # Find application for this job with any of the user's resumes
    for resume_id in resume_ids:
        app_result = (
            supabase.table("job_applications")
            .select("*")
            .eq("job_id", job_id)
            .eq("resume_id", resume_id)
            .execute()
        )
        if app_result.data:
            application = app_result.data[0]

            # Fetch screening results if available
            screening = (
                supabase.table("screening_results")
                .select("*")
                .eq("job_application_id", application["id"])
                .execute()
            )
            application["screening_result"] = screening.data[0] if screening.data else None
            return application

    return None


def get_all_my_applications(user_id: str) -> list:
    """Get all applications for the current user with job titles and screening results."""
    # Get all user's resume IDs
    resumes = supabase.table("resumes").select("id").eq("user_id", user_id).execute()
    if not resumes.data:
        return []

    resume_ids = [r["id"] for r in resumes.data]

    applications = []
    for resume_id in resume_ids:
        app_result = (
            supabase.table("job_applications")
            .select("*")
            .eq("resume_id", resume_id)
            .order("created_at", desc=True)
            .execute()
        )
        if app_result.data:
            applications.extend(app_result.data)

    # Enrich with job titles and screening results
    enriched = []
    for app in applications:
        # Get job title
        job_result = supabase.table("jobs").select("title").eq("id", app["job_id"]).execute()
        job_title = job_result.data[0]["title"] if job_result.data else "Unknown Job"

        # Get screening result
        screening = (
            supabase.table("screening_results")
            .select("final_score, explanation_text, skill_gap_text")
            .eq("job_application_id", app["id"])
            .execute()
        )
        screening_data = screening.data[0] if screening.data else None

        enriched.append({
            "id": app["id"],
            "job_id": app["job_id"],
            "job_title": job_title,
            "status": app["status"],
            "final_score": screening_data["final_score"] if screening_data else None,
            "explanation_text": screening_data["explanation_text"] if screening_data else None,
            "skill_gap_text": screening_data["skill_gap_text"] if screening_data else None,
            "created_at": app["created_at"],
        })

    return enriched
