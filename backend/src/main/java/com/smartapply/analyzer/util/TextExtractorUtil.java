package com.smartapply.analyzer.util;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.usermodel.IBodyElement;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;


/**
 * Handles pulling plain text OUT of an uploaded resume file.
 *
 * Supports:
 *  - .pdf  (via Apache PDFBox)
 *  - .docx (via Apache POI)
 *
 * This is the very first step of the whole pipeline: before we can extract
 * skills/education/experience, we need the resume as clean plain text.
 *
 * WHY THIS NEEDED IMPROVING: resumes made in tools like Canva or LaTeX/Overleaf
 * often use multi-column layouts (e.g. a sidebar for contact info/skills next
 * to a main column for experience). A naive text extraction reads the PDF in
 * raw "stream order", which can interleave the two columns line-by-line and
 * scramble the content. We fix this by sorting extracted text by its visual
 * (top-to-bottom, left-to-right) position instead. Word documents built with
 * tables (common for two-column resume templates) have a similar problem,
 * which we fix by walking the document body in order and reading table cells
 * explicitly, rather than relying on a plain text extractor that can skip them.
 */

public final class TextExtractorUtil {

    private TextExtractorUtil() {
    }

    /**
     * Reads the given uploaded file and returns its cleaned plain text content.
     *
     * @param file the multipart file uploaded via the REST API
     * @return extracted, cleaned plain text
     * @throws IOException              if the file can't be read
     * @throws IllegalArgumentException if the file type isn't supported
     */
    public static String extractText(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please upload a valid resume file.");
        }
        String fileName = file.getOriginalFilename();
        if (fileName == null) {
            throw new IllegalArgumentException("Uploaded file has no name.");
        }
        String lowerName = fileName.trim().toLowerCase();

        String rawText;
        if (lowerName.endsWith(".pdf")) {
            rawText = extractFromPdf(file.getInputStream());
        } else if (lowerName.endsWith(".docx")) {
            rawText = extractFromDocx(file.getInputStream());
        } else {
            throw new IllegalArgumentException(
                    "Unsupported file type: " + fileName + ". Please upload a .pdf or .docx file.");
        }

        if (rawText == null || rawText.isBlank()) {
            throw new IllegalArgumentException(
                    "Couldn't read any text from this file. If it's a scanned/image-only PDF, " +
                            "please upload a text-based resume instead.");
        }

        // All the whitespace/line-break/artifact cleanup lives in one shared place
        // so both PDF and DOCX text go through the exact same polishing step.
        return TextCleaner.clean(rawText);
    }

    /**
     * Extracts text from a PDF using Apache PDFBox.
     * `setSortByPosition(true)` makes PDFBox read text in visual reading order
     * (top-to-bottom, left-to-right) instead of raw internal stream order --
     * this is the single biggest fix for multi-column / Canva-style resumes,
     * where the raw stream order can otherwise interleave two side-by-side
     * columns into scrambled, meaningless lines.
     */
    private static String extractFromPdf(InputStream inputStream) throws IOException {
        try (PDDocument document = PDDocument.load(inputStream)) {

            // Check if the PDF is empty
            if (document.getNumberOfPages() == 0) {
                throw new IllegalArgumentException("The uploaded PDF is empty.");
            }

            PDFTextStripper stripper = new PDFTextStripper();

            // Read text in visual order (important for multi-column resumes)
            stripper.setSortByPosition(true);

            // Preserve line breaks and formatting as much as possible
            stripper.setAddMoreFormatting(true);

            String text = stripper.getText(document);

            if (text == null || text.isBlank()) {
                throw new IllegalArgumentException(
                        "No readable text found in the PDF. If this is a scanned/image-based resume, please upload a text-based PDF."
                );
            }

            return text.trim();
        }
    }

    /**
     * Extracts text from a Word .docx file using Apache POI.
     *
     * Instead of using XWPFWordExtractor (which can silently skip content that
     * lives inside tables -- common in two-column resume templates built in
     * Word), we manually walk the document's body elements IN ORDER and
     * extract both paragraphs and table cell text. This preserves the resume's
     * natural top-to-bottom reading order and doesn't lose sidebar content.
     */
    private static String extractFromDocx(InputStream inputStream) throws IOException {
        try (XWPFDocument document = new XWPFDocument(inputStream)) {
            StringBuilder text = new StringBuilder();

            for (IBodyElement element : document.getBodyElements()) {
                if (element instanceof XWPFParagraph paragraph) {
                    String paragraphText = paragraph.getText();

                    if (paragraphText != null && !paragraphText.isBlank()) {
                        text.append(paragraphText.trim()).append("\n\n");
                    }
                } else if (element instanceof XWPFTable table) {
                    text.append(extractTableText(table));
                }
            }

            return text.toString();
        }
    }

    /** Reads every cell of a Word table, row by row, so sidebar/two-column layouts aren't lost. */
    private static String extractTableText(XWPFTable table) {
        StringBuilder tableText = new StringBuilder();
        for (XWPFTableRow row : table.getRows()) {
            for (XWPFTableCell cell : row.getTableCells()) {
                String cellText = cell.getText();
                if (cellText != null && !cellText.isBlank()) {
                    tableText.append(cellText.trim()).append(" | ");

                }
            }
            tableText.append("\n");
        }
        return tableText.toString();
    }
}
