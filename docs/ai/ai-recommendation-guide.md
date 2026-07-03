# SynapseGraph AI — How It Works

## Overview

SynapseGraph uses a **hybrid AI architecture** to match developers to engineering tasks. It combines deterministic rule-based scoring with machine learning (GBDT) and large language model (LLM) explanations to produce transparent, explainable developer recommendations.

---

## 1. The Problem We Solve

Traditional task assignment is manual:
- Manager creates a task
- Manager scrolls through team directory
- Manager picks someone based on gut feel or who's "available"
- No systematic evaluation of skills, experience, bandwidth, or career alignment
- No feedback loop — no learning from past assignments

**The result:** mismatched assignments, burned-out developers, underutilized talent, and no data to improve.

---

## 2. Architecture

```
┌──────────────────┐     ┌──────────────────┐     ┌──────────────────┐
│   Frontend       │     │   Backend         │     │   AI Service     │
│   (Next.js)      │     │   (Spring Boot)   │     │   (Spring Boot)  │
│                  │     │                  │     │                  │
│  Create Task     │────▶│  Trigger Recs    │────▶│  Score Devs      │
│  View Recs       │◀────│  Persist Results │◀────│  Generate Explan │
│  Accept/Reject   │     │  Notify Manager   │     │  Return Ranked   │
└──────────────────┘     └──────────────────┘     └──────────────────┘
                                │                         │
                                │                         ├─ GBDT Model (ONNX)
                                │                         ├─ 6 Dimension Scorers
                                │                         └─ LLM (Ollama/Mock)
                                │
                         ┌──────┴──────┐
                         │  PostgreSQL │
                         │  Redis      │
                         └─────────────┘
```

### Three Scoring Modes

| Mode | When Used | How It Works |
|------|-----------|--------------|
| **GBDT (ML)** | ONNX model loaded | XGBoost model trained on historical assignment data, runs via ONNX Runtime in Java |
| **Rule-Based** | No model loaded | Weighted sum of 6 dimension scores with hardcoded weights (40/20/15/10/10/5) |
| **Local Fallback** | AI service unavailable | Backend scores developers directly using same 6-dimension logic, no AI service call needed |

All three modes produce the same output format — ranked developers with composite scores, dimension breakdowns, confidence levels, and explanations.

---

## 3. The Six Scoring Dimensions

Every developer is scored 0–100 on six dimensions. The composite score is the weighted sum.

### 3.1 Skill Match (40% weight)

The most important factor. Measures how well a developer's skills meet the task requirements.

**How it works:**
1. For each required skill, look up the developer's proficiency level
2. If developer meets or exceeds the minimum proficiency → full credit + bonus
3. If developer is below the minimum → partial credit (50% of their level)
4. If developer doesn't have the skill at all → 0

| Developer Level | Required Level | Score |
|----------------|----------------|-------|
| EXPERT (100) | ADVANCED (75) | 110 (capped at 100) + 20 bonus |
| ADVANCED (75) | ADVANCED (75) | 75 |
| INTERMEDIATE (50) | ADVANCED (75) | 25 (50% of 50) |
| No skill | ADVANCED (75) | 0 |

**Why it matters:** Ensures developers have the technical capability to do the work without being dramatically under-skilled.

### 3.2 Experience Relevance (20% weight)

Measures whether the developer has worked on similar projects before.

**How it works:**
1. For each developer project, compute `relevance = domain_similarity × 0.6 + tech_overlap × 0.4`
2. Domain similarity = keyword overlap between project domain/tags and task domain
3. Tech overlap = intersection of project technologies and task required skills
4. Take the **maximum** relevance across all projects

**Example:**
- Task: "Build REST API with Spring Boot and PostgreSQL"
- Developer project: "Payment Gateway API" using Spring Boot, PostgreSQL, Redis
- Tech overlap: 2/3 required skills matched = 0.67
- Domain similarity: "API" matches = 0.5
- Relevance: 0.5 × 0.6 + 0.67 × 0.4 = 0.568 → score = 56.8

**Why it matters:** Developers who've built similar systems before ramp up faster and make fewer architectural mistakes.

### 3.3 Interest Alignment (15% weight)

Measures whether the task domain matches what the developer is interested in.

**How it works:**
1. Extract keywords from the task domain
2. Check if any developer interest contains those keywords
3. Score = (matched keywords / total keywords) × 100

**Why it matters:** Developers working on things they're interested in are more motivated, produce higher quality work, and are less likely to leave.

### 3.4 Bandwidth Availability (10% weight)

Measures whether the developer actually has time to take on the task.

**How it works:**
1. Check availability windows for conflicts with the task timeline
2. If any unavailable window overlaps → score = 0
3. Otherwise: `available_bandwidth = 100 - current_load`
4. If available < 20% → penalize (× 0.3)
5. If available ≥ 80% → full 100
6. Otherwise → raw available percentage

| Current Load | Available | Score |
|-------------|-----------|-------|
| 0% (idle) | 100% | 100 |
| 20% | 80% | 100 (capped) |
| 50% | 50% | 50 |
| 85% | 15% | 4.5 (penalized) |
| 100% | 0% | 0 |
| Unavailable window overlaps task | — | 0 |

**Why it matters:** Prevents over-allocation and ensures the developer can actually deliver on time.

### 3.5 Career Goal Alignment (10% weight)

Measures whether the task helps the developer reach their stated career goals.

**How it works:**
1. Base score = 60
2. If any required skill appears in the developer's desired skills → +20
3. If any task title keyword matches the developer's target role → +20
4. Cap at 100

**Example:**
- Developer's target role: "Staff Engineer"
- Developer's desired skills: ["Kubernetes", "AWS", "System Design"]
- Task: "Design distributed system on AWS with Kubernetes"
- Task title keyword "Kubernetes" matches desired skill → +20
- Task required skill "AWS" matches desired skill → +20
- Score: 60 + 20 + 20 = 100

**Why it matters:** When tasks align with career goals, developers are more invested, learn faster, and stay longer with the company.

### 3.6 Historical Performance (5% weight)

Measures how well the developer has performed on past assignments.

**How it works:**
- If no history → neutral score of 50
- If history exists: `score = (avg_rating / 5) × 100 × 0.7 + 100 × 0.3`

| Avg Rating | Assignment Count | Score |
|-----------|------------------|-------|
| 5.0 (excellent) | 10 | 100 |
| 4.0 (good) | 5 | 86 |
| 3.0 (average) | 3 | 72 |
| No history | 0 | 50 (neutral) |

**Why it matters:** Past performance predicts future results. Developers with proven track records get a slight boost.

---

## 4. Composite Score Calculation

### Rule-Based (default):
```
composite = skill_match × 0.40
         + experience_relevance × 0.20
         + interest_alignment × 0.15
         + bandwidth_availability × 0.10
         + career_goal_alignment × 0.10
         + historical_performance × 0.05
```

### GBDT (ML model):
The XGBoost model takes 18 features as input:
- The 6 dimension scores
- Profile completeness (%)
- Number of required skills
- Number of developer skills
- Task complexity (0=LOW, 1=MEDIUM, 2=HIGH)
- Developer assignment count
- Developer average rating
- Skill gap count (required skills developer doesn't have)
- Has bandwidth (binary)
- Has career goals (binary)
- Has projects (binary)
- Has historical data (binary)
- Skill coverage ratio (matched/required)

The model learns **non-linear interactions** that the rule-based approach misses:

| Interaction | Rule-Based | GBDT |
|------------|-----------|------|
| High skill match AND high experience | Linear sum | Synergy bonus (+5) |
| Low bandwidth (< 30%) | Linear penalty | Heavy penalty (−10) |
| Large skill gap (> 2 missing) | No extra penalty | Additional penalty (−8) |
| High rating AND high assignment count | Linear sum | Reliability bonus (+5) |

**Model performance:** 87.6% accuracy, 0.93 AUC-ROC on synthetic training data.

---

## 5. Confidence Levels

Each recommendation gets a confidence rating based on data quality:

| Level | Criteria | Meaning |
|-------|----------|---------|
| **HIGH** | Profile completeness > 70% AND skill match > 70 AND has assignment history | We have enough data to be confident in this match |
| **MEDIUM** | Profile completeness > 40% OR skill match > 50 | Moderate confidence — some data missing |
| **LOW** | Neither condition met | Low confidence — developer profile is incomplete |

**Why this matters:** A manager should treat a LOW confidence recommendation differently from HIGH — it means the developer's profile may be incomplete and the score could change significantly with more data.

---

## 6. LLM Explanations

After scoring, the top-N candidates get natural-language explanations generated by an LLM.

### How it works:
1. Build a prompt with: task title/description, developer name/title, recent projects, career goals, bandwidth, and per-dimension scores
2. Send to LLM (Ollama/Qwen2.5 locally, OpenAI/Anthropic in production)
3. LLM returns JSON: `{ "explanation": "...", "potentialConcerns": "..." }`
4. If LLM unavailable → fall back to template-based explanation

### Example output:
> **Dev User1** is a strong match for this task. Key strengths: java, spring boot, postgresql. Has good bandwidth availability. Aligns well with career goals toward Staff Engineer role.
>
> **Potential concerns:** None identified.

vs. template fallback:
> **Dev User3** is a moderate match for this task. Skill match: 50%. May have limited bandwidth.

### Provider architecture:
```
LlmClientFactory
├── OllamaLlmClient (local, qwen2.5:14b, free, offline)
├── MockLlmClient (static response, for development)
└── [Future: OpenAI, Anthropic]
```

Selection via `ai.provider` config. Circuit breaker + retry via Resilience4j.

---

## 7. End-to-End Flow

```
1. Manager creates task with required skills
   POST /api/v1/tasks { title, description, requiredSkills, complexity }

2. Backend triggers recommendation generation (async)
   POST /api/v1/tasks/{taskId}/recommendations/regenerate

3. Backend calls AI service
   POST http://localhost:8000/api/v1/ai/recommendations
   Body: { taskId, taskDetails, options: { topN: 10, includeExplanations: true, minScore: 30 } }

4. AI service fetches developer profiles from backend
   GET /api/v1/profiles?skills=Java,Spring Boot&available=true

5. For each candidate:
   a. Score 6 dimensions (0-100 each)
   b. Compute composite score (weighted sum or GBDT inference)
   c. Determine confidence level (HIGH/MEDIUM/LOW)
   d. Generate LLM explanation for top candidates

6. AI service returns ranked list to backend
   Response: { recommendations: [{ rank, developerId, compositeScore, confidence, dimensionScores, explanation }] }

7. Backend persists recommendations + dimension scores
   - Saves to `recommendations` table
   - Saves per-dimension scores to `recommendation_dimension_scores` table
   - Updates task status to RECOMMENDATIONS_GENERATED
   - Sends RECOMMENDATION_READY notification to manager

8. Manager views recommendations on frontend
   GET /api/v1/tasks/{taskId}/recommendations
   - Shows ranked cards with scores, dimension breakdown, explanations
   - Manager can shortlist, accept, reject, or override

9. Manager feedback is stored
   POST /api/v1/tasks/{taskId}/recommendations/{recId}/feedback
   - ACCEPTED: recommendation was correct
   - REJECTED: recommendation was wrong
   - OVERRIDDEN: manager chose a different developer
   - Feedback includes reason text

10. Feedback data used to retrain GBDT model
    python packages/ml-scoring/training/train.py --db-url ...
    - Loads historical assignments from PostgreSQL
    - Extracts 18 features per (developer, task) pair
    - Trains XGBoost classifier
    - Exports to ONNX
    - Model loaded by AI service on next startup
```

---

## 8. Feedback Loop

The system learns from manager feedback over time:

```
         ┌─────────────────────────────────────────────┐
         │                                             │
         ▼                                             │
   Generate Recommendations                             │
         │                                             │
         ▼                                             │
   Manager Reviews                                     │
         │                                             │
    ┌────┴────┐                                        │
    │         │                                        │
    ▼         ▼                                        │
  Accept   Reject/Override                             │
    │         │                                        │
    │         │  (reason: "not enough AWS experience")  │
    │         │                                        │
    ▼         ▼                                        │
   Feedback stored in DB                               │
         │                                             │
         ▼                                             │
   Retrain GBDT model                                  │
   (learns that AWS experience matters more)──────────────┘
```

### Metrics tracked:
- **Top-1 acceptance rate:** How often the #1 ranked developer was accepted
- **Top-3 acceptance rate:** How often one of the top 3 was accepted
- **Override rate:** How often the manager chose someone not in the recommendations

These metrics are displayed on the Analytics page and used to evaluate model quality.

---

## 9. GBDT ML Model Details

### Training Pipeline

**Location:** `packages/ml-scoring/training/`

**Feature extraction** (`features.py`):
- 18 features extracted from each (developer, task) pair
- Same 6 dimension scores as rule-based + 12 metadata features
- Skill coverage ratio, skill gap count, profile completeness, etc.

**Training** (`train.py`):
```bash
# With synthetic data (bootstrapping, no DB needed):
python packages/ml-scoring/training/train.py --synthetic-only \
  --output apps/ai-service/src/main/resources/models/gbdt_scoring.onnx

# With real assignment history:
python packages/ml-scoring/training/train.py \
  --db-url 'postgresql://synapsegraph:synapsegraph_dev@localhost:5433/synapsegraph' \
  --output apps/ai-service/src/main/resources/models/gbdt_scoring.onnx
```

**XGBoost hyperparameters:**
- 200 estimators, max depth 6
- Learning rate 0.1, subsample 0.8
- L1 regularization 0.1, L2 regularization 1.0
- Min child weight 3

**Model output:** ONNX format (opset 15), loaded by Java via ONNX Runtime

### Feature importance (from synthetic training):
| Feature | Importance |
|---------|-----------|
| skill_match_score | 21.4% |
| experience_relevance_score | 9.5% |
| bandwidth_availability_score | 9.3% |
| has_bandwidth | 9.0% |
| skill_gap_count | 7.5% |
| interest_alignment_score | 6.4% |
| career_goal_alignment_score | 4.6% |
| developer_avg_rating | 3.8% |
| historical_performance_score | 3.7% |
| profile_completeness | 3.3% |

### Java Inference (`GBDTScoringEngine.java`):
1. Loads ONNX model at startup from classpath or file path
2. For each candidate, extracts 18 features (same as Python `features.py`)
3. Runs batch inference via ONNX Runtime (all candidates in one call)
4. Returns probability (0–1) as composite score
5. Falls back to rule-based scoring if model missing or inference fails

---

## 10. How This Helps

### For Managers

| Without AI | With AI |
|-----------|---------|
| Scroll through team directory manually | Get ranked list of best-fit developers instantly |
| Rely on gut feel for skill assessment | See exact skill match % with proficiency levels |
| Don't know who has bandwidth | See bandwidth availability score for each developer |
| Can't predict if developer will be interested | See interest alignment + career goal match |
| No record of why a choice was made | Every recommendation has explanation + concerns |
| No learning from past mistakes | GBDT model learns from accept/reject feedback |
| Assignment takes 30+ minutes of deliberation | Decision in 5 minutes with data backing |

### For Developers

| Without AI | With AI |
|-----------|---------|
| Assigned random tasks | Assigned tasks matching their skills and interests |
| No visibility into why they were chosen | See explanation of why they were recommended |
| Career goals ignored | Career goal alignment factored into assignments |
| Overloaded because manager didn't check bandwidth | Bandwidth scoring prevents over-allocation |
| No path to growth | Tasks aligned with desired skills for career progression |

### For the Organization

| Without AI | With AI |
|-----------|---------|
| No data on assignment quality | Track top-1/top-3 acceptance rates over time |
| Skill gaps unknown | Skill gap analysis shows where hiring is needed |
| Talent is underutilized | Profiles surface hidden skills and interests |
| No feedback loop | GBDT model retrains on real outcomes |
| Onboarding new managers is slow | Recommendations provide institutional knowledge |

---

## 11. Current Test Data

### Dummy Developers

| Developer | Key Skills | Bandwidth | Career Goal |
|-----------|-----------|-----------|-------------|
| Dev User1 | Java (EXPERT), Spring Boot (EXPERT), PostgreSQL (ADV) | 80% available | Staff Engineer |
| Dev User2 | React (EXPERT), Next.js (EXPERT), TypeScript (ADV) | 40% available | Sr Frontend Engineer |
| Dev User3 | Java (ADV), Spring Boot (ADV), React (ADV), Docker (ADV) | 60% available | Tech Lead |
| Dev User4 | AWS (EXPERT), Kubernetes (EXPERT), Docker (EXPERT) | 90% available | SRE Manager |
| Dev User5 | Python (EXPERT), ML (ADV), PostgreSQL (ADV) | 50% available | Sr ML Engineer |

### Dummy Jira Tasks (10 imported)
- DUMMY-1: Implement user authentication with OAuth2
- DUMMY-2: Fix pagination bug in task list API
- DUMMY-3: Build real-time notification system with WebSocket
- DUMMY-4: Refactor profile service to use CQRS pattern
- DUMMY-5: Add Kubernetes Helm chart for production deployment
- DUMMY-6: Implement skill gap analysis endpoint
- DUMMY-7: Migrate from JWT to session-based auth with Redis
- DUMMY-8: Set up E2E tests with Playwright
- DUMMY-9: Optimize database queries for team analytics
- DUMMY-10: Add dark mode support across all pages

### Login Credentials

| Role | Email | Password |
|------|-------|----------|
| Manager | manager@test.com | TestPass123! |
| Developer | dev@test.com | TestPass123! |
| Developer | dev1@test.com | TestPass123! |
| Developer | dev2@test.com | TestPass123! |
| Developer | dev3@test.com | TestPass123! |
| Developer | dev4@test.com | TestPass123! |
| Developer | dev5@test.com | TestPass123! |

---

## 12. Configuration

### AI Service (`application.yml`)
```yaml
ai:
  provider: mock          # mock | ollama
  model:
    path: models/gbdt_scoring.onnx   # ONNX model path
  ollama:
    base-url: http://ollama:11434
    model: qwen2.5:14b
    timeout: 30s
  backend:
    api-url: http://localhost:8080/api/v1
```

### Backend (`application.yml`)
```yaml
ai:
  service:
    url: http://localhost:8000   # AI service URL
```

### Retraining
```bash
# Synthetic data (5000 samples, no DB needed)
python packages/ml-scoring/training/train.py --synthetic-only \
  --output apps/ai-service/src/main/resources/models/gbdt_scoring.onnx

# Real data from assignment history
python packages/ml-scoring/training/train.py \
  --db-url 'postgresql://synapsegraph:synapsegraph_dev@localhost:5433/synapsegraph' \
  --output apps/ai-service/src/main/resources/models/gbdt_scoring.onnx
```

---

## 13. Future Enhancements

1. **Embedding-based matching** — Encode developer profiles and tasks as vector embeddings using transformer models. Enables semantic matching beyond exact skill overlap (e.g., "React developer" matches "frontend engineer" task).

2. **Tool-based agent** — LLM agent with tools like `search_developers`, `get_profile`, `get_task_history` that can reason about matches interactively.

3. **Real-time retraining** — Automatically retrain the GBDT model when new feedback is submitted, with A/B testing against the current model.

4. **Skill gap analysis** — AI-powered analysis of which skills the organization is missing based on task demand vs developer supply.

5. **Team composition optimization** — Recommend teams (not just individuals) for complex tasks, balancing skills, experience levels, and working styles.

6. **Workload balancing** — Factor in not just current bandwidth but projected workload over the task duration to prevent future bottlenecks.
