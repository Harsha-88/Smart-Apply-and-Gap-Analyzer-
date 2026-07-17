package com.smartapply.analyzer.dto;

import jakarta.validation.constraints.NotNull;

/**
 * What the client sends to generate a cover letter.
 * We only need the analysisId -- everything else (resume text, job
 * description, matched/missing skills) is already saved from the earlier
 * /api/match call, so the service layer looks it up from the database.
 */
public class CoverLetterRequest {

    @NotNull(message = "analysisId is required")
    private Long analysisId;

    /** Optional: user's full name, if they want it signed off in the letter */
    private String applicantName;

    /** Optional: the specific company name / role title to personalize the letter */
    private String companyName;
    private String roleTitle;

    public CoverLetterRequest() {
    }

    public Long getAnalysisId() {
        return analysisId;
    }

    public void setAnalysisId(Long analysisId) {
        this.analysisId = analysisId;
    }

    public String getApplicantName() {
        return applicantName;
    }

    public void setApplicantName(String applicantName) {
        this.applicantName = applicantName;
    }

    public String getCompanyName() {
        return companyName;
    }

    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }

    public String getRoleTitle() {
        return roleTitle;
    }

    public void setRoleTitle(String roleTitle) {
        this.roleTitle = roleTitle;
    }
}
