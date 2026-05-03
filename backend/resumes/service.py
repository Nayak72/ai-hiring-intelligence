"""
Resumes service — file upload, text extraction, LLM parsing, and embedding generation.
"""

import uuid
import io
from fastapi import HTTPException, status, UploadFile
from database import supabase
from config import settings


ALLOWED_MIME_TYPES = {
    "application/pdf",
    "application/msword",
    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
}
MAX_FILE_SIZE = 10 * 1024 * 1024  # 10 MB


def validate_file(file: UploadFile) -> None:
    """Validate file MIME type and size."""
    if file.content_type not in ALLOWED_MIME_TYPES:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail=f"Invalid file type: {file.content_type}. Only PDF and DOCX files are allowed.",
        )


def extract_text_from_pdf(file_bytes: bytes) -> str:
    """Extract text from a PDF file using PyMuPDF."""
    import fitz  # PyMuPDF

    text_parts = []
    with fitz.open(stream=file_bytes, filetype="pdf") as doc:
        for page in doc:
            text_parts.append(page.get_text())
    return "\n".join(text_parts).strip()


def extract_text_from_docx(file_bytes: bytes) -> str:
    """Extract text from a DOCX file using python-docx."""
    from docx import Document

    doc = Document(io.BytesIO(file_bytes))
    text_parts = []
    for paragraph in doc.paragraphs:
        if paragraph.text.strip():
            text_parts.append(paragraph.text)
    return "\n".join(text_parts).strip()


def extract_text(file_bytes: bytes, content_type: str) -> str:
    """Extract text from a file based on its MIME type."""
    if content_type == "application/pdf":
        return extract_text_from_pdf(file_bytes)
    elif content_type in (
        "application/msword",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
    ):
        return extract_text_from_docx(file_bytes)
    else:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="Unsupported file type for text extraction",
        )


def upload_to_storage(user_id: str, file_bytes: bytes, filename: str, content_type: str) -> str:
    """Upload a resume file to Supabase Storage and return the public URL."""
    ext = filename.rsplit(".", 1)[-1] if "." in filename else "pdf"
    storage_path = f"{user_id}/{uuid.uuid4()}.{ext}"

    supabase.storage.from_(settings.supabase_storage_bucket).upload(
        path=storage_path,
        file=file_bytes,
        file_options={"content-type": content_type},
    )

    # Build the file URL
    file_url = f"{settings.supabase_url}/storage/v1/object/public/{settings.supabase_storage_bucket}/{storage_path}"
    return file_url


async def create_resume(user_id: str, file: UploadFile) -> dict:
    """Full resume upload pipeline: validate, upload, extract text, parse, embed, store."""
    # Validate
    validate_file(file)

    # Read file bytes
    file_bytes = await file.read()
    if len(file_bytes) > MAX_FILE_SIZE:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail=f"File too large. Maximum size is {MAX_FILE_SIZE // (1024 * 1024)} MB.",
        )

    # 1. Upload to Supabase Storage
    file_url = upload_to_storage(user_id, file_bytes, file.filename or "resume.pdf", file.content_type)

    # 2. Extract raw text
    raw_text = extract_text(file_bytes, file.content_type)
    if not raw_text.strip():
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="Could not extract text from the file. The file may be empty or image-based.",
        )

    # 3. Parse resume using LLM
    from llm.parser import parse_resume
    parsed_profile = parse_resume(raw_text)

    # 4. Insert into resumes table
    result = supabase.table("resumes").insert({
        "user_id": user_id,
        "file_url": file_url,
        "raw_text": raw_text,
        "parsed_profile": parsed_profile,
    }).execute()

    if not result.data:
        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail="Failed to save resume",
        )

    resume = result.data[0]

    # 5. Generate and store candidate embedding
    _generate_resume_embedding(resume, parsed_profile)

    return resume


def get_user_latest_resume(user_id: str) -> dict | None:
    """Get the most recent resume for a user."""
    result = (
        supabase.table("resumes")
        .select("*")
        .eq("user_id", user_id)
        .order("created_at", desc=True)
        .limit(1)
        .execute()
    )
    if not result.data:
        return None
    return result.data[0]


def _generate_resume_embedding(resume: dict, parsed_profile: dict) -> None:
    """Generate and store an embedding vector for a resume."""
    from screening.embeddings import embed, store_embedding

    # Build candidate text from skills and experience responsibilities
    skills_text = " ".join(parsed_profile.get("skills", []))
    experiences = parsed_profile.get("experiences", [])
    exp_text = " ".join([e.get("responsibilities", "") for e in experiences])
    candidate_text = f"{skills_text} {exp_text}".strip()

    if candidate_text:
        vector = embed(candidate_text)
        store_embedding("resume", resume["id"], vector)
