package com.synapsegraph.matching.repository;

import com.synapsegraph.matching.domain.Task;
import com.synapsegraph.matching.domain.TaskStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface TaskRepository extends JpaRepository<Task, UUID> {

    Page<Task> findByCreatedBy(UUID createdBy, Pageable pageable);

    Page<Task> findByAssignedTo(UUID assignedTo, Pageable pageable);

    Page<Task> findByStatus(TaskStatus status, Pageable pageable);

    Optional<Task> findByExternalRef(String externalRef);
}
