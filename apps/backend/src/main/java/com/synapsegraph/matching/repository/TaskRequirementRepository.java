package com.synapsegraph.matching.repository;

import com.synapsegraph.matching.domain.TaskRequirement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface TaskRequirementRepository extends JpaRepository<TaskRequirement, UUID> {

    List<TaskRequirement> findByTaskId(UUID taskId);

    void deleteByTaskId(UUID taskId);
}
