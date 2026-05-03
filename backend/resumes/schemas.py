"""
Resumes schemas — Pydantic models for resume responses.
"""

from pydantic import BaseModel
from typing import Optional, Any


class ResumeResponse(BaseModel):
    id: str
    user_id: str
    file_url: str
    raw_text: Optional[str] = None
    parsed_profile: Any
    created_at: str
