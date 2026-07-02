package com.synapsegraph.ai.scoring;

import com.synapsegraph.ai.dto.DeveloperProfileDto;
import com.synapsegraph.ai.dto.TaskDetailsDto;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class ExperienceRelevanceScorer implements DimensionScorer {

    public static final String DIMENSION_NAME = "experienceRelevance";

    private static final double DOMAIN_SIMILARITY_WEIGHT = 0.6;
    private static final double TECHNOLOGY_OVERLAP_WEIGHT = 0.4;

    @Override
    public String getDimensionName() {
        return DIMENSION_NAME;
    }

    @Override
    public double score(ScoringContext context) {
        List<DeveloperProfileDto.Project> projects = context.developerProfile().projects();
        if (projects == null || projects.isEmpty()) {
            return 0.0;
        }

        Set<String> taskDomainKeywords = extractKeywords(context.taskDetails().domain());
        Set<String> taskTechKeywords = extractTaskTechKeywords(context.taskDetails());

        double maxRelevance = 0.0;
        for (DeveloperProfileDto.Project project : projects) {
            double domainSimilarity = computeDomainSimilarity(project, taskDomainKeywords);
            double techOverlap = computeTechOverlap(project, taskTechKeywords);
            double relevance = domainSimilarity * DOMAIN_SIMILARITY_WEIGHT
                    + techOverlap * TECHNOLOGY_OVERLAP_WEIGHT;
            maxRelevance = Math.max(maxRelevance, relevance);
        }

        return maxRelevance * 100.0;
    }

    private double computeDomainSimilarity(DeveloperProfileDto.Project project, Set<String> taskDomainKeywords) {
        if (taskDomainKeywords.isEmpty()) {
            return 0.0;
        }

        Set<String> projectKeywords = extractKeywords(project.domain());
        if (project.tags() != null) {
            project.tags().forEach(tag -> projectKeywords.addAll(extractKeywords(tag)));
        }

        if (projectKeywords.isEmpty()) {
            return 0.0;
        }

        long overlap = projectKeywords.stream()
                .filter(taskDomainKeywords::contains)
                .count();

        return (double) overlap / taskDomainKeywords.size();
    }

    private double computeTechOverlap(DeveloperProfileDto.Project project, Set<String> taskTechKeywords) {
        if (taskTechKeywords.isEmpty()) {
            return 0.0;
        }

        Set<String> projectTechs = project.technologies() == null
                ? Set.of()
                : project.technologies().stream()
                        .map(String::toLowerCase)
                        .collect(Collectors.toSet());

        if (projectTechs.isEmpty()) {
            return 0.0;
        }

        long shared = taskTechKeywords.stream()
                .filter(projectTechs::contains)
                .count();

        return (double) shared / taskTechKeywords.size();
    }

    private Set<String> extractTaskTechKeywords(TaskDetailsDto taskDetails) {
        List<TaskDetailsDto.SkillRequirement> requiredSkills = taskDetails.requiredSkills();
        if (requiredSkills == null || requiredSkills.isEmpty()) {
            return Set.of();
        }
        return requiredSkills.stream()
                .map(req -> req.skillName().toLowerCase())
                .collect(Collectors.toSet());
    }

    private Set<String> extractKeywords(String text) {
        if (text == null || text.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(text.toLowerCase().split("[^a-z0-9]+"))
                .filter(w -> w.length() >= 3)
                .collect(Collectors.toSet());
    }
}
