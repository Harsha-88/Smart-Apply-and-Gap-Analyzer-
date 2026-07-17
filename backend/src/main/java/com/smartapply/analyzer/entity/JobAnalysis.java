package com.smartapply.analyzer.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Database table: "job_analyses"
 *
 * Every time a user matches a Resume against a Job Description, we save the
 * result here: what matched, what's missing, the match percentage, and
 * (once generated) the AI cover letter text. This lets the user come back
 * later and re-download the cover letter as PDF/DOCX without regenerating it.
 */
@Entity
@Table(name = "job_analyses")
public class JobAnalysis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Which resume this analysis belongs to (foreign key -> resumes.id) */
    @Column(nullable = false)
    private Long resumeId;

    /** The raw job description text pasted/uploaded by the user */
    @Lob
    @Column(columnDefinition = "LONGTEXT", nullable = false)
    private String jobDescription;

    /** Comma-separated skills that appear in BOTH resume and job description */
    @Column(columnDefinition = "TEXT")
    private String matchedSkills;

    /** Comma-separated skills the job asks for but the resume does NOT have */
    @Column(columnDefinition = "TEXT")
    private String missingSkills;

    /** Overall match score, 0-100 */
    private Double matchPercentage;

    /** AI-generated cover letter text (null until generated) */
    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String coverLetter;

    private LocalDateTime createdAt;

    // ---------------------------------------------------------------
    // Constructors
    // ---------------------------------------------------------------

    public JobAnalysis() {
        // JPA requires a no-argument constructor
    }

    public JobAnalysis(Long resumeId, String jobDescription, String matchedSkills,
                        String missingSkills, Double matchPercentage) {
        this.resumeId = resumeId;
        this.jobDescription = jobDescription;
        this.matchedSkills = matchedSkills;
        this.missingSkills = missingSkills;
        this.matchPercentage = matchPercentage;
        this.createdAt = LocalDateTime.now();
    }

    // ---------------------------------------------------------------
    // Getters and Setters
    // ---------------------------------------------------------------

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public String getMatchedSkills() {
        return matchedSkills;
    }

    public void setMatchedSkills(String matchedSkills) {
        this.matchedSkills = matchedSkills;
    }

    public String getMissingSkills() {
        return missingSkills;
    }

    public void setMissingSkills(String missingSkills) {
        this.missingSkills = missingSkills;
    }

    public Double getMatchPercentage() {
        return matchPercentage;
    }

    public void setMatchPercentage(Double matchPercentage) {
        this.matchPercentage = matchPercentage;
    }

    public String getCoverLetter() {
        return coverLetter;
    }

    public void setCoverLetter(String coverLetter) {
        this.coverLetter = coverLetter;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
