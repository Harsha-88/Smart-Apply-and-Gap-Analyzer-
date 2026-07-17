package com.smartapply.analyzer.dto;

/**
 * Response after generating a cover letter: the analysis id (so the client
 * knows which /api/export/... endpoint to call next) and the letter text.
 */
public class CoverLetterResponse {

    private Long analysisId;
    private String coverLetterText;

    public CoverLetterResponse() {
    }

    public CoverLetterResponse(Long analysisId, String coverLetterText) {
        this.analysisId = analysisId;
        this.coverLetterText = coverLetterText;
    }

    public Long getAnalysisId() {
        return analysisId;
    }

    public void setAnalysisId(Long analysisId) {
        this.analysisId = analysisId;
    }

    public String getCoverLetterText() {
        return coverLetterText;
    }

    public void setCoverLetterText(String coverLetterText) {
        this.coverLetterText = coverLetterText;
    }
}
