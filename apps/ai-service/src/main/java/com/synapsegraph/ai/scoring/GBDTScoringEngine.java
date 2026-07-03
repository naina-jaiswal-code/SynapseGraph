package com.synapsegraph.ai.scoring;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtSession;
import com.synapsegraph.ai.dto.DeveloperProfileDto;
import com.synapsegraph.ai.dto.ProficiencyLevel;
import com.synapsegraph.ai.dto.TaskDetailsDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

@Component
public class GBDTScoringEngine {

    private static final Logger log = LoggerFactory.getLogger(GBDTScoringEngine.class);

    private static final int NUM_FEATURES = 18;
    private static final String[] FEATURE_NAMES = {
        "skill_match_score", "experience_relevance_score", "interest_alignment_score",
        "bandwidth_availability_score", "career_goal_alignment_score", "historical_performance_score",
        "profile_completeness", "num_required_skills", "num_developer_skills",
        "task_complexity", "developer_assignment_count", "developer_avg_rating",
        "skill_gap_count", "has_bandwidth", "has_career_goals",
        "has_projects", "has_historical_data", "skill_coverage_ratio"
    };

    private final OrtEnvironment env;
    private OrtSession session;
    private boolean modelLoaded = false;

    public GBDTScoringEngine(@Value("${ai.model.path:models/gbdt_scoring.onnx}") String modelPath) {
        this.env = OrtEnvironment.getEnvironment();
        loadModel(modelPath);
    }

    private void loadModel(String modelPath) {
        try {
            Path path = resolveModelPath(modelPath);
            if (path != null && Files.exists(path)) {
                byte[] modelBytes = Files.readAllBytes(path);
                this.session = env.createSession(modelBytes);
                this.modelLoaded = true;
                log.info("GBDT model loaded from {}", path);
            } else {
                log.warn("GBDT model not found at {} — falling back to rule-based scoring", modelPath);
            }
        } catch (Exception e) {
            log.error("Failed to load GBDT model: {}", e.getMessage());
        }
    }

    private Path resolveModelPath(String modelPath) {
        Path path = Paths.get(modelPath);
        if (Files.exists(path)) {
            return path;
        }
        try {
            ClassPathResource resource = new ClassPathResource(modelPath);
            if (resource.exists()) {
                Path tempPath = Files.createTempFile("gbdt_model", ".onnx");
                Files.copy(resource.getInputStream(), tempPath, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                return tempPath;
            }
        } catch (Exception e) {
            log.debug("Classpath model load failed: {}", e.getMessage());
        }
        return null;
    }

    public boolean isModelLoaded() {
        return modelLoaded;
    }

    public List<ScoringResult> scoreCandidates(
            List<DeveloperProfileDto> candidates,
            TaskDetailsDto taskDetails,
            Map<String, Double> ruleBasedWeights
    ) {
        if (!modelLoaded) {
            return Collections.emptyList();
        }

        log.info("GBDT scoring {} candidates for task '{}'", candidates.size(), taskDetails.title());

        List<float[]> featuresList = new ArrayList<>();
        for (DeveloperProfileDto candidate : candidates) {
            featuresList.add(extractFeatures(candidate, taskDetails));
        }

        float[][] batchFeatures = featuresList.toArray(new float[0][]);

        float[][] probabilities = runInference(batchFeatures);

        List<ScoringResult> results = new ArrayList<>();
        for (int i = 0; i < candidates.size(); i++) {
            DeveloperProfileDto candidate = candidates.get(i);
            float prob = probabilities[i][1];
            double compositeScore = Math.round(prob * 10000.0) / 100.0;

            Map<String, Double> dimensionScores = computeDimensionScores(candidate, taskDetails, ruleBasedWeights);
            double profileCompleteness = computeProfileCompleteness(candidate);
            ConfidenceLevel confidence = determineConfidence(
                    dimensionScores.getOrDefault("skillMatch", 0.0),
                    profileCompleteness,
                    candidate.assignmentCount(),
                    prob
            );

            results.add(new ScoringResult(
                    candidate.developerId(),
                    candidate.name(),
                    candidate.title(),
                    compositeScore,
                    confidence,
                    Map.copyOf(dimensionScores),
                    profileCompleteness
            ));
        }

        results.sort(Comparator.comparingDouble(ScoringResult::compositeScore).reversed());

        log.info("GBDT scoring complete. Top candidate score: {}",
                results.isEmpty() ? "N/A" : String.format("%.2f", results.get(0).compositeScore()));

        return results;
    }

    private float[][] runInference(float[][] batchFeatures) {
        try (OnnxTensor inputTensor = OnnxTensor.createTensor(env, batchFeatures)) {
            Map<String, OnnxTensor> inputs = new HashMap<>();
            String inputName = session.getInputNames().iterator().next();
            inputs.put(inputName, inputTensor);

            try (OrtSession.Result output = session.run(inputs)) {
                float[][] outputData = (float[][]) output.get(0).getValue();
                return outputData;
            }
        } catch (Exception e) {
            log.error("ONNX inference failed: {}", e.getMessage());
            float[][] fallback = new float[batchFeatures.length][2];
            for (int i = 0; i < batchFeatures.length; i++) {
                fallback[i][0] = 0.5f;
                fallback[i][1] = 0.5f;
            }
            return fallback;
        }
    }

    private float[] extractFeatures(DeveloperProfileDto developer, TaskDetailsDto task) {
        Map<String, Double> dims = computeDimensionScores(developer, task, null);

        int numRequired = task.requiredSkills() != null ? task.requiredSkills().size() : 0;
        int numDevSkills = developer.skills() != null ? developer.skills().size() : 0;

        Set<String> taskSkillLower = new HashSet<>();
        if (task.requiredSkills() != null) {
            for (TaskDetailsDto.SkillRequirement sr : task.requiredSkills()) {
                taskSkillLower.add(sr.skillName() != null ? sr.skillName().toLowerCase() : "");
            }
        }
        Set<String> devSkillLower = new HashSet<>();
        if (developer.skills() != null) {
            for (DeveloperProfileDto.Skill s : developer.skills()) {
                devSkillLower.add(s.name() != null ? s.name().toLowerCase() : "");
            }
        }
        int skillGap = 0;
        for (String ts : taskSkillLower) {
            if (!devSkillLower.contains(ts)) skillGap++;
        }
        double skillCoverage = taskSkillLower.isEmpty() ? 0 :
                (double) taskSkillLower.stream().filter(devSkillLower::contains).count() / taskSkillLower.size();

        int complexity = switch (task.complexity() != null ? task.complexity().toUpperCase() : "MEDIUM") {
            case "LOW" -> 0;
            case "HIGH" -> 2;
            default -> 1;
        };

        double bandwidth = developer.bandwidthPct();
        double avgRating = developer.avgRating() != null ? developer.avgRating() : 0;

        return new float[]{
            dims.getOrDefault("skillMatch", 0.0).floatValue(),
            dims.getOrDefault("experienceRelevance", 0.0).floatValue(),
            dims.getOrDefault("interestAlignment", 0.0).floatValue(),
            dims.getOrDefault("bandwidthAvailability", 0.0).floatValue(),
            dims.getOrDefault("careerGoalAlignment", 0.0).floatValue(),
            dims.getOrDefault("historicalPerformance", 0.0).floatValue(),
            (float) computeProfileCompleteness(developer),
            (float) numRequired,
            (float) numDevSkills,
            (float) complexity,
            (float) developer.assignmentCount(),
            (float) avgRating,
            (float) skillGap,
            bandwidth > 0 ? 1f : 0f,
            (developer.careerGoals() != null && !developer.careerGoals().isEmpty()) ? 1f : 0f,
            (developer.projects() != null && !developer.projects().isEmpty()) ? 1f : 0f,
            developer.assignmentCount() > 0 ? 1f : 0f,
            (float) skillCoverage
        };
    }

    private Map<String, Double> computeDimensionScores(
            DeveloperProfileDto developer, TaskDetailsDto task, Map<String, Double> weights
    ) {
        Map<String, Double> scores = new HashMap<>();

        scores.put("skillMatch", computeSkillMatch(developer, task));
        scores.put("experienceRelevance", computeExperience(developer, task));
        scores.put("interestAlignment", computeInterest(developer, task));
        scores.put("bandwidthAvailability", computeBandwidth(developer, task));
        scores.put("careerGoalAlignment", computeCareerGoal(developer, task));
        scores.put("historicalPerformance", computeHistorical(developer));

        return scores;
    }

    private double computeSkillMatch(DeveloperProfileDto developer, TaskDetailsDto task) {
        if (task.requiredSkills() == null || task.requiredSkills().isEmpty()) return 50.0;

        Map<String, Integer> devSkills = new HashMap<>();
        if (developer.skills() != null) {
            for (DeveloperProfileDto.Skill s : developer.skills()) {
                int val = s.proficiency() != null ? s.proficiency().getNumericValue() : 0;
                devSkills.put(s.name().toLowerCase(), val);
            }
        }

        List<Double> scores = new ArrayList<>();
        for (TaskDetailsDto.SkillRequirement req : task.requiredSkills()) {
            String skillName = req.skillName() != null ? req.skillName().toLowerCase() : "";
            int minProf = req.minProficiency() != null ? req.minProficiency().getNumericValue() : 0;
            int devProf = devSkills.getOrDefault(skillName, 0);

            if (devProf == 0) scores.add(0.0);
            else if (minProf == 0) scores.add((double) devProf);
            else if (devProf >= minProf) {
                int diff = devProf - minProf;
                double bonus = diff <= 25 ? 10 : 20;
                scores.add(Math.min(100, devProf + bonus));
            } else scores.add(devProf * 0.5);
        }
        return scores.stream().mapToDouble(d -> d).average().orElse(50.0);
    }

    private double computeExperience(DeveloperProfileDto developer, TaskDetailsDto task) {
        if (developer.projects() == null || developer.projects().isEmpty()) return 0.0;

        Set<String> taskSkills = new HashSet<>();
        if (task.requiredSkills() != null) {
            for (TaskDetailsDto.SkillRequirement sr : task.requiredSkills()) {
                taskSkills.add(sr.skillName() != null ? sr.skillName().toLowerCase() : "");
            }
        }

        double best = 0.0;
        for (DeveloperProfileDto.Project proj : developer.projects()) {
            Set<String> techs = new HashSet<>();
            if (proj.technologies() != null) {
                for (String t : proj.technologies()) techs.add(t.toLowerCase());
            }
            double techOverlap = taskSkills.isEmpty() ? 0 : (double) techs.stream().filter(taskSkills::contains).count() / taskSkills.size();

            Set<String> tags = new HashSet<>();
            if (proj.tags() != null) {
                for (String t : proj.tags()) tags.add(t.toLowerCase());
            }
            String domain = proj.domain() != null ? proj.domain() : "";
            Set<String> domainWords = new HashSet<>();
            for (String w : domain.split("\\s+")) if (w.length() >= 3) domainWords.add(w.toLowerCase());

            String taskDomain = task.domain() != null ? task.domain() : "";
            Set<String> taskDomainWords = new HashSet<>();
            for (String w : taskDomain.split("\\s+")) if (w.length() >= 3) taskDomainWords.add(w.toLowerCase());

            double domainSim = 0;
            if (!taskDomainWords.isEmpty() && (!domainWords.isEmpty() || !tags.isEmpty())) {
                Set<String> allProjWords = new HashSet<>(domainWords);
                allProjWords.addAll(tags);
                int overlap = 0;
                for (String w : taskDomainWords) if (allProjWords.contains(w)) overlap++;
                domainSim = (double) overlap / taskDomainWords.size();
            }

            double relevance = domainSim * 0.6 + techOverlap * 0.4;
            best = Math.max(best, relevance * 100);
        }
        return best;
    }

    private double computeInterest(DeveloperProfileDto developer, TaskDetailsDto task) {
        if (developer.interests() == null || developer.interests().isEmpty()) return 0.0;
        String domain = task.domain() != null ? task.domain() : "";
        if (domain.isBlank()) return 50.0;

        Set<String> domainWords = new HashSet<>();
        for (String w : domain.split("\\s+")) if (w.length() >= 3) domainWords.add(w.toLowerCase());
        if (domainWords.isEmpty()) return 50.0;

        List<String> interestsLower = developer.interests().stream().map(String::toLowerCase).toList();
        int matched = 0;
        for (String w : domainWords) {
            for (String i : interestsLower) if (i.contains(w)) { matched++; break; }
        }
        return (double) matched / domainWords.size() * 100;
    }

    private double computeBandwidth(DeveloperProfileDto developer, TaskDetailsDto task) {
        double bandwidth = developer.bandwidthPct();

        if (developer.availabilityWindows() != null && task.startDate() != null && task.deadline() != null) {
            for (DeveloperProfileDto.AvailabilityWindow w : developer.availabilityWindows()) {
                if (!w.available() && w.startDate() != null && w.endDate() != null) {
                    if (!w.startDate().isAfter(task.deadline()) && !w.endDate().isBefore(task.startDate())) {
                        return 0.0;
                    }
                }
            }
        }

        if (bandwidth < 20) return bandwidth * 0.3;
        if (bandwidth >= 80) return 100.0;
        return bandwidth;
    }

    private double computeCareerGoal(DeveloperProfileDto developer, TaskDetailsDto task) {
        if (developer.careerGoals() == null || developer.careerGoals().isEmpty()) return 50.0;

        Set<String> taskSkills = new HashSet<>();
        if (task.requiredSkills() != null) {
            for (TaskDetailsDto.SkillRequirement sr : task.requiredSkills()) {
                taskSkills.add(sr.skillName() != null ? sr.skillName().toLowerCase() : "");
            }
        }
        Set<String> taskTitleWords = new HashSet<>();
        if (task.title() != null) {
            for (String w : task.title().split("\\s+")) if (w.length() >= 3) taskTitleWords.add(w.toLowerCase());
        }

        double best = 0.0;
        for (String goal : developer.careerGoals()) {
            Set<String> goalKeywords = new HashSet<>();
            for (String k : goal.toLowerCase().split("\\s+")) goalKeywords.add(k);

            double base = 60.0;
            if (taskSkills.stream().anyMatch(goalKeywords::contains)) base += 20;
            if (taskTitleWords.stream().anyMatch(goalKeywords::contains)) base += 20;
            best = Math.max(best, Math.min(100.0, base));
        }
        return best;
    }

    private double computeHistorical(DeveloperProfileDto developer) {
        if (developer.assignmentCount() == 0 || developer.avgRating() == null) return 50.0;
        return (developer.avgRating() / 5.0) * 100 * 0.7 + 100 * 0.3;
    }

    private double computeProfileCompleteness(DeveloperProfileDto profile) {
        int present = 0;
        if (isPresent(profile.name())) present++;
        if (isPresent(profile.title())) present++;
        if (isPresent(profile.skills())) present++;
        if (isPresent(profile.interests())) present++;
        if (isPresent(profile.projects())) present++;
        if (isPresent(profile.careerGoals())) present++;
        if (isPresent(profile.availabilityWindows())) present++;
        if (profile.avgRating() != null) present++;
        if (profile.assignmentCount() > 0) present++;
        return (double) present / 9.0 * 100.0;
    }

    private ConfidenceLevel determineConfidence(
            double skillMatchScore, double profileCompleteness, int assignmentCount, float mlProbability
    ) {
        if (mlProbability > 0.8 && profileCompleteness > 70 && assignmentCount > 0)
            return ConfidenceLevel.HIGH;
        if (mlProbability > 0.5 || profileCompleteness > 40 || skillMatchScore > 50)
            return ConfidenceLevel.MEDIUM;
        return ConfidenceLevel.LOW;
    }

    private boolean isPresent(String value) { return value != null && !value.isBlank(); }
    private boolean isPresent(List<?> list) { return list != null && !list.isEmpty(); }
}
