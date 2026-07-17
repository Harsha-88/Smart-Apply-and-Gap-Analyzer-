package com.smartapply.analyzer.controller;

import com.smartapply.analyzer.service.ExportService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

/**
 * REST API for downloading the AI-generated cover letter as a ready-to-send file.
 *
 * Endpoints:
 *   GET /api/export/pdf/{analysisId}    -> downloads cover-letter.pdf
 *   GET /api/export/docx/{analysisId}   -> downloads cover-letter.docx
 *
 * Example curl:
 *   curl -OJ http://localhost:8080/api/export/pdf/1
 */
@RestController
@RequestMapping("/api/export")
public class ExportController {

    private final ExportService exportService;

    public ExportController(ExportService exportService) {
        this.exportService = exportService;
    }

    /** Downloads the cover letter for the given analysis id as a PDF file. */
    @GetMapping("/pdf/{analysisId}")
    public ResponseEntity<byte[]> exportPdf(@PathVariable Long analysisId) throws IOException {
        byte[] pdfBytes = exportService.exportCoverLetterAsPdf(analysisId);
        return buildFileResponse(pdfBytes, "cover-letter.pdf", MediaType.APPLICATION_PDF);
    }

    /** Downloads the cover letter for the given analysis id as a DOCX file. */
    @GetMapping("/docx/{analysisId}")
    public ResponseEntity<byte[]> exportDocx(@PathVariable Long analysisId) throws IOException {
        byte[] docxBytes = exportService.exportCoverLetterAsDocx(analysisId);
        MediaType docxMediaType = MediaType.parseMediaType(
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document");
        return buildFileResponse(docxBytes, "cover-letter.docx", docxMediaType);
    }

    /** Shared helper: wraps file bytes into a proper "download this file" HTTP response. */
    private ResponseEntity<byte[]> buildFileResponse(byte[] fileBytes, String downloadFileName, MediaType mediaType) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentDisposition(ContentDisposition.attachment().filename(downloadFileName).build());
        headers.setContentType(mediaType);
        headers.setContentLength(fileBytes.length);

        return ResponseEntity.ok()
                .headers(headers)
                .body(fileBytes);
    }
}
