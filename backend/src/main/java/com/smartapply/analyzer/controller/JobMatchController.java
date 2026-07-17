package com.smartapply.analyzer.controller;

import com.smartapply.analyzer.dto.JobMatchRequest;
import com.smartapply.analyzer.dto.JobMatchResponse;
import com.smartapply.analyzer.service.JobMatchingService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST API for matching a previously-uploaded resume against a job description.
 *
 * Endpoint:
 *   POST /api/match
 *   Body (JSON): { "resumeId": 1, "jobDescription": "We need a Java developer with Spring Boot, AWS..." }
 *
 * Example curl:
 *   curl -X POST http://localhost:8080/api/match \
 *        -H "Content-Type: application/json" \
 *        -d '{"resumeId":1,"jobDescription":"Looking for Java, Spring Boot, MySQL, Docker..."}'
 */
@RestController
@RequestMapping("/api/match")
public class JobMatchController {

    private final JobMatchingService jobMatchingService;

    public JobMatchController(JobMatchingService jobMatchingService) {
        this.jobMatchingService = jobMatchingService;
    }

    /**
     * Runs the gap analysis: how well does this resume match this job
     * description, what's missing, and where can the user learn each gap.
     */
    @PostMapping
    public ResponseEntity<JobMatchResponse> matchResumeToJob(@Valid @RequestBody JobMatchRequest request) {
        JobMatchResponse response = jobMatchingService.matchResumeToJob(
                request.getResumeId(),
                request.getJobDescription()
        );
        return ResponseEntity.ok(response);
    }
}
