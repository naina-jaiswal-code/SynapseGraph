package com.synapsegraph.ai.controller;

import com.synapsegraph.ai.dto.RecommendationRequest;
import com.synapsegraph.ai.dto.RecommendationResponse;
import com.synapsegraph.ai.pipeline.RecommendationPipeline;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/ai/recommendations")
@Tag(name = "Recommendations", description = "AI-powered developer recommendation endpoints")
public class RecommendationController {

    private static final Logger log = LoggerFactory.getLogger(RecommendationController.class);

    private final RecommendationPipeline pipeline;

    public RecommendationController(RecommendationPipeline pipeline) {
        this.pipeline = pipeline;
    }

    @PostMapping
    @Operation(summary = "Submit a recommendation request", description = "Triggers async recommendation pipeline and returns 202 Accepted with jobId")
    public ResponseEntity<Map<String, String>> submitRecommendation(
            @Valid @RequestBody RecommendationRequest request
    ) {
        log.info("Received recommendation request: jobId={}, taskId={}", request.jobId(), request.taskId());

        pipeline.submitJob(request);

        return ResponseEntity.accepted().body(Map.of(
                "jobId", request.jobId(),
                "status", RecommendationResponse.STATUS_PENDING
        ));
    }

    @GetMapping("/{jobId}")
    @Operation(summary = "Get recommendation job status", description = "Returns the current status and results of an async recommendation job")
    public ResponseEntity<RecommendationResponse> getRecommendationStatus(@PathVariable String jobId) {
        log.debug("Checking status for recommendation job '{}'", jobId);

        RecommendationResponse response = pipeline.getJobResult(jobId);

        if (response == null) {
            return ResponseEntity.notFound().build();
        }

        if (RecommendationResponse.STATUS_PENDING.equals(response.status())
                || RecommendationResponse.STATUS_PROCESSING.equals(response.status())) {
            return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
        }

        return ResponseEntity.ok(response);
    }
}
