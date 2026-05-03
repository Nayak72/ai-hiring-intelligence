"""
Resumes router — upload and retrieve resume endpoints.
"""

from fastapi import APIRouter, Depends, UploadFile, File, HTTPException, status

from auth.service import get_current_user
from resumes.schemas import ResumeResponse
from resumes import service

router = APIRouter()


@router.post("", response_model=ResumeResponse, status_code=status.HTTP_201_CREATED)
async def upload_resume(
    resume: UploadFile = File(...),
    user: dict = Depends(get_current_user),
):
    """Upload a resume file (PDF or DOCX, max 10 MB). Parses and stores the result."""
    result = await service.create_resume(user["id"], resume)
    return result


@router.get("/me", response_model=ResumeResponse)
async def get_my_resume(user: dict = Depends(get_current_user)):
    """Get the current user's most recent resume."""
    resume = service.get_user_latest_resume(user["id"])
    if not resume:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail="No resume found. Please upload your resume first.",
        )
    return resume
