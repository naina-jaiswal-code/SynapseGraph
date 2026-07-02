# AI Agent Architecture

## SynapseGraph — AI Recommendation Engine

| Field         | Value          |
|---------------|----------------|
| Version       | 1.0.0          |
| Last Updated  | 2026-07-02     |
| Status        | Draft          |

---

## 1. Overview

The AI Recommendation Engine is the intelligence core of SynapseGraph. It takes a task with its requirements and produces a ranked list of best-fit developers, each with a composite score, per-dimension breakdown, a natural-language explanation, and a confidence indicator.

The engine uses a **hybrid architecture**: deterministic scoring algorithms for quantitative dimensions combined with LLM-based reasoning for qualitative assessment and natural-language explanation generation.

```
┌─────────────────────────────────────────────────────────────┐
│                    AI Recommendation Engine                  │
│                                                             │
│  ┌──────────┐    ┌──────────────┐    ┌──────────────────┐  │
│  │  Scoring │───▶│  Explanation  │───▶│  Result Builder  │  │
│  │  Engine  │    │  Generator    │    │                  │  │
│  └────┬─────┘    └──────┬───────┘    └────────┬─────────┘  │
│       │                  │                     │            │
│  ┌────▼─────────┐  ┌────▼──────┐         ┌────▼─────┐      │
│  │  Dimension   │  │  LLM      │         │ Response  │      │
│  │  Scorers     │  │  Client    │         │           │      │
│  │  (x6)        │  │ (Pluggable)│         │           │      │
│  └──────────────┘  └───────────┘         └──────────┘      │
└─────────────────────────────────────────────────────────────┘
```

---

## 2. Scoring Engine

### 2.1 Scoring Dimensions

The composite recommendation score is calculated from six weighted dimensions:

| Dimension                   | Weight (default) | Score Range | Description |
|----------------------------|-------------------|-------------|-------------|
| Skill Match                | 40%              | 0-100       | How well developer's skills match task requirements |
| Experience Relevance       | 20%              | 0-100       | Similarity of past projects to the task domain |
| Interest Alignment         | 15%              | 0-100       | Overlap between developer interests and task domain |
| Bandwidth Availability     | 10%              | 0-100       | Whether developer has capacity for the task |
| Career Goal Alignment      | 10%              | 0-100       | Whether task aligns with developer's stated career goals |
| Historical Performance     | 5%               | 0-100       | Developer's past assignment outcomes and ratings |

Weights are configurable at the organization level via admin settings.

### 2.2 Composite Score Formula

```
CompositeScore = (
    SkillMatchScore        * W_skill +
    ExperienceRelevance    * W_experience +
    InterestAlignment      * W_interest +
    BandwidthAvailability  * W_bandwidth +
    CareerGoalAlignment    * W_career +
    HistoricalPerformance  * W_historical
)

Where:
    W_skill + W_experience + W_interest + W_bandwidth + W_career + W_historical = 1.0
    Each dimension score is normalized to [0, 100]
    CompositeScore is rounded to 2 decimal places
```

### 2.3 Confidence Score

Confidence is determined by the distribution and quality of input data:

| Confidence | Criteria |
|------------|----------|
| HIGH       | Developer profile completeness > 70% AND skill match score > 70 AND historical data exists |
| MEDIUM     | Developer profile completeness > 40% OR skill match score > 50 |
| LOW        | Profile completeness < 40% OR no historical data AND skill match score < 50 |

### 2.4 Dimension Scoring Algorithms

#### 2.4.1 Skill Match Score

```
For each required skill in the task:
    - Find developer's proficiency level for that skill
    - If developer doesn't have the skill: contribution = 0
    - Map proficiency to numeric:
        BEGINNER     = 25
        INTERMEDIATE = 50
        ADVANCED     = 75
        EXPERT       = 100
    - If task specifies minimum proficiency and developer meets it:
        contribution = proficiency_numeric
    - If developer exceeds minimum:
        contribution = proficiency_numeric + bonus (10 for exceeding by 1 level, 20 for 2 levels)
    - If developer below minimum:
        contribution = proficiency_numeric * 0.5 (partial credit)

SkillMatchScore = average(all required skill contributions) * 100 / max_proficiency_numeric
```

#### 2.4.2 Experience Relevance Score

```
For each developer project:
    - Calculate domain similarity between project and task (0-1)
    - Calculate technology overlap (shared technologies / task technologies)
    - ProjectRelevance = domain_similarity * 0.6 + technology_overlap * 0.4

ExperienceRelevanceScore = max(all project relevance scores) * 100
```

Domain similarity is computed using:
- MVP: keyword/tag matching between project tags and task domain tags
- Phase 2: embedding-based cosine similarity

#### 2.4.3 Interest Alignment Score

```
InterestOverlap = |developer_interests ∩ task_domain_interests| / |task_domain_interests|

InterestAlignmentScore = InterestOverlap * 100
```

#### 2.4.4 Bandwidth Availability Score

```
If developer is in an unavailable period overlapping the task timeline:
    BandwidthAvailabilityScore = 0
Else:
    BandwidthAvailabilityScore = developer.currentBandwidthPercentage

    With modifiers:
    - If bandwidth < 20%: score * 0.3 (very low availability penalty)
    - If bandwidth >= 80%: score = 100 (fully available, capped)
```

#### 2.4.5 Career Goal Alignment Score

```
For each career goal:
    - Calculate text similarity between goal and task description/domain
    - If goal mentions target role and task provides that role: bonus +20
    - If goal mentions desired skills and task requires those skills: bonus +20

CareerGoalAlignmentScore = max(all goal alignment scores, capped at 100)
```

#### 2.4.6 Historical Performance Score

```
If no past assignments:
    HistoricalPerformanceScore = 50 (neutral baseline)
Else:
    avg_rating = average of all past assignment ratings (1-5 scale, mapped to 0-100)
    completion_rate = completed_assignments / total_assignments * 100

    HistoricalPerformanceScore = avg_rating * 0.7 + completion_rate * 0.3
```

---

## 3. LLM Integration

### 3.1 Pluggable Provider Architecture

```java
public interface LlmClient {
    LlmResponse complete(LlmRequest request);
    CompletableFuture<LlmResponse> completeAsync(LlmRequest request);
    boolean isAvailable();
    String getProviderName();
}
```

| Implementation  | Provider | Use Case |
|-----------------|----------|----------|
| `OllamaLlmClient` | Ollama (local) | Local development, testing, privacy-sensitive |
| `OpenAiLlmClient` | OpenAI API | Production, high-quality reasoning |
| `AnthropicLlmClient` | Anthropic Claude | Production, strong reasoning |
| `VllmLlmClient` | vLLM (self-hosted) | Production, cost-optimized, GPU clusters |
| `MockLlmClient` | Test stub | Unit/integration testing |

Provider is selected via configuration:

```yaml
ai:
  provider: ollama          # ollama | openai | anthropic | vllm | mock
  ollama:
    base-url: http://ollama:11434
    model: qwen2.5:14b
    timeout: 30s
  openai:
    api-key: ${OPENAI_API_KEY}
    model: gpt-4o
    timeout: 30s
  anthropic:
    api-key: ${ANTHROPIC_API_KEY}
    model: claude-3-5-sonnet-20241022
    timeout: 30s
```

### 3.2 Prompt Engineering

#### 3.2.1 System Prompt (Explanation Generation)

```
You are an expert engineering talent advisor. Your job is to explain why a
specific developer is a good match for a specific task, based on their
profile data and computed scores.

You will receive:
1. Task details (title, description, required skills, complexity, timeline)
2. Developer profile summary (skills, interests, experience, career goals, bandwidth)
3. Computed scores per dimension (skill match, experience, interest, bandwidth, career, historical)

Your response must:
- Be concise (max 200 words)
- Reference specific skills, projects, or interests from the developer's profile
- Explain the strongest matching factors
- Include a "Potential concerns" section if any dimension score is below 50
- Be written in a professional, objective tone
- NOT include the raw numeric scores in the explanation
- NOT include any information not present in the input data

Output format:
{
  "explanation": "...",
  "potentialConcerns": "..." or null
}
```

#### 3.2.2 User Prompt Template

```
Task:
  Title: {taskTitle}
  Description: {taskDescription}
  Required Skills: {requiredSkills}
  Complexity: {complexity}
  Timeline: {startDate} to {deadline}

Developer: {developerName}
  Title: {developerTitle}
  Skills: {developerSkills}
  Interests: {developerInterests}
  Recent Projects: {recentProjects}
  Career Goals: {careerGoals}
  Current Bandwidth: {bandwidthPercentage}%
  Past Assignment Rating: {avgRating}/5

Scores:
  Skill Match: {skillMatchScore}/100
  Experience Relevance: {experienceScore}/100
  Interest Alignment: {interestScore}/100
  Bandwidth Availability: {bandwidthScore}/100
  Career Goal Alignment: {careerScore}/100
  Historical Performance: {historicalScore}/100

Generate the explanation following the system instructions.
```

#### 3.2.3 Skill Gap Analysis Prompt (Future)

```
You are analyzing the skill distribution of an engineering team. Given the
team's current skills and upcoming project requirements, identify:
1. Critical skill gaps (required but not available)
2. At-risk skills (only 1-2 people have them)
3. Growth opportunities (skills team is learning)

Output as structured JSON with categories and specific skills.
```

### 3.3 Tool-Based Agent (Future Phase)

The AI service will support a tool-based agent architecture for advanced features:

```
┌─────────────────────────────────────────────┐
│               AI Agent                       │
│                                              │
│  ┌──────────────────────────────────────┐  │
│  │            Agent Loop                 │  │
│  │                                       │  │
│  │  1. Receive user query                │  │
│  │  2. Decide which tools to call        │  │
│  │  3. Execute tools in sequence         │  │
│  │  4. Synthesize results                │  │
│  │  5. Return response                   │  │
│  └──────────────────────────────────────┘  │
│                                              │
│  Available Tools:                            │
│  ┌──────────┐ ┌──────────┐ ┌──────────┐    │
│  │SearchDev │ │GetProfile│ │GetTasks  │    │
│  │  opers   │ │         │ │          │    │
│  └──────────┘ └──────────┘ └──────────┘    │
│  ┌──────────┐ ┌──────────┐ ┌──────────┐    │
│  │GetSkills│ │GetAssign │ │GetAnalyt │    │
│  │         │ │  ments   │ │   ics    │    │
│  └──────────┘ └──────────┘ └──────────┘    │
└─────────────────────────────────────────────┘
```

**Agent Tools**:

| Tool | Description |
|------|-------------|
| `search_developers` | Search developers by skill, interest, availability |
| `get_profile` | Retrieve a developer's full profile |
| `get_task` | Retrieve task details |
| `get_skills_taxonomy` | List all available skills |
| `get_assignments` | Retrieve assignment history |
| `get_analytics` | Retrieve team/org analytics |
| `create_recommendation` | Generate and store a recommendation |

---

## 4. Recommendation Pipeline

### 4.1 Request Flow

```
Backend: Task created or manual refresh
    │
    ▼
Backend: Publish recommendation job to queue (Redis)
    │
    ▼
AI Service: Picks up job from queue
    │
    ▼
AI Service: Fetches candidate pool from Backend API
    │  (all developers with at least 1 matching skill, not unavailable)
    ▼
AI Service: For each candidate:
    │  ├── Fetch full profile from Backend
    │  ├── Compute 6 dimension scores
    │  ├── Compute composite score
    │  └── Determine confidence
    ▼
AI Service: Rank candidates by composite score
    │
    ▼
AI Service: For top-N candidates:
    │  ├── Call LLM for explanation (batch or individual)
    │  └── Parse LLM JSON response
    ▼
AI Service: Build recommendation response
    │  (ranked list with scores + explanations)
    ▼
AI Service: POST recommendations to Backend API
    │
    ▼
Backend: Store recommendations in PostgreSQL
    │
    ▼
Backend: Send notification to manager (in-app + email)
```

### 4.2 Async Job Processing

```
┌──────────────────────────────────────────────────┐
│                   Redis Queue                     │
│                                                   │
│  LPUSH recommendation:tasks {job_id, task_id}    │
│                                                   │
│  AI Service Worker:                               │
│    BRPOP recommendation:tasks                     │
│    → Process job                                   │
│    → Update job status (PROCESSING, DONE, FAILED) │
│    → Retry on failure (max 3, exponential backoff) │
└──────────────────────────────────────────────────┘
```

### 4.3 Caching Strategy

| Data | Cache | TTL | Invalidation |
|------|-------|-----|--------------|
| Candidate pool query | Redis | 5 min | On profile update |
| Dimension scores | Redis | 10 min | On profile or task change |
| LLM explanations | Redis | 30 min | On task requirement change |
| Full recommendation set | PostgreSQL | Until invalidated | On task requirement change |

### 4.4 Fallback Behavior

If the LLM provider is unavailable:

1. **Scoring still works**: All dimension scores are computed deterministically (no LLM needed).
2. **Explanation degraded**: A template-based explanation is generated from score breakdown:

```
"{DeveloperName} is a strong match for this task. Key strengths:
- Skill match: {skillMatchScore}%
- Experience relevance: {experienceScore}%
- Interest alignment: {interestScore}%

[Note: AI explanation generation is temporarily unavailable. Showing summary scores.]
```

3. **Confidence adjusted**: Recommendations generated without LLM explanations have confidence reduced by one level (HIGH→MEDIUM, MEDIUM→LOW).

---

## 5. Data Flow

### 5.1 Recommendation Request/Response Contract

**Request (Backend → AI Service)**:

```json
{
  "jobId": "rec-job-uuid",
  "taskId": "task-uuid",
  "taskDetails": {
    "title": "Build distributed tracing for microservices",
    "description": "Implement OpenTelemetry-based tracing across 12 microservices...",
    "requiredSkills": [
      {"skill": "Java", "minProficiency": "ADVANCED"},
      {"skill": "Distributed Systems", "minProficiency": "INTERMEDIATE"},
      {"skill": "Observability", "minProficiency": "INTERMEDIATE"}
    ],
    "complexity": "HIGH",
    "startDate": "2026-08-01",
    "deadline": "2026-10-15"
  },
  "options": {
    "topN": 10,
    "includeExplanations": true,
    "minScore": 30
  }
}
```

**Response (AI Service → Backend)**:

```json
{
  "jobId": "rec-job-uuid",
  "taskId": "task-uuid",
  "status": "COMPLETED",
  "recommendations": [
    {
      "rank": 1,
      "developerId": "dev-uuid",
      "developerName": "Marcus Johnson",
      "developerTitle": "Senior Software Engineer",
      "compositeScore": 87.5,
      "confidence": "HIGH",
      "dimensionScores": {
        "skillMatch": 92,
        "experienceRelevance": 88,
        "interestAlignment": 85,
        "bandwidthAvailability": 80,
        "careerGoalAlignment": 90,
        "historicalPerformance": 75
      },
      "explanation": "Marcus is an excellent match for this distributed tracing task. His advanced Java skills and intermediate-level distributed systems experience directly meet the requirements. His recent project 'Service Mesh Migration' demonstrates hands-on experience with observability tooling. His stated career goal of becoming a distributed systems expert aligns perfectly with this task's domain.",
      "potentialConcerns": null
    },
    {
      "rank": 2,
      "developerId": "dev-uuid-2",
      "developerName": "Sarah Lee",
      "developerTitle": "Backend Engineer",
      "compositeScore": 72.3,
      "confidence": "MEDIUM",
      "dimensionScores": {
        "skillMatch": 75,
        "experienceRelevance": 70,
        "interestAlignment": 80,
        "bandwidthAvailability": 60,
        "careerGoalAlignment": 78,
        "historicalPerformance": 65
      },
      "explanation": "Sarah has solid Java skills and relevant experience with microservices. Her interest in observability aligns with the task. However, her bandwidth is currently at 60%, which may impact delivery timeline.",
      "potentialConcerns": "Current bandwidth at 60% may be insufficient for a HIGH complexity task within the deadline."
    }
  ],
  "metadata": {
    "candidatePoolSize": 25,
    "processedAt": "2026-07-02T15:30:00Z",
    "llmProvider": "ollama",
    "processingTimeMs": 3200
  }
}
```

---

## 6. AI Service Module Structure

### Option A: Spring Boot (Java) — Recommended for consistency

```
apps/ai-service/
├── src/main/java/com/synapsegraph/ai/
│   ├── AiServiceApplication.java
│   │
│   ├── config/
│   │   ├── LlmConfig.java
│   │   ├── RedisConfig.java
│   │   └── RestClientConfig.java
│   │
│   ├── client/
│   │   ├── LlmClient.java                    # Interface
│   │   ├── OllamaLlmClient.java
│   │   ├── OpenAiLlmClient.java
│   │   ├── AnthropicLlmClient.java
│   │   └── MockLlmClient.java
│   │
│   ├── scoring/
│   │   ├── ScoringEngine.java                # Orchestrator
│   │   ├── DimensionScorer.java              # Interface
│   │   ├── SkillMatchScorer.java
│   │   ├── ExperienceRelevanceScorer.java
│   │   ├── InterestAlignmentScorer.java
│   │   ├── BandwidthAvailabilityScorer.java
│   │   ├── CareerGoalAlignmentScorer.java
│   │   └── HistoricalPerformanceScorer.java
│   │
│   ├── explanation/
│   │   ├── ExplanationGenerator.java         # Interface
│   │   ├── LlmExplanationGenerator.java
│   │   ├── TemplateExplanationGenerator.java # Fallback
│   │   └── PromptBuilder.java
│   │
│   ├── pipeline/
│   │   ├── RecommendationPipeline.java       # Orchestrates full flow
│   │   ├── CandidateFetcher.java             # Calls backend API
│   │   └── ResultPublisher.java              # Posts results to backend
│   │
│   ├── queue/
│   │   ├── JobConsumer.java                  # Redis queue consumer
│   │   ├── JobProducer.java
│   │   └── JobStatus.java
│   │
│   ├── dto/
│   │   ├── RecommendationRequest.java
│   │   ├── RecommendationResponse.java
│   │   ├── DeveloperProfileDto.java
│   │   └── TaskDetailsDto.java
│   │
│   └── domain/
│       ├── Recommendation.java
│       ├── DimensionScore.java
│       └── ConfidenceLevel.java
│
├── src/main/resources/
│   ├── application.yml
│   └── prompts/
│       ├── explanation-system.txt
│       └── explanation-user-template.txt
│
└── src/test/java/com/synapsegraph/ai/
    ├── scoring/
    ├── explanation/
    └── pipeline/
```

### Option B: Python FastAPI — Alternative

If the team prefers Python for AI workloads, the AI service can be implemented in Python with FastAPI. The interface contract (REST API) remains identical. This decision is deferred to the team.

---

## 7. Model Configuration

### 7.1 Local Development (Ollama)

| Setting | Value |
|---------|-------|
| Model | `qwen2.5:14b` (or `llama3.1:8b` for lower resource) |
| Temperature | 0.3 (low for consistent explanations) |
| Max tokens | 500 |
| Timeout | 30s |
| GPU | Not required (CPU inference supported, slower) |

### 7.2 Production (Cloud API)

| Setting | Value |
|---------|-------|
| Provider | OpenAI (`gpt-4o`) or Anthropic (`claude-3-5-sonnet`) |
| Temperature | 0.3 |
| Max tokens | 500 |
| Timeout | 30s |
| Rate limit | 50 requests/minute (provider-dependent) |
| Cost monitoring | Track tokens used per recommendation |

### 7.3 Retry and Circuit Breaker

```
Circuit Breaker (Resilience4j):
    - Failure rate threshold: 50%
    - Wait duration in open state: 30s
    - Sliding window size: 20 requests
    - Minimum number of calls: 10

Retry:
    - Max attempts: 3
    - Initial interval: 1s
    - Multiplier: 2
    - Max interval: 10s
```

---

## 8. Feedback Loop

### 8.1 Feedback Collection

```
Manager views recommendation
    │
    ├── ACCEPTS (assigns to recommended developer)
    │     → Feedback: ACCEPTED
    │     → Stored with recommendation snapshot
    │
    ├── REJECTS (assigns to different developer)
    │     → Feedback: OVERRIDDEN
    │     → Override target developer ID stored
    │     → Reason (optional)
    │
    └── EXPLICITLY REJECTS (no assignment made)
          → Feedback: REJECTED
          → Reason (optional)
```

### 8.2 Feedback Metrics

| Metric | Description |
|--------|-------------|
| Top-1 acceptance rate | Percentage where manager assigned the #1 recommended developer |
| Top-3 acceptance rate | Percentage where manager assigned a top-3 recommended developer |
| Override rate | Percentage where manager chose a developer not in recommendations |
| Average reason categories | Categorized reasons for rejections/overrides |

### 8.3 Future: Weight Tuning

In Phase 2, feedback data will be used to auto-tune dimension weights:

```
For each recommendation with feedback:
    - If ACCEPTED: positive signal for current weights
    - If OVERRIDDEN: negative signal for dimensions that favored the rejected candidate,
      positive signal for dimensions that favored the chosen developer
    - Periodic re-computation of optimal weights via gradient-free optimization

This is logged and surfaced to admin for review before auto-applying.
```

---

## 9. Performance Considerations

| Metric | Target | Strategy |
|--------|--------|----------|
| Candidate pool query | < 500ms | Indexed queries, max 200 candidates |
| Per-candidate scoring | < 50ms | In-memory computation, no I/O |
| LLM explanation (per candidate) | < 2s | Batch requests where possible |
| Total recommendation generation | < 5s | Parallel scoring + batch LLM calls |
| Concurrent recommendation jobs | 10 (MVP) | Thread pool + Redis queue |

### Optimization Strategies

1. **Candidate pool pre-filtering**: Only fetch developers with at least 1 matching skill and not in unavailable period.
2. **Parallel scoring**: Score all candidates in parallel using a thread pool.
3. **Batch LLM calls**: Send multiple candidates in a single LLM request (if supported).
4. **Score caching**: Cache dimension scores in Redis; invalidate on profile/task change.
5. **Early termination**: If candidate pool > 200, pre-filter by skill match score, take top 200.

---

## 10. Testing Strategy for AI

| Test Type | Description |
|-----------|-------------|
| Unit tests (scorers) | Each dimension scorer tested with known inputs and expected scores |
| Unit tests (composite) | Composite score calculation with various weight configurations |
| Integration tests (pipeline) | Full pipeline with mocked backend API and mocked LLM |
| LLM mock tests | `MockLlmClient` returns predetermined explanations |
| Prompt validation tests | Verify prompt templates produce valid LLM input |
| Response parsing tests | Parse various LLM response formats (including malformed) |
| Fallback tests | Verify template-based explanation when LLM unavailable |
| Performance tests | Recommendation generation within target time |
| Edge case tests | Empty candidate pool, single candidate, all scores zero, max scores |

---

## 11. Security Considerations

| Concern | Mitigation |
|---------|------------|
| PII in LLM prompts | Only send necessary profile fields; mask sensitive data |
| LLM prompt injection | Sanitize all user-generated content before embedding in prompts |
| API key exposure | Keys in environment variables / vault, never in code or logs |
| Rate limit abuse | Per-organization rate limiting on recommendation generation |
| Cost control | Monitor token usage; alert on unusual consumption |
| Data residency | Ollama for privacy-sensitive orgs; no data leaves the network |

---

*This document is updated whenever the AI recommendation logic changes. Changes to scoring dimensions, weights, or LLM integration must be reflected here and in the change log.*
