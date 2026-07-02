package com.synapsegraph.profile.service;

import com.synapsegraph.common.exception.BusinessException;
import com.synapsegraph.common.exception.EntityNotFoundException;
import com.synapsegraph.common.exception.ErrorCode;
import com.synapsegraph.profile.domain.DeveloperSkill;
import com.synapsegraph.profile.domain.ProficiencyLevel;
import com.synapsegraph.profile.domain.Profile;
import com.synapsegraph.profile.domain.Skill;
import com.synapsegraph.profile.dto.DeveloperSkillRequest;
import com.synapsegraph.profile.dto.DeveloperSkillResponse;
import com.synapsegraph.profile.dto.SkillResponse;
import com.synapsegraph.profile.repository.DeveloperSkillRepository;
import com.synapsegraph.profile.repository.ProfileRepository;
import com.synapsegraph.profile.repository.SkillRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class SkillService {

    private static final Logger log = LoggerFactory.getLogger(SkillService.class);

    private final SkillRepository skillRepository;
    private final DeveloperSkillRepository developerSkillRepository;
    private final ProfileRepository profileRepository;

    public SkillService(SkillRepository skillRepository,
                        DeveloperSkillRepository developerSkillRepository,
                        ProfileRepository profileRepository) {
        this.skillRepository = skillRepository;
        this.developerSkillRepository = developerSkillRepository;
        this.profileRepository = profileRepository;
    }

    public List<SkillResponse> listTaxonomy() {
        return skillRepository.findByIsCustomFalse().stream()
                .map(this::toSkillResponse)
                .toList();
    }

    public List<String> listCategories() {
        return skillRepository.findByIsCustomFalse().stream()
                .map(Skill::getCategory)
                .distinct()
                .toList();
    }

    public SkillResponse addCustomSkill(String name, String category, String description) {
        if (skillRepository.existsByName(name)) {
            throw new BusinessException(ErrorCode.DUPLICATE_ENTITY, "Skill already exists: " + name);
        }

        Skill skill = Skill.builder()
                .name(name)
                .category(category)
                .description(description)
                .isCustom(true)
                .build();

        skill = skillRepository.save(skill);
        log.info("Custom skill created: {}", name);

        return toSkillResponse(skill);
    }

    public DeveloperSkillResponse addSkillToProfile(UUID userId, DeveloperSkillRequest request) {
        Profile profile = getProfileOrThrow(userId);
        Skill skill = skillRepository.findById(request.skillId())
                .orElseThrow(() -> new EntityNotFoundException("Skill", request.skillId()));

        if (developerSkillRepository.findByProfileIdAndSkillId(profile.getId(), request.skillId()).isPresent()) {
            throw new BusinessException(ErrorCode.DUPLICATE_ENTITY, "Skill already added to profile");
        }

        ProficiencyLevel proficiency = ProficiencyLevel.valueOf(request.proficiency().toUpperCase());

        DeveloperSkill developerSkill = DeveloperSkill.builder()
                .profile(profile)
                .skill(skill)
                .proficiency(proficiency)
                .yearsExperience(request.yearsExperience())
                .lastUsedAt(request.lastUsedAt())
                .build();

        developerSkill = developerSkillRepository.save(developerSkill);
        log.info("Skill {} added to profile for user {}", skill.getName(), userId);

        return toDeveloperSkillResponse(developerSkill);
    }

    public DeveloperSkillResponse updateProfileSkill(UUID userId, UUID developerSkillId, DeveloperSkillRequest request) {
        DeveloperSkill existing = developerSkillRepository.findById(developerSkillId)
                .orElseThrow(() -> new EntityNotFoundException("DeveloperSkill", developerSkillId));

        if (!existing.getProfile().getUser().getId().equals(userId)) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED, "Skill does not belong to user");
        }

        Skill skill = skillRepository.findById(request.skillId())
                .orElseThrow(() -> new EntityNotFoundException("Skill", request.skillId()));

        ProficiencyLevel proficiency = ProficiencyLevel.valueOf(request.proficiency().toUpperCase());

        existing.setSkill(skill);
        existing.setProficiency(proficiency);
        existing.setYearsExperience(request.yearsExperience());
        existing.setLastUsedAt(request.lastUsedAt());

        developerSkillRepository.save(existing);
        log.info("Developer skill {} updated for user {}", developerSkillId, userId);

        return toDeveloperSkillResponse(existing);
    }

    public void removeSkillFromProfile(UUID userId, UUID developerSkillId) {
        DeveloperSkill existing = developerSkillRepository.findById(developerSkillId)
                .orElseThrow(() -> new EntityNotFoundException("DeveloperSkill", developerSkillId));

        if (!existing.getProfile().getUser().getId().equals(userId)) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED, "Skill does not belong to user");
        }

        developerSkillRepository.delete(existing);
        log.info("Developer skill {} removed for user {}", developerSkillId, userId);
    }

    public List<DeveloperSkillResponse> listProfileSkills(UUID userId) {
        Profile profile = getProfileOrThrow(userId);
        return developerSkillRepository.findByProfileId(profile.getId()).stream()
                .map(this::toDeveloperSkillResponse)
                .toList();
    }

    private Profile getProfileOrThrow(UUID userId) {
        return profileRepository.findByUserId(userId)
                .orElseThrow(() -> new EntityNotFoundException("Profile", userId));
    }

    private SkillResponse toSkillResponse(Skill skill) {
        return new SkillResponse(
                skill.getId(),
                skill.getName(),
                skill.getCategory(),
                skill.getDescription(),
                skill.isCustom()
        );
    }

    private DeveloperSkillResponse toDeveloperSkillResponse(DeveloperSkill ds) {
        Skill skill = ds.getSkill();
        return new DeveloperSkillResponse(
                ds.getId(),
                skill.getId(),
                skill.getName(),
                skill.getCategory(),
                ds.getProficiency().name(),
                ds.getYearsExperience(),
                ds.getLastUsedAt()
        );
    }
}
