"""
Scoring module — skill fit, experience, and education score calculations.
"""


# Degree levels for education scoring
DEGREE_LEVELS = {
    "none": 0,
    "high school": 1,
    "associate's": 2,
    "associate": 2,
    "associates": 2,
    "bachelor's": 3,
    "bachelor": 3,
    "bachelors": 3,
    "b.tech": 3,
    "b.e.": 3,
    "b.sc": 3,
    "b.s.": 3,
    "master's": 4,
    "master": 4,
    "masters": 4,
    "m.tech": 4,
    "m.e.": 4,
    "m.sc": 4,
    "m.s.": 4,
    "mba": 4,
    "phd": 5,
    "ph.d.": 5,
    "doctorate": 5,
    "doctoral": 5,
}


def get_degree_level(degree_str: str) -> int:
    """Map a degree string to a numeric level (0-5)."""
    if not degree_str:
        return 0
    normalized = degree_str.strip().lower()
    # Try exact match first
    if normalized in DEGREE_LEVELS:
        return DEGREE_LEVELS[normalized]
    # Try partial match
    for key, level in DEGREE_LEVELS.items():
        if key in normalized or normalized in key:
            return level
    return 0


def compute_experience_score(candidate_years: float, min_experience: int) -> float:
    """
    Compute experience score.
    - If candidate meets or exceeds requirement: 1.0
    - If candidate has 0 years: 0.0
    - Otherwise: ratio clamped to [0.0, 1.0]
    """
    if min_experience <= 0:
        return 1.0
    if candidate_years <= 0:
        return 0.0
    if candidate_years >= min_experience:
        return 1.0
    return min(candidate_years / min_experience, 1.0)


def compute_education_score(candidate_degree: str, required_degree: str) -> float:
    """
    Compute education score based on degree level comparison.
    - If candidate meets or exceeds requirement: 1.0
    - If candidate level is 0: 0.0
    - Otherwise: ratio of candidate to required level
    """
    candidate_level = get_degree_level(candidate_degree)
    required_level = get_degree_level(required_degree)

    if required_level <= 0:
        return 1.0
    if candidate_level >= required_level:
        return 1.0
    if candidate_level == 0:
        return 0.0
    return candidate_level / required_level


def compute_final_score(
    skill_fit_score: float,
    experience_score: float,
    education_score: float,
    w_skill: float,
    w_experience: float,
    w_education: float,
) -> float:
    """
    Compute the weighted final score.
    final = w_skill * skill_fit + w_experience * experience + w_education * education
    Rounded to 4 decimal places.
    """
    score = (
        w_skill * skill_fit_score
        + w_experience * experience_score
        + w_education * education_score
    )
    return round(score, 4)
