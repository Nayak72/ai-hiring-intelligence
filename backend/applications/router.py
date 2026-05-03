"""
Applications router — apply to jobs, view own applications.
"""

from fastapi import APIRouter, Depends, HTTPException, status

from auth.service import get_current_user, require_applicant
from applications.schemas import ApplicationResponse, ApplicationDetailResponse, ApplicationSummary
from applications import service

router = APIRouter()


@router.post("/jobs/{job_id}/apply", response_model=ApplicationResponse, status_code=status.HTTP_201_CREATED)
async def apply_to_job(job_id: str, user: dict = Depends(require_applicant)):
    """Apply to a job with the applicant's most recent resume."""
    return service.apply_to_job(job_id, user["id"])


@router.get("/jobs/{job_id}/my-application", response_model=ApplicationDetailResponse)
async def get_my_application(job_id: str, user: dict = Depends(require_applicant)):
    """Get the current applicant's application for a specific job."""
    application = service.get_my_application_for_job(job_id, user["id"])
    if not application:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail="No application found for this job",
        )
    return application


@router.get("/applications/me", response_model=list[ApplicationSummary])
async def get_my_applications(user: dict = Depends(require_applicant)):
    """Get all applications for the current applicant with job titles and scores."""
    return service.get_all_my_applications(user["id"])
