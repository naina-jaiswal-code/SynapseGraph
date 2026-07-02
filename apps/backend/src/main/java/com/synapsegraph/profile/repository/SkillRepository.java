package com.synapsegraph.profile.repository;

import com.synapsegraph.profile.domain.Skill;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SkillRepository extends JpaRepository<Skill, UUID> {

    Optional<Skill> findByName(String name);

    Optional<Skill> findByNameIgnoreCase(String name);

    List<Skill> findByCategory(String category);

    List<Skill> findByIsCustomFalse();

    boolean existsByName(String name);
}
