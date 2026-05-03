"""
Jobs router — CRUD endpoints for job postings.
"""

from fastapi import APIRouter, HTTPException, status, Depends

from auth.service import require_recruiter
from jobs.schemas import CreateJobRequest, JobResponse, JobFullResponse
from jobs import service

router = APIRouter()


@router.post("", response_model=JobFullResponse, status_code=status.HTTP_201_CREATED)
async def create_job(body: CreateJobRequest, user: dict = Depends(require_recruiter)):
    """Create a new job posting. Recruiter only."""
    job = service.create_job(user["id"], body)
    return job


@router.get("", response_model=list[JobResponse])
async def list_jobs():
    """List all jobs, most recent first. Public endpoint — no auth required."""
    return service.get_all_jobs()


@router.get("/{job_id}", response_model=JobResponse)
async def get_job(job_id: str):
    """Get a single job by ID. Public endpoint — weights excluded."""
    job = service.get_job_public(job_id)
    if not job:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Job not found")
    return job


@router.put("/{job_id}", response_model=JobFullResponse)
async def update_job(
    job_id: str,
    body: CreateJobRequest,
    user: dict = Depends(require_recruiter),
):
    """Update a job posting. Recruiter only — must own the job."""
    return service.update_job(job_id, user["id"], body)


@router.delete("/{job_id}", status_code=status.HTTP_204_NO_CONTENT)
async def delete_job(job_id: str, user: dict = Depends(require_recruiter)):
    """Delete a job posting. Recruiter only — must own the job."""
    service.delete_job(job_id, user["id"])
