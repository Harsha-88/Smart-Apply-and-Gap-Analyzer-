package com.smartapply.analyzer.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * What the client sends us to run a match: which resume (by id, from an
 * earlier upload) to compare against which job description text.
 */
public class JobMatchRequest {

    @NotNull(message = "resumeId is required")
    private Long resumeId;

    @NotBlank(message = "jobDescription is required")
    private String jobDescription;

    public JobMatchRequest() {
    }

    public JobMatchRequest(Long resumeId, String jobDescription) {
        this.resumeId = resumeId;
        this.jobDescription = jobDescription;
    }

    public Long getResumeId() {
        return resumeId;
    }

    public void setResumeId(Long resumeId) {
        this.resumeId = resumeId;
    }

    public String getJobDescription() {
        return jobDescription;
    }

    public void setJobDescription(String jobDescription) {
        this.jobDescription = jobDescription;
    }
}
