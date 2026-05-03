"""
LLM Resume Parser — Uses Google Gemini to parse resume text into structured JSON.
"""

import json
from openai import OpenAI
from fastapi import HTTPException, status
from config import settings

# Configure OpenRouter via OpenAI client
client = OpenAI(
    base_url="https://openrouter.ai/api/v1",
    api_key=settings.openrouter_api_key,
)

SYSTEM_PROMPT = "You are a resume parser. Return ONLY valid JSON. No markdown, no explanation, no code fences."

USER_PROMPT_TEMPLATE = """Parse this resume into this exact JSON structure:
{{
  "skills": ["skill1", "skill2", ...],
  "experiences": [
    {{
      "company": "Company Name",
      "title": "Job Title",
      "start_date": "YYYY-MM",
      "end_date": "YYYY-MM or present",
      "responsibilities": "Description of responsibilities"
    }}
  ],
  "education": [
    {{
      "degree": "Degree Name",
      "institute": "Institution Name",
      "start_year": 2020,
      "end_year": 2024
    }}
  ],
  "summary": "Brief professional summary",
  "total_experience_years": 5.0
}}

Important rules:
- Return ONLY the JSON object, no other text
- skills must be a list of strings
- total_experience_years must be a float computed from experience dates
- If dates are unclear, estimate reasonably
- If a field is missing from the resume, use empty list [] or empty string ""
- end_date should be "present" if currently employed

Resume:
{raw_text}"""


def parse_resume(raw_text: str) -> dict:
    """
    Parse resume text into structured JSON using Google Gemini.
    Retries once on JSON parse failure.
    """
    if not settings.openrouter_api_key:
        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail="OpenRouter API key not configured",
        )

    user_prompt = USER_PROMPT_TEMPLATE.format(raw_text=raw_text[:8000])  # Limit input size

    # Attempt 1
    try:
        response = client.chat.completions.create(
            model=settings.openrouter_model,
            messages=[
                {"role": "system", "content": SYSTEM_PROMPT},
                {"role": "user", "content": user_prompt}
            ]
        )
        response_text = response.choices[0].message.content
        result = _extract_json(response_text)
        _validate_parsed_profile(result)
        return result
    except (json.JSONDecodeError, ValueError, KeyError) as e:
        print(f"[LLM Parser] First attempt failed: {e}. Retrying...")

    # Attempt 2 (retry)
    try:
        retry_prompt = (
            "Your previous response was not valid JSON. "
            "Please try again. Return ONLY a valid JSON object with no markdown formatting. "
            + user_prompt
        )
        response = client.chat.completions.create(
            model=settings.openrouter_model,
            messages=[
                {"role": "system", "content": SYSTEM_PROMPT},
                {"role": "user", "content": retry_prompt}
            ]
        )
        response_text = response.choices[0].message.content
        result = _extract_json(response_text)
        _validate_parsed_profile(result)
        return result
    except Exception as e:
        print(f"[LLM Parser] Second attempt failed: {e}")
        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail=f"Failed to parse resume with LLM after 2 attempts: {str(e)}",
        )


def _extract_json(text: str) -> dict:
    """Extract JSON from LLM response, handling potential markdown code fences."""
    cleaned = text.strip()

    # Remove markdown code fences if present
    if cleaned.startswith("```"):
        lines = cleaned.split("\n")
        # Remove first line (```json or ```) and last line (```)
        if lines[-1].strip() == "```":
            lines = lines[1:-1]
        else:
            lines = lines[1:]
        cleaned = "\n".join(lines).strip()

    return json.loads(cleaned)


def _validate_parsed_profile(profile: dict) -> None:
    """Validate that all required fields exist in the parsed profile."""
    required_fields = ["skills", "experiences", "education", "summary", "total_experience_years"]
    for field in required_fields:
        if field not in profile:
            raise ValueError(f"Missing required field: {field}")

    # Ensure skills is a list
    if not isinstance(profile["skills"], list):
        profile["skills"] = []

    # Ensure experiences is a list
    if not isinstance(profile["experiences"], list):
        profile["experiences"] = []

    # Ensure education is a list
    if not isinstance(profile["education"], list):
        profile["education"] = []

    # Ensure total_experience_years is a float
    try:
        profile["total_experience_years"] = float(profile["total_experience_years"])
    except (ValueError, TypeError):
        profile["total_experience_years"] = 0.0

    # Ensure summary is a string
    if not isinstance(profile["summary"], str):
        profile["summary"] = str(profile.get("summary", ""))
