package com.smartapply.analyzer.service;

import com.smartapply.analyzer.entity.Resume;
import com.smartapply.analyzer.repository.ResumeRepository;
import com.smartapply.analyzer.util.TextExtractorUtil;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

/**
 * Point #1 & #2 of the feature list:
 *  "Building automatic resume parsing that extracts key details like
 *   skills, education, and experience from an uploaded resume."
 *
 * This service is the orchestrator for that: it doesn't do the low-level
 * text extraction or skill-matching itself (those are delegated to
 * TextExtractorUtil and SkillExtractionService) -- it just wires the steps
 * together and persists the result.
 */
@Service
public class ResumeParserService {

    private final ResumeRepository resumeRepository;
    private final SkillExtractionService skillExtractionService;

    // Constructor injection -- Spring automatically supplies these beans.
    public ResumeParserService(ResumeRepository resumeRepository,
                                SkillExtractionService skillExtractionService) {
        this.resumeRepository = resumeRepository;
        this.skillExtractionService = skillExtractionService;
    }

    /**
     * Full pipeline for a freshly uploaded resume file:
     *   1. Extract raw text (PDF/DOCX -> String)
     *   2. Extract skills / education / experience from that text
     *   3. Save everything as a Resume row so it can be reused later
     *      (for matching against multiple job descriptions without re-uploading)
     *
     * @param file the uploaded resume (.pdf or .docx)
     * @return the saved Resume entity (with generated id)
     */
    public Resume parseAndSaveResume(MultipartFile file) throws IOException {
        // Step 1: get plain text out of the file
        String rawText = TextExtractorUtil.extractText(file);
        rawText = rawText
                .replace("\r", "\n")
                .replaceAll("[ \\t]+", " ")
                .replaceAll("\\n{2,}", "\n")
                .trim();
        // Step 2: run our rule-based extraction on that text
        List<String> skills = skillExtractionService.extractSkills(rawText);
        skills.sort(String::compareToIgnoreCase);
        String education = skillExtractionService.extractEducation(rawText);
        String experience = skillExtractionService.extractExperience(rawText);

        // Step 3: persist. Skills list is stored as a comma-separated string in the DB.
        Resume resume = new Resume(
                file.getOriginalFilename(),
                rawText,
                String.join(",", skills),
                education,
                experience
        );

        return resumeRepository.save(resume);
    }
}
