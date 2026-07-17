package com.smartapply.analyzer.dto;

import java.util.List;

/**
 * The full gap-analysis result sent back to the client:
 * "yahan tak match hai, yeh missing hai, aur yeh raha padhne ka link".
 */
public class JobMatchResponse {

    /** DB id of this saved analysis -- needed later to generate/download the cover letter */
    private Long analysisId;

    private Double matchPercentage;
    private List<String> matchedSkills;

    /** Missing skills, each paired with a free resource to learn it */
    private List<SkillGap> missingSkills;

    /** Short human-readable verdict, e.g. "Strong Match", "Partial Match", "Weak Match" */
    private String verdict;

    public JobMatchResponse() {
    }

    public JobMatchResponse(Long analysisId, Double matchPercentage, List<String> matchedSkills,
                             List<SkillGap> missingSkills, String verdict) {
        this.analysisId = analysisId;
        this.matchPercentage = matchPercentage;
        this.matchedSkills = matchedSkills;
        this.missingSkills = missingSkills;
        this.verdict = verdict;
    }

    public Long getAnalysisId() {
        return analysisId;
    }

    public void setAnalysisId(Long analysisId) {
        this.analysisId = analysisId;
    }

    public Double getMatchPercentage() {
        return matchPercentage;
    }

    public void setMatchPercentage(Double matchPercentage) {
        this.matchPercentage = matchPercentage;
    }

    public List<String> getMatchedSkills() {
        return matchedSkills;
    }

    public void setMatchedSkills(List<String> matchedSkills) {
        this.matchedSkills = matchedSkills;
    }

    public List<SkillGap> getMissingSkills() {
        return missingSkills;
    }

    public void setMissingSkills(List<SkillGap> missingSkills) {
        this.missingSkills = missingSkills;
    }

    public String getVerdict() {
        return verdict;
    }

    public void setVerdict(String verdict) {
        this.verdict = verdict;
    }
}
