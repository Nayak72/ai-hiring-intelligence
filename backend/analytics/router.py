"""
Analytics router — per-job stats for recruiters.
"""

from fastapi import APIRouter, Depends
from auth.service import require_recruiter
from database import supabase

router = APIRouter()


@router.get("/jobs")
async def get_job_analytics(user: dict = Depends(require_recruiter)):
    """
    Get per-job analytics for all jobs owned by the current recruiter.
    Returns stats including application counts, scores, and top candidate.
    """
    # Get all jobs for this recruiter
    jobs_result = (
        supabase.table("jobs")
        .select("id, title")
        .eq("recruiter_id", user["id"])
        .order("created_at", desc=True)
        .execute()
    )
    jobs = jobs_result.data or []

    analytics = []
    for job in jobs:
        job_id = job["id"]

        # Get all applications for this job
        apps_result = (
            supabase.table("job_applications")
            .select("id, status, resume_id")
            .eq("job_id", job_id)
            .execute()
        )
        applications = apps_result.data or []

        total_applications = len(applications)
        screened_count = sum(1 for a in applications if a["status"] in ("screened", "shortlisted", "rejected"))
        shortlisted_count = sum(1 for a in applications if a["status"] == "shortlisted")
        rejected_count = sum(1 for a in applications if a["status"] == "rejected")

        # Get screening results for scoring stats
        app_ids = [a["id"] for a in applications]
        avg_final_score = 0.0
        avg_skill_fit = 0.0
        top_candidate_name = None

        if app_ids:
            screening_results = []
            for app_id in app_ids:
                sr_result = (
                    supabase.table("screening_results")
                    .select("final_score, skill_fit_score, job_application_id")
                    .eq("job_application_id", app_id)
                    .execute()
                )
                if sr_result.data:
                    screening_results.extend(sr_result.data)

            if screening_results:
                scores = [sr["final_score"] for sr in screening_results]
                skill_fits = [sr["skill_fit_score"] for sr in screening_results]
                avg_final_score = round(sum(scores) / len(scores), 4)
                avg_skill_fit = round(sum(skill_fits) / len(skill_fits), 4)

                # Find top candidate
                top_sr = max(screening_results, key=lambda x: x["final_score"])
                top_app_id = top_sr["job_application_id"]

                # Get the resume_id from the application
                top_app = next((a for a in applications if a["id"] == top_app_id), None)
                if top_app:
                    resume_result = (
                        supabase.table("resumes")
                        .select("user_id")
                        .eq("id", top_app["resume_id"])
                        .execute()
                    )
                    if resume_result.data:
                        user_result = (
                            supabase.table("users")
                            .select("name")
                            .eq("id", resume_result.data[0]["user_id"])
                            .execute()
                        )
                        if user_result.data:
                            top_candidate_name = user_result.data[0]["name"]

        analytics.append({
            "job_id": job_id,
            "job_title": job["title"],
            "total_applications": total_applications,
            "screened_count": screened_count,
            "shortlisted_count": shortlisted_count,
            "rejected_count": rejected_count,
            "avg_final_score": avg_final_score,
            "avg_skill_fit": avg_skill_fit,
            "top_candidate_name": top_candidate_name,
        })

    return analytics
