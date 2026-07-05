package com.synapsegraph.matching.service;

import com.synapsegraph.common.exception.EntityNotFoundException;
import com.synapsegraph.matching.domain.Task;
import com.synapsegraph.matching.domain.TaskComplexity;
import com.synapsegraph.matching.domain.TaskStatus;
import com.synapsegraph.matching.dto.TaskRequest;
import com.synapsegraph.matching.dto.TaskResponse;
import com.synapsegraph.matching.repository.TaskRepository;
import com.synapsegraph.matching.repository.TaskRequirementRepository;
import com.synapsegraph.profile.repository.SkillRepository;
import com.synapsegraph.identity.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@DisplayName("TaskService")
@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;
    @Mock
    private TaskRequirementRepository taskRequirementRepository;
    @Mock
    private SkillRepository skillRepository;
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private TaskService taskService;

    @Nested
    @DisplayName("createTask()")
    class CreateTask {

        @Test
        @DisplayName("should create task with OPEN status and requirements")
        void shouldCreateTaskWithOpenStatus() {
            // Given
            UUID managerId = UUID.randomUUID();
            TaskRequest request = new TaskRequest(
                "Build tracing", "Description", "Backend",
                "HIGH", null, null, 45, List.of(), null
            );
            when(taskRepository.save(any(Task.class))).thenAnswer(inv -> {
                Task task = inv.getArgument(0);
                task.setId(UUID.randomUUID());
                return task;
            });

            // When
            TaskResponse response = taskService.createTask(managerId, request);

            // Then
            assertThat(response).isNotNull();
            assertThat(response.title()).isEqualTo("Build tracing");
            assertThat(response.status()).isEqualTo("OPEN");
            assertThat(response.complexity()).isEqualTo("HIGH");
            verify(taskRepository).save(any(Task.class));
        }
    }

    @Nested
    @DisplayName("getTask()")
    class GetTask {

        @Test
        @DisplayName("should return task when found")
        void shouldReturnTaskWhenFound() {
            // Given
            UUID taskId = UUID.randomUUID();
            Task task = Task.builder().build();
            task.setId(taskId);
            task.setTitle("Test Task");
            task.setDescription("Description");
            task.setStatus(TaskStatus.OPEN);
            task.setComplexity(TaskComplexity.MEDIUM);
            task.setCreatedBy(UUID.randomUUID());
            task.setRequirements(new java.util.HashSet<>());
            when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));

            // When
            TaskResponse response = taskService.getTask(taskId);

            // Then
            assertThat(response.title()).isEqualTo("Test Task");
            assertThat(response.status()).isEqualTo("OPEN");
        }

        @Test
        @DisplayName("should throw EntityNotFoundException when task not found")
        void shouldThrowWhenNotFound() {
            // Given
            UUID taskId = UUID.randomUUID();
            when(taskRepository.findById(taskId)).thenReturn(Optional.empty());

            // When & Then
            assertThatThrownBy(() -> taskService.getTask(taskId))
                .isInstanceOf(EntityNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("cancelTask()")
    class CancelTask {

        @Test
        @DisplayName("should cancel task when manager is owner and status is OPEN")
        void shouldCancelWhenOwnerAndOpen() {
            // Given
            UUID taskId = UUID.randomUUID();
            UUID managerId = UUID.randomUUID();
            Task task = Task.builder().build();
            task.setId(taskId);
            task.setCreatedBy(managerId);
            task.setStatus(TaskStatus.OPEN);
            when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));
            when(taskRepository.save(any(Task.class))).thenReturn(task);

            // When
            taskService.cancelTask(taskId, managerId, "No longer needed");

            // Then
            assertThat(task.getStatus()).isEqualTo(TaskStatus.CANCELLED);
            verify(taskRepository).save(task);
        }
    }
}
