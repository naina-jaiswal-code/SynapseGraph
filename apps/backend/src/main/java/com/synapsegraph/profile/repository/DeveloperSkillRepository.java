package com.synapsegraph.profile.repository;

import com.synapsegraph.profile.domain.DeveloperSkill;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DeveloperSkillRepository extends JpaRepository<DeveloperSkill, UUID> {

    List<DeveloperSkill> findByProfileId(UUID profileId);

    Optional<DeveloperSkill> findByProfileIdAndSkillId(UUID profileId, UUID skillId);

    void deleteByProfileIdAndSkillId(UUID profileId, UUID skillId);
}
