package com.smartapply.analyzer.controller;

import com.smartapply.analyzer.dto.CoverLetterRequest;
import com.smartapply.analyzer.dto.CoverLetterResponse;
import com.smartapply.analyzer.service.CoverLetterService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST API for generating an AI-powered cover letter from a previously-run
 * job match analysis.
 *
 * Endpoint:
 *   POST /api/cover-letter/generate
 *   Body (JSON): { "analysisId": 1, "applicantName": "Harsha", "companyName": "Acme Corp", "roleTitle": "Backend Developer" }
 *
 * Example curl:
 *   curl -X POST http://localhost:8080/api/cover-letter/generate \
 *        -H "Content-Type: application/json" \
 *        -d '{"analysisId":1,"applicantName":"Harsha","companyName":"Acme Corp","roleTitle":"Backend Developer"}'
 */
@RestController
@RequestMapping("/api/cover-letter")
public class CoverLetterController {

    private final CoverLetterService coverLetterService;

    public CoverLetterController(CoverLetterService coverLetterService) {
        this.coverLetterService = coverLetterService;
    }

    /**
     * Generates a tailored cover letter using the free LLM API, based on the
     * resume + job description + matched/missing skills already computed
     * during the /api/match step.
     */
    @PostMapping("/generate")
    public ResponseEntity<CoverLetterResponse> generateCoverLetter(@Valid @RequestBody CoverLetterRequest request) {
        String letterText = coverLetterService.generateCoverLetter(request);
        return ResponseEntity.ok(new CoverLetterResponse(request.getAnalysisId(), letterText));
    }
}
