"""
LLM Explainer — Uses Google Gemini to generate hiring explanations and skill gap analysis.
"""

import json
from openai import OpenAI
from config import settings

# Configure OpenRouter via OpenAI client
client = OpenAI(
    base_url="https://openrouter.ai/api/v1",
    api_key=settings.openrouter_api_key,
)

SYSTEM_PROMPT = "You are an AI hiring assistant. Return ONLY valid JSON. No markdown, no explanation, no code fences."

USER_PROMPT_TEMPLATE = """Job: {title}
Required Skills: {required_skills}
Min Experience: {min_experience} years
Required Degree: {required_degree}

Candidate Skills: {skills}
Candidate Experience: {total_experience_years} years
Candidate Education: {education}

Scores:
- Skill Fit: {skill_fit:.2f}
- Experience: {experience:.2f}
- Education: {education_score:.2f}
- Final Score: {final:.2f}

Return this exact JSON structure:
{{
  "explanation": "3-5 sentence plain-language explanation of why this candidate received this score. Be specific about their strengths and weaknesses relative to the job requirements.",
  "skill_gaps": ["gap1", "gap2", "gap3"]
}}

Rules:
- explanation should be 3-5 sentences
- skill_gaps should list specific skills or qualifications the candidate is missing
- If the candidate is a strong match, skill_gaps can be an empty list
- Return ONLY the JSON object"""


def generate_explanation(job: dict, profile: dict, scores: dict) -> dict:
    """
    Generate an AI explanation and skill gap analysis for a candidate's scores.
    Returns { explanation_text: str, skill_gap_text: str }
    """
    if not settings.openrouter_api_key:
        return {
            "explanation_text": "AI explanation unavailable (OpenRouter API key not configured).",
            "skill_gap_text": "Unable to analyze skill gaps.",
        }

    # Build education string from profile
    education_entries = profile.get("education", [])
    edu_str = ", ".join(
        [f"{e.get('degree', 'N/A')} from {e.get('institute', 'N/A')}" for e in education_entries]
    ) if education_entries else "Not specified"

    user_prompt = USER_PROMPT_TEMPLATE.format(
        title=job["title"],
        required_skills=", ".join(job.get("required_skills", [])),
        min_experience=job["min_experience"],
        required_degree=job["required_degree"],
        skills=", ".join(profile.get("skills", [])),
        total_experience_years=profile.get("total_experience_years", 0),
        education=edu_str,
        skill_fit=scores["skill_fit"],
        experience=scores["experience"],
        education_score=scores["education"],
        final=scores["final"],
    )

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
        return _format_result(result)
    except Exception as e:
        print(f"[LLM Explainer] First attempt failed: {e}. Retrying...")

    # Attempt 2 (retry)
    try:
        retry_prompt = (
            "Your previous response was not valid JSON. "
            "Please try again. Return ONLY a valid JSON object. "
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
        return _format_result(result)
    except Exception as e:
        print(f"[LLM Explainer] Second attempt failed: {e}")
        # Return a fallback instead of crashing
        return {
            "explanation_text": (
                f"The candidate received a final score of {scores['final']:.2f}. "
                f"Skill fit score: {scores['skill_fit']:.2f}, "
                f"Experience score: {scores['experience']:.2f}, "
                f"Education score: {scores['education']:.2f}."
            ),
            "skill_gap_text": "Detailed skill gap analysis unavailable.",
        }


def _extract_json(text: str) -> dict:
    """Extract JSON from LLM response, handling potential markdown code fences."""
    cleaned = text.strip()
    if cleaned.startswith("```"):
        lines = cleaned.split("\n")
        if lines[-1].strip() == "```":
            lines = lines[1:-1]
        else:
            lines = lines[1:]
        cleaned = "\n".join(lines).strip()
    return json.loads(cleaned)


def _format_result(result: dict) -> dict:
    """Format the LLM result into the expected output structure."""
    explanation = result.get("explanation", "No explanation provided.")
    skill_gaps = result.get("skill_gaps", [])

    # Convert skill_gaps list to a text string
    if isinstance(skill_gaps, list):
        skill_gap_text = "\n".join([f"• {gap}" for gap in skill_gaps]) if skill_gaps else "No significant skill gaps identified."
    else:
        skill_gap_text = str(skill_gaps)

    return {
        "explanation_text": explanation,
        "skill_gap_text": skill_gap_text,
    }
