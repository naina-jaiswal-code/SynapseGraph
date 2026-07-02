package com.synapsegraph.matching.repository;

import com.synapsegraph.matching.domain.Assignment;
import com.synapsegraph.matching.domain.AssignmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface AssignmentRepository extends JpaRepository<Assignment, UUID> {

    List<Assignment> findByTaskId(UUID taskId);

    List<Assignment> findByDeveloperId(UUID developerId);

    List<Assignment> findByManagerId(UUID managerId);

    List<Assignment> findByDeveloperIdAndStatus(UUID developerId, AssignmentStatus status);

    List<Assignment> findByTaskIdAndStatus(UUID taskId, AssignmentStatus status);
}
