"""
Screening service — full 10-step screening pipeline orchestration.
"""

import traceback
from database import supabase
from screening.embeddings import cosine_similarity, get_or_compute_embedding
from screening.scoring import (
    compute_experience_score,
    compute_education_score,
    compute_final_score,
)
from jobs.service import build_job_text


def get_job_with_ownership(job_id: str, recruiter_id: str) -> dict:
    """Get a job and verify ownership. Raises ValueError on failure."""
    from fastapi import HTTPException, status

    result = supabase.table("jobs").select("*").eq("id", job_id).execute()
    if not result.data:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Job not found")

    job = result.data[0]
    if job["recruiter_id"] != recruiter_id:
        raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail="Not your job")

    return job


def get_applied_applications(job_id: str) -> list:
    """Get all applications with status 'applied' for a given job."""
    result = (
        supabase.table("job_applications")
        .select("*")
        .eq("job_id", job_id)
        .eq("status", "applied")
        .execute()
    )
    return result.data or []


def screen_single_application(job: dict, application: dict) -> None:
    """
    Run the full 10-step screening pipeline for a single application.
    Errors are logged but do not crash the batch.
    """
    try:
        # Step 1: Fetch resume with parsed_profile
        resume_result = (
            supabase.table("resumes")
            .select("*")
            .eq("id", application["resume_id"])
            .execute()
        )
        if not resume_result.data:
            print(f"[Screening] Resume not found for application {application['id']}")
            return

        resume = resume_result.data[0]
        parsed_profile = resume["parsed_profile"]

        # Ensure parsed_profile is a dict
        if isinstance(parsed_profile, str):
            import json
            parsed_profile = json.loads(parsed_profile)

        # Step 2: Build texts
        job_text = build_job_text(job["title"], job["description"], job["required_skills"])

        skills = parsed_profile.get("skills", [])
        experiences = parsed_profile.get("experiences", [])
        skills_text = " ".join(skills)
        exp_text = " ".join([e.get("responsibilities", "") for e in experiences])
        candidate_text = f"{skills_text} {exp_text}".strip()

        if not candidate_text:
            candidate_text = " ".join(skills) if skills else "general candidate"

        # Step 3: Retrieve or compute embeddings
        job_vec = get_or_compute_embedding("job", job["id"], job_text)
        candidate_vec = get_or_compute_embedding("resume", resume["id"], candidate_text)

        # Step 4: Skill fit score via cosine similarity
        skill_fit_score = cosine_similarity(job_vec, candidate_vec)

        # Step 5: Experience score
        total_exp_years = parsed_profile.get("total_experience_years", 0)
        if isinstance(total_exp_years, str):
            try:
                total_exp_years = float(total_exp_years)
            except (ValueError, TypeError):
                total_exp_years = 0.0
        experience_score = compute_experience_score(
            float(total_exp_years), job["min_experience"]
        )

        # Step 6: Education score
        education_entries = parsed_profile.get("education", [])
        # Find the highest degree the candidate has
        candidate_degree = "None"
        if education_entries:
            from screening.scoring import get_degree_level
            best_level = 0
            for edu in education_entries:
                degree = edu.get("degree", "")
                level = get_degree_level(degree)
                if level > best_level:
                    best_level = level
                    candidate_degree = degree

        education_score = compute_education_score(candidate_degree, job["required_degree"])

        # Step 7: Compute final weighted score
        final_score = compute_final_score(
            skill_fit_score,
            experience_score,
            education_score,
            job["w_skill"],
            job["w_experience"],
            job["w_education"],
        )

        # Step 8: Generate LLM explanation
        from llm.explainer import generate_explanation

        scores = {
            "skill_fit": skill_fit_score,
            "experience": experience_score,
            "education": education_score,
            "final": final_score,
        }
        explanation_result = generate_explanation(job, parsed_profile, scores)
        explanation_text = explanation_result.get("explanation_text", "No explanation available.")
        skill_gap_text = explanation_result.get("skill_gap_text", "No skill gaps identified.")

        # Step 9: Insert screening results
        # Check if screening result already exists
        existing = (
            supabase.table("screening_results")
            .select("id")
            .eq("job_application_id", application["id"])
            .execute()
        )
        if existing.data:
            # Update existing
            supabase.table("screening_results").update({
                "skill_fit_score": skill_fit_score,
                "experience_score": experience_score,
                "education_score": education_score,
                "final_score": final_score,
                "explanation_text": explanation_text,
                "skill_gap_text": skill_gap_text,
            }).eq("job_application_id", application["id"]).execute()
        else:
            supabase.table("screening_results").insert({
                "job_application_id": application["id"],
                "skill_fit_score": skill_fit_score,
                "experience_score": experience_score,
                "education_score": education_score,
                "final_score": final_score,
                "explanation_text": explanation_text,
                "skill_gap_text": skill_gap_text,
            }).execute()

        # Step 10: Update application status to 'screened'
        supabase.table("job_applications").update({
            "status": "screened",
        }).eq("id", application["id"]).execute()

        print(f"[Screening] Application {application['id']} screened: final_score={final_score:.4f}")

    except Exception as e:
        print(f"[Screening] Error screening application {application['id']}: {str(e)}")
        traceback.print_exc()


def run_screening_for_job(job_id: str, recruiter_id: str) -> int:
    """
    Trigger screening for all 'applied' applications for a job.
    Returns the count of applications to be screened.
    """
    job = get_job_with_ownership(job_id, recruiter_id)
    applications = get_applied_applications(job_id)

    for app in applications:
        screen_single_application(job, app)

    return len(applications)


def get_candidates_for_job(job_id: str, recruiter_id: str) -> list:
    """
    Get all candidates for a job with their scores, sorted by final_score DESC.
    Unscreened candidates appear at the bottom.
    """
    get_job_with_ownership(job_id, recruiter_id)

    # Get all applications for this job
    apps_result = (
        supabase.table("job_applications")
        .select("*")
        .eq("job_id", job_id)
        .execute()
    )
    applications = apps_result.data or []

    candidates = []
    for app in applications:
        # Get resume + user info
        resume_result = (
            supabase.table("resumes")
            .select("id, user_id, parsed_profile")
            .eq("id", app["resume_id"])
            .execute()
        )
        if not resume_result.data:
            continue

        resume = resume_result.data[0]
        parsed_profile = resume["parsed_profile"]
        if isinstance(parsed_profile, str):
            import json
            parsed_profile = json.loads(parsed_profile)

        # Get user info
        user_result = (
            supabase.table("users")
            .select("name, email")
            .eq("id", resume["user_id"])
            .execute()
        )
        user = user_result.data[0] if user_result.data else {"name": "Unknown", "email": ""}

        # Get screening results
        screening_result = (
            supabase.table("screening_results")
            .select("*")
            .eq("job_application_id", app["id"])
            .execute()
        )
        screening = screening_result.data[0] if screening_result.data else None

        candidate = {
            "application_id": app["id"],
            "job_id": app["job_id"],
            "resume_id": app["resume_id"],
            "status": app["status"],
            "candidate_name": user["name"],
            "candidate_email": user["email"],
            "skills": parsed_profile.get("skills", []),
            "experiences": parsed_profile.get("experiences", []),
            "education": parsed_profile.get("education", []),
            "total_experience_years": parsed_profile.get("total_experience_years", 0),
            "skill_fit_score": screening["skill_fit_score"] if screening else None,
            "experience_score": screening["experience_score"] if screening else None,
            "education_score": screening["education_score"] if screening else None,
            "final_score": screening["final_score"] if screening else None,
            "explanation_text": screening["explanation_text"] if screening else None,
            "skill_gap_text": screening["skill_gap_text"] if screening else None,
            "created_at": app["created_at"],
        }
        candidates.append(candidate)

    # Sort: screened candidates by final_score DESC, unscreened at bottom
    screened = [c for c in candidates if c["final_score"] is not None]
    unscreened = [c for c in candidates if c["final_score"] is None]
    screened.sort(key=lambda x: x["final_score"], reverse=True)

    return screened + unscreened


def update_application_status(job_id: str, application_id: str, recruiter_id: str, new_status: str) -> dict:
    """Update an application's status (shortlisted/rejected). Recruiter must own the job."""
    from fastapi import HTTPException, status

    if new_status not in ("shortlisted", "rejected"):
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="Status must be 'shortlisted' or 'rejected'",
        )

    # Verify job ownership
    get_job_with_ownership(job_id, recruiter_id)

    # Verify application belongs to this job
    app_result = (
        supabase.table("job_applications")
        .select("*")
        .eq("id", application_id)
        .eq("job_id", job_id)
        .execute()
    )
    if not app_result.data:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail="Application not found for this job",
        )

    result = (
        supabase.table("job_applications")
        .update({"status": new_status})
        .eq("id", application_id)
        .execute()
    )

    if not result.data:
        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail="Failed to update application status",
        )

    return result.data[0]
