package com.smartapply.analyzer.service;

import com.smartapply.analyzer.entity.JobAnalysis;
import com.smartapply.analyzer.exception.ResourceNotFoundException;
import com.smartapply.analyzer.repository.JobAnalysisRepository;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Point #5 of the feature list:
 *  "Adding PDF and DOCX export so users can download a ready-to-send
 *   resume and cover letter directly from the app."
 *
 * Takes the AI-generated cover letter text (already saved on a JobAnalysis
 * row by CoverLetterService) and renders it as a downloadable PDF or DOCX
 * file, returned as raw bytes ready to stream back in an HTTP response.
 */
@Service
public class ExportService {

    private final JobAnalysisRepository jobAnalysisRepository;

    // A4-ish text layout constants for the PDF renderer
    private static final float MARGIN = 50f;
    private static final float FONT_SIZE = 11f;
    private static final float LEADING = 16f; // line spacing

    public ExportService(JobAnalysisRepository jobAnalysisRepository) {
        this.jobAnalysisRepository = jobAnalysisRepository;
    }

    /**
     * Fetches the saved cover letter for the given analysis id, or throws
     * a clean 404-style error if there's no letter generated yet.
     */
    private String getCoverLetterTextOrThrow(Long analysisId) {
        JobAnalysis analysis = jobAnalysisRepository.findById(analysisId)
                .orElseThrow(() -> new ResourceNotFoundException("No analysis found with id: " + analysisId));

        if (analysis.getCoverLetter() == null || analysis.getCoverLetter().isBlank()) {
            throw new IllegalArgumentException(
                    "No cover letter has been generated yet for analysis id " + analysisId +
                            ". Call /api/cover-letter/generate first.");
        }
        return analysis.getCoverLetter();
    }

    /**
     * Renders the cover letter as a simple, clean single-page-ish PDF.
     * Handles basic word-wrapping manually since PDFBox doesn't do it for us.
     */
    public byte[] exportCoverLetterAsPdf(Long analysisId) throws IOException {
        String text = getCoverLetterTextOrThrow(analysisId);

        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);

            PDType1Font font = PDType1Font.HELVETICA;
            float pageWidth = page.getMediaBox().getWidth();
            float printableWidth = pageWidth - 2 * MARGIN;

            // Split the cover letter into wrapped lines that fit within the page width
            List<String> wrappedLines = wrapTextToLines(text, font, FONT_SIZE, printableWidth);

            PDPageContentStream contentStream = new PDPageContentStream(document, page);
            contentStream.setFont(font, FONT_SIZE);
            contentStream.beginText();
            contentStream.newLineAtOffset(MARGIN, page.getMediaBox().getHeight() - MARGIN);

            float currentY = page.getMediaBox().getHeight() - MARGIN;

            for (String line : wrappedLines) {
                // If we run out of vertical space, start a new page
                if (currentY <= MARGIN) {
                    contentStream.endText();
                    contentStream.close();

                    page = new PDPage(PDRectangle.A4);
                    document.addPage(page);
                    contentStream = new PDPageContentStream(document, page);
                    contentStream.setFont(font, FONT_SIZE);
                    contentStream.beginText();
                    currentY = page.getMediaBox().getHeight() - MARGIN;
                    contentStream.newLineAtOffset(MARGIN, currentY);
                }

                contentStream.showText(line);
                contentStream.newLineAtOffset(0, -LEADING);
                currentY -= LEADING;
            }

            contentStream.endText();
            contentStream.close();

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            document.save(out);
            return out.toByteArray();
        }
    }

    /**
     * Renders the cover letter as a simple DOCX file: one paragraph per
     * blank-line-separated block of text, using Apache POI.
     */
    public byte[] exportCoverLetterAsDocx(Long analysisId) throws IOException {
        String text = getCoverLetterTextOrThrow(analysisId);

        try (XWPFDocument document = new XWPFDocument()) {
            // Split on blank lines so paragraphs in the letter stay visually separated
            String[] paragraphsText = text.split("\\n\\s*\\n");

            for (String paraText : paragraphsText) {
                XWPFParagraph paragraph = document.createParagraph();
                XWPFRun run = paragraph.createRun();
                // Preserve single line breaks WITHIN a paragraph block
                String[] lines = paraText.split("\\n");
                for (int i = 0; i < lines.length; i++) {
                    run.setText(lines[i].trim());
                    run.setFontSize(11);
                    if (i < lines.length - 1) {
                        run.addBreak();
                    }
                }
                // Blank paragraph after each block for spacing
                document.createParagraph();
            }

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            document.write(out);
            return out.toByteArray();
        }
    }

    /**
     * Manual word-wrap: breaks `text` into a list of lines, each of which
     * fits within `maxWidth` when rendered in `font` at `fontSize`.
     * PDFBox gives us text width calculation but not automatic wrapping,
     * so we do it ourselves word by word.
     */
    private List<String> wrapTextToLines(String text, PDType1Font font, float fontSize, float maxWidth)
            throws IOException {
        List<String> lines = new ArrayList<>();

        // First split by the author's own paragraph breaks, so we don't lose formatting
        String[] rawParagraphs = text.split("\\n");

        for (String rawParagraph : rawParagraphs) {
            if (rawParagraph.isBlank()) {
                lines.add(""); // preserve blank line as an empty line in the PDF
                continue;
            }

            StringBuilder currentLine = new StringBuilder();
            for (String word : rawParagraph.split(" ")) {
                String candidate = currentLine.isEmpty() ? word : currentLine + " " + word;
                float width = font.getStringWidth(candidate) / 1000 * fontSize;

                if (width > maxWidth && !currentLine.isEmpty()) {
                    lines.add(currentLine.toString());
                    currentLine = new StringBuilder(word);
                } else {
                    currentLine = new StringBuilder(candidate);
                }
            }
            if (!currentLine.isEmpty()) {
                lines.add(currentLine.toString());
            }
        }

        return lines;
    }
}
