package com.smartapply.analyzer.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Database table: "resumes"
 *
 * Stores every resume a user uploads, along with what we extracted from it
 * (skills / education / experience) so we don't have to re-parse the file
 * every time we want to match it against a new job description.
 *
 * Note: `extractedSkills`, and similar list-like fields are stored as a
 * single comma-separated String (e.g. "java,spring boot,mysql,git") instead
 * of a separate table, to keep the schema simple and beginner-friendly.
 * Splitting on "," is done wherever we need a real List<String> in Java.
 */
@Entity
@Table(name = "resumes")
public class Resume {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Original file name as uploaded by the user, e.g. "harsha_resume.pdf" */
    @Column(nullable = false)
    private String fileName;

    /** Full raw text extracted from the PDF/DOCX file. Can be long, so use TEXT/LOB column. */
    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String rawText;

    /** Comma-separated list of skills we detected in the resume, e.g. "java,spring,mysql" */
    @Column(columnDefinition = "TEXT")
    private String extractedSkills;

    /** Education lines we detected, e.g. "B.Tech Computer Science - XYZ University (2024)" */
    @Column(columnDefinition = "TEXT")
    private String education;

    /** Rough total years of experience we detected from the text, e.g. "2 years" or "Not found" */
    private String experience;

    /** When this resume was uploaded */
    private LocalDateTime uploadedAt;

    // ---------------------------------------------------------------
    // Constructors
    // ---------------------------------------------------------------

    public Resume() {
        // JPA requires a no-argument constructor
    }

    public Resume(String fileName, String rawText, String extractedSkills, String education, String experience) {
        this.fileName = fileName;
        this.rawText = rawText;
        this.extractedSkills = extractedSkills;
        this.education = education;
        this.experience = experience;
        this.uploadedAt = LocalDateTime.now();
    }

    // ---------------------------------------------------------------
    // Getters and Setters (explicit, so the code is easy to read/debug
    // without needing to know Lombok annotations)
    // ---------------------------------------------------------------

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getRawText() {
        return rawText;
    }

    public void setRawText(String rawText) {
        this.rawText = rawText;
    }

    public String getExtractedSkills() {
        return extractedSkills;
    }

    public void setExtractedSkills(String extractedSkills) {
        this.extractedSkills = extractedSkills;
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

    public LocalDateTime getUploadedAt() {
        return uploadedAt;
    }

    public void setUploadedAt(LocalDateTime uploadedAt) {
        this.uploadedAt = uploadedAt;
    }
}
