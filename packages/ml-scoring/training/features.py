"""
SynapseGraph ML Scoring — Feature Extraction
Converts developer profile + task pairs into ML features for GBDT training/inference.
"""

import numpy as np
from typing import Any


FEATURE_NAMES = [
    "skill_match_score",
    "experience_relevance_score",
    "interest_alignment_score",
    "bandwidth_availability_score",
    "career_goal_alignment_score",
    "historical_performance_score",
    "profile_completeness",
    "num_required_skills",
    "num_developer_skills",
    "task_complexity",
    "developer_assignment_count",
    "developer_avg_rating",
    "skill_gap_count",
    "has_bandwidth",
    "has_career_goals",
    "has_projects",
    "has_historical_data",
    "skill_coverage_ratio",
]


def proficiency_to_numeric(level: str | None) -> int:
    mapping = {"BEGINNER": 25, "INTERMEDIATE": 50, "ADVANCED": 75, "EXPERT": 100}
    if level is None:
        return 0
    return mapping.get(level.upper(), 0)


def extract_skill_match_score(developer: dict, task: dict) -> float:
    dev_skills = {s["name"].lower(): proficiency_to_numeric(s.get("proficiency"))
                  for s in developer.get("skills", [])}
    required = task.get("requiredSkills", [])
    if not required:
        return 50.0

    scores = []
    for req in required:
        skill_name = req.get("skillName", req.get("skill", "")).lower()
        min_prof = proficiency_to_numeric(req.get("minProficiency"))
        dev_prof = dev_skills.get(skill_name, 0)

        if dev_prof == 0:
            scores.append(0)
        elif min_prof == 0:
            scores.append(dev_prof)
        elif dev_prof >= min_prof:
            diff = dev_prof - min_prof
            bonus = 10 if diff <= 25 else 20
            scores.append(min(100, dev_prof + bonus))
        else:
            scores.append(dev_prof * 0.5)

    return sum(scores) / len(scores) if scores else 50.0


def extract_experience_score(developer: dict, task: dict) -> float:
    projects = developer.get("projects", [])
    if not projects:
        return 0.0

    task_skills = {s.get("skillName", s.get("skill", "")).lower()
                   for s in task.get("requiredSkills", [])}
    task_domain = task.get("domain", "")
    domain_words = set(w.lower() for w in task_domain.split() if len(w) >= 3) if task_domain else set()

    best = 0.0
    for proj in projects:
        tech_overlap = 0
        techs = {t.lower() for t in proj.get("technologies", [])}
        if task_skills:
            tech_overlap = len(techs & task_skills) / len(task_skills)

        tags = set(t.lower() for t in proj.get("tags", []))
        domain_words_proj = set(w.lower() for w in (proj.get("domain", "") or "").split() if len(w) >= 3)
        domain_sim = 0.0
        if domain_words and (domain_words_proj or tags):
            overlap = len(domain_words & (domain_words_proj | tags))
            domain_sim = overlap / len(domain_words) if domain_words else 0

        relevance = domain_sim * 0.6 + tech_overlap * 0.4
        best = max(best, relevance * 100)

    return best


def extract_interest_score(developer: dict, task: dict) -> float:
    interests = [i.lower() for i in developer.get("interests", [])]
    domain = task.get("domain", "")
    if not domain:
        return 50.0
    if not interests:
        return 0.0

    domain_words = set(w.lower() for w in domain.split() if len(w) >= 3)
    if not domain_words:
        return 50.0

    matched = sum(1 for w in domain_words if any(w in i for i in interests))
    return (matched / len(domain_words)) * 100


def extract_bandwidth_score(developer: dict, task: dict) -> float:
    bandwidth = developer.get("bandwidthPct", 0)
    windows = developer.get("availabilityWindows", [])
    task_start = task.get("startDate")
    task_end = task.get("deadline")

    for w in windows:
        if not w.get("available", True):
            w_start = w.get("startDate")
            w_end = w.get("endDate")
            if task_start and task_end and w_start and w_end:
                if w_start <= task_end and w_end >= task_start:
                    return 0.0

    if bandwidth < 20:
        return bandwidth * 0.3
    if bandwidth >= 80:
        return 100.0
    return bandwidth


def extract_career_goal_score(developer: dict, task: dict) -> float:
    goals = developer.get("careerGoals", [])
    if not goals:
        return 50.0

    task_skills = {s.get("skillName", s.get("skill", "")).lower()
                   for s in task.get("requiredSkills", [])}
    task_title_words = set(w.lower() for w in task.get("title", "").split() if len(w) >= 3)

    best = 0.0
    for goal in goals:
        goal_keywords = set(k.lower() for k in (goal if isinstance(goal, list) else [goal]))
        base = 60.0
        if task_skills & goal_keywords:
            base += 20
        if task_title_words & goal_keywords:
            base += 20
        best = max(best, min(100.0, base))

    return best


def extract_historical_score(developer: dict) -> float:
    count = developer.get("assignmentCount", 0)
    rating = developer.get("avgRating")

    if count == 0 or rating is None:
        return 50.0

    return (rating / 5.0) * 100 * 0.7 + 100 * 0.3


def extract_profile_completeness(developer: dict) -> float:
    fields = [
        developer.get("name"),
        developer.get("title"),
        developer.get("skills"),
        developer.get("interests"),
        developer.get("projects"),
        developer.get("careerGoals"),
        developer.get("availabilityWindows"),
        developer.get("avgRating"),
    ]
    present = sum(1 for f in fields if f)
    if developer.get("assignmentCount", 0) > 0:
        present += 1
    return (present / 9.0) * 100


def extract_features(developer: dict, task: dict) -> np.ndarray:
    skill_match = extract_skill_match_score(developer, task)
    experience = extract_experience_score(developer, task)
    interest = extract_interest_score(developer, task)
    bandwidth = extract_bandwidth_score(developer, task)
    career_goal = extract_career_goal_score(developer, task)
    historical = extract_historical_score(developer)

    dev_skills = developer.get("skills", [])
    required_skills = task.get("requiredSkills", [])
    task_skills_lower = {s.get("skillName", s.get("skill", "")).lower() for s in required_skills}
    dev_skills_lower = {s["name"].lower() for s in dev_skills}
    skill_gap = len(task_skills_lower - dev_skills_lower)
    skill_coverage = len(task_skills_lower & dev_skills_lower) / len(task_skills_lower) if task_skills_lower else 0

    complexity_map = {"LOW": 0, "MEDIUM": 1, "HIGH": 2}
    complexity = complexity_map.get((task.get("complexity") or "").upper(), 1)

    return np.array([
        skill_match,
        experience,
        interest,
        bandwidth,
        career_goal,
        historical,
        extract_profile_completeness(developer),
        len(required_skills),
        len(dev_skills),
        complexity,
        developer.get("assignmentCount", 0),
        developer.get("avgRating") or 0,
        skill_gap,
        1 if bandwidth > 0 else 0,
        1 if developer.get("careerGoals") else 0,
        1 if developer.get("projects") else 0,
        1 if developer.get("assignmentCount", 0) > 0 else 0,
        skill_coverage,
    ], dtype=np.float32)
