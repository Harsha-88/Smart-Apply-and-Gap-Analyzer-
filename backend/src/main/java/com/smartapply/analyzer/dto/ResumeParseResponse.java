package com.smartapply.analyzer.dto;

import java.util.List;

/**
 * What we send back to the client right after a resume is uploaded and parsed.
 * Contains the saved resume's DB id (needed for later match/cover-letter calls)
 * plus everything we managed to extract from it.
 */
public class ResumeParseResponse {

    private Long resumeId;
    private String fileName;
    private List<String> skills;
    private String education;
    private String experience;

    public ResumeParseResponse() {
    }

    public ResumeParseResponse(Long resumeId, String fileName, List<String> skills,
                                String education, String experience) {
        this.resumeId = resumeId;
        this.fileName = fileName;
        this.skills = skills;
        this.education = education;
        this.experience = experience;
    }

    public Long getResumeId() {
        return resumeId;
    }

    public void setResumeId(Long resumeId) {
        this.resumeId = resumeId;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public List<String> getSkills() {
        return skills;
    }

    public void setSkills(List<String> skills) {
        this.skills = skills;
    }

    public String getEducation() {
        return education;
    }

    public void setEducation(String education) {
        this.education = education;
    }

    public String getExperience() {
        return experience;
    }

    public void setExperience(String experience) {
        this.experience = experience;
    }
}
