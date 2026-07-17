package com.smartapply.analyzer.controller;

import com.smartapply.analyzer.dto.ResumeParseResponse;
import com.smartapply.analyzer.entity.Resume;
import com.smartapply.analyzer.service.ResumeParserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

/**
 * REST API for uploading and parsing resumes.
 *
 * Endpoint:
 *   POST /api/resume/upload   (multipart/form-data, field name "file")
 *
 * Example curl:
 *   curl -F "file=@/path/to/resume.pdf" http://localhost:8080/api/resume/upload
 */
@RestController
@RequestMapping("/api/resume")
public class ResumeController {

    private final ResumeParserService resumeParserService;

    public ResumeController(ResumeParserService resumeParserService) {
        this.resumeParserService = resumeParserService;
    }

    /**
     * Uploads a resume file (.pdf or .docx), parses it, and returns the
     * extracted skills/education/experience along with a resumeId to use
     * in later /api/match calls.
     */
    @PostMapping(value = "/upload", consumes = "multipart/form-data")
    public ResponseEntity<ResumeParseResponse> uploadResume(@RequestParam("file") MultipartFile file)
            throws IOException {

        if (file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file is empty. Please choose a .pdf or .docx resume.");
        }
        String fileName = file.getOriginalFilename();

        if (fileName == null ||
                !(fileName.toLowerCase().endsWith(".pdf") ||
                        fileName.toLowerCase().endsWith(".docx"))) {

            throw new IllegalArgumentException(
                    "Only PDF (.pdf) and Word (.docx) resumes are supported."
            );
        }

        Resume savedResume = resumeParserService.parseAndSaveResume(file);


        List<String> skillsList = savedResume.getExtractedSkills() == null || savedResume.getExtractedSkills().isBlank()
                ? List.of()
                : Arrays.stream(savedResume.getExtractedSkills().split(","))
                  .map(String::trim)
                  .filter(s -> !s.isBlank())
                  .distinct()
                  .sorted(String.CASE_INSENSITIVE_ORDER)
                  .toList();

        ResumeParseResponse response = new ResumeParseResponse(
                savedResume.getId(),
                savedResume.getFileName(),
                skillsList,
                savedResume.getEducation(),
                savedResume.getExperience()
        );

        return ResponseEntity.ok(response);
    }
}
