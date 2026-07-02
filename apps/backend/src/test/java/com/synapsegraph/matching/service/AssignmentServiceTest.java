package com.synapsegraph.matching.service;

import com.synapsegraph.common.exception.EntityNotFoundException;
import com.synapsegraph.matching.domain.Assignment;
import com.synapsegraph.matching.domain.AssignmentStatus;
import com.synapsegraph.matching.domain.Task;
import com.synapsegraph.matching.domain.TaskStatus;
import com.synapsegraph.matching.dto.AssignmentRequest;
import com.synapsegraph.matching.dto.AssignmentResponse;
import com.synapsegraph.matching.repository.AssignmentRepository;
import com.synapsegraph.matching.repository.RecommendationRepository;
import com.synapsegraph.matching.repository.TaskRepository;
import com.synapsegraph.identity.domain.User;
import com.synapsegraph.identity.repository.UserRepository;
import com.synapsegraph.profile.repository.BandwidthRepository;
import com.synapsegraph.profile.repository.ProfileRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@DisplayName("AssignmentService")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AssignmentServiceTest {

    @Mock
    private AssignmentRepository assignmentRepository;
    @Mock
    private TaskRepository taskRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private BandwidthRepository bandwidthRepository;
    @Mock
    private ProfileRepository profileRepository;
    @Mock
    private RecommendationRepository recommendationRepository;
    @Mock
    private TaskService taskService;

    @InjectMocks
    private AssignmentService assignmentService;

    @Nested
    @DisplayName("createAssignment()")
    class CreateAssignment {

        @Test
        @DisplayName("should create assignment with PENDING status")
        void shouldCreatePendingAssignment() {
            // Given
            UUID taskId = UUID.randomUUID();
            UUID managerId = UUID.randomUUID();
            UUID developerId = UUID.randomUUID();
            Task task = Task.builder().build();
            task.setId(taskId);
            task.setCreatedBy(managerId);
            task.setStatus(TaskStatus.OPEN);
            task.setRequirements(new java.util.HashSet<>());

            User developer = User.builder().build();
            developer.setId(developerId);
            when(userRepository.findById(developerId)).thenReturn(Optional.of(developer));

            when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));
            when(assignmentRepository.save(any(Assignment.class))).thenAnswer(inv -> {
                Assignment a = inv.getArgument(0);
                a.setId(UUID.randomUUID());
                return a;
            });

            AssignmentRequest request = new AssignmentRequest(developerId, BigDecimal.valueOf(100), "Please work on this");

            // When
            AssignmentResponse response = assignmentService.createAssignment(taskId, managerId, request);

            // Then
            assertThat(response).isNotNull();
            assertThat(response.status()).isEqualTo("PENDING");
            assertThat(response.allocationPct()).isEqualTo(100.0);
            verify(assignmentRepository).save(any(Assignment.class));
        }
    }

    @Nested
    @DisplayName("acceptAssignment()")
    class AcceptAssignment {

        @Test
        @DisplayName("should set status to ACCEPTED and update task")
        void shouldAcceptAndAssignTask() {
            // Given
            UUID taskId = UUID.randomUUID();
            UUID developerId = UUID.randomUUID();
            UUID managerId = UUID.randomUUID();
            UUID assignmentId = UUID.randomUUID();

            Task task = Task.builder().build();
            task.setId(taskId);
            task.setStatus(TaskStatus.OPEN);
            task.setRequirements(new java.util.HashSet<>());

            Assignment assignment = Assignment.builder().build();
            assignment.setId(assignmentId);
            assignment.setTask(task);
            assignment.setDeveloperId(developerId);
            assignment.setManagerId(managerId);
            assignment.setStatus(AssignmentStatus.PENDING);

            when(assignmentRepository.findById(assignmentId)).thenReturn(Optional.of(assignment));
            when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));
            when(assignmentRepository.save(any(Assignment.class))).thenReturn(assignment);
            when(taskRepository.save(any(Task.class))).thenReturn(task);

            // When
            AssignmentResponse response = assignmentService.acceptAssignment(assignmentId, developerId, null);

            // Then
            assertThat(response.status()).isEqualTo("ACCEPTED");
            verify(taskService).assignTask(taskId, developerId);
        }

        @Test
        @DisplayName("should throw EntityNotFoundException when assignment not found")
        void shouldThrowWhenNotFound() {
            // Given
            UUID assignmentId = UUID.randomUUID();
            when(assignmentRepository.findById(assignmentId)).thenReturn(Optional.empty());

            // When & Then
            assertThatThrownBy(() -> assignmentService.acceptAssignment(assignmentId, UUID.randomUUID(), null))
                .isInstanceOf(EntityNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("declineAssignment()")
    class DeclineAssignment {

        @Test
        @DisplayName("should set status to DECLINED with reason")
        void shouldDeclineWithReason() {
            // Given
            UUID assignmentId = UUID.randomUUID();
            UUID developerId = UUID.randomUUID();
            Assignment assignment = Assignment.builder().build();
            assignment.setId(assignmentId);
            assignment.setDeveloperId(developerId);
            assignment.setStatus(AssignmentStatus.PENDING);

            when(assignmentRepository.findById(assignmentId)).thenReturn(Optional.of(assignment));
            when(assignmentRepository.save(any(Assignment.class))).thenReturn(assignment);

            // When
            AssignmentResponse response = assignmentService.declineAssignment(assignmentId, developerId, "At capacity");

            // Then
            assertThat(response.status()).isEqualTo("DECLINED");
            assertThat(response.declineReason()).isEqualTo("At capacity");
        }
    }
}
