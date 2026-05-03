"""
Screening router — trigger screening, view candidates, update status.
"""

from fastapi import APIRouter, Depends, BackgroundTasks
from pydantic import BaseModel

from auth.service import require_recruiter
from screening import service as screening_service

router = APIRouter()


class ScreeningStartedResponse(BaseModel):
    message: str
    total_applications: int


class StatusUpdateRequest(BaseModel):
    status: str


@router.post("/jobs/{job_id}/screen", response_model=ScreeningStartedResponse)
async def trigger_screening(
    job_id: str,
    background_tasks: BackgroundTasks,
    user: dict = Depends(require_recruiter),
):
    """
    Trigger AI screening for all 'applied' applications for this job.
    Runs as background tasks. Recruiter only — must own the job.
    """
    # Verify ownership first (will raise 403/404 if invalid)
    job = screening_service.get_job_with_ownership(job_id, user["id"])
    applications = screening_service.get_applied_applications(job_id)

    if not applications:
        return ScreeningStartedResponse(
            message="No pending applications to screen",
            total_applications=0,
        )

    # Run screening as background task
    background_tasks.add_task(
        _run_screening_background, job, applications
    )

    return ScreeningStartedResponse(
        message="Screening started",
        total_applications=len(applications),
    )


def _run_screening_background(job: dict, applications: list) -> None:
    """Background task to screen all applications."""
    print(f"[Screening] Starting screening for job {job['id']} with {len(applications)} applications")
    for app in applications:
        screening_service.screen_single_application(job, app)
    print(f"[Screening] Completed screening for job {job['id']}")


@router.get("/jobs/{job_id}/candidates")
async def get_candidates(job_id: str, user: dict = Depends(require_recruiter)):
    """
    Get all candidates for a job with scores, sorted by final_score DESC.
    Recruiter only — must own the job.
    """
    return screening_service.get_candidates_for_job(job_id, user["id"])


@router.patch("/jobs/{job_id}/candidates/{application_id}/status")
async def update_candidate_status(
    job_id: str,
    application_id: str,
    body: StatusUpdateRequest,
    user: dict = Depends(require_recruiter),
):
    """
    Update an application's status to 'shortlisted' or 'rejected'.
    Recruiter only — must own the job.
    """
    return screening_service.update_application_status(
        job_id, application_id, user["id"], body.status
    )
