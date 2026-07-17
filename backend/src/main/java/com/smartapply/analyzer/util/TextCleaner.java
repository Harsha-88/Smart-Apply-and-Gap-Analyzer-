package com.smartapply.analyzer.util;

import java.util.regex.Pattern;

/**
 * Cleans up the raw text we pull out of a PDF/DOCX file.
 *
 * Real-world resumes (especially ones made in Canva, or exported from
 * Word/Overleaf) often extract with messy artifacts:
 *   - words broken across lines by column layouts ("Java Sprin\ngBoot")
 *   - repeated blank lines from empty table cells / text boxes
 *   - multiple spaces where a table/column boundary used to be
 *   - stray non-printable / control characters
 *
 * This class fixes all of that in one place, so both the PDF path and the
 * DOCX path in {@link TextExtractorUtil} can share the exact same cleanup
 * logic instead of duplicating it.
 */
public final class TextCleaner {

    private TextCleaner() {
    }

    // Matches 3 or more blank/whitespace-only lines in a row
    private static final Pattern EXCESS_BLANK_LINES = Pattern.compile("\\n{3,}");

    // Matches 2 or more spaces/tabs in a row (but not newlines)
    private static final Pattern EXCESS_SPACES = Pattern.compile("[ \\t]{2,}");

    // Matches control characters that sometimes sneak in from PDF fonts
    // (keeps \n and \t, strips everything else below 0x20, plus the 0x7F DEL char)
    private static final Pattern CONTROL_CHARS = Pattern.compile("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F\\x7F]");

    // Matches a hyphen at the very end of a line followed by a lowercase letter
    // on the next line -- classic sign of a word that got wrapped mid-word
    // by column layout ("develop-\nment" -> "development").
    private static final Pattern WRAPPED_HYPHEN = Pattern.compile("(\\w)-\\n(\\p{Ll})");
    private static final Pattern BROKEN_WORD = Pattern.compile("([A-Za-z])\\n([a-z])");
    /**
     * Runs the full cleanup pipeline on raw extracted text.
     */
    public static String clean(String rawText) {
        if (rawText == null || rawText.isBlank()) {
            return "";
        }

        String text = rawText;

        // 1. Normalize all line-ending styles (Windows/Mac) to a single "\n"
        text = text.replace("\r\n", "\n").replace("\r", "\n");

        // 2. Strip stray control/non-printable characters
        text = CONTROL_CHARS.matcher(text).replaceAll("");

        // 3. Re-join words that were broken across a line by a layout column
        //    e.g. "Spring-\nBoot" -> "SpringBoot" (only when hyphen + line-break
        //    + lowercase letter, so we don't touch real compound words like "well-known")
        text = WRAPPED_HYPHEN.matcher(text).replaceAll("$1$2");
        text = BROKEN_WORD.matcher(text).replaceAll("$1$2");
        // 4. Collapse runs of spaces/tabs (leftover from column/table gaps) into one space
        text = EXCESS_SPACES.matcher(text).replaceAll(" ");
// Remove spaces before punctuation
        text = text.replaceAll("\\s+([,.;:])", "$1");
        // 5. Trim trailing spaces on every line
        text = text.lines()
                .map(String::stripTrailing)
                .reduce((a, b) -> a + "\n" + b)
                .orElse("");

        // 6. Collapse 3+ blank lines down to a single blank line (max 2 newlines)
        text = EXCESS_BLANK_LINES.matcher(text).replaceAll("\n\n");
// Remove duplicate separator artifacts
        text = text.replaceAll("\\|\\s*\\|+", "|");
        text = text.replaceAll("\\n\\s*\\n\\s*\\n+", "\n\n");
        return text.trim();
    }
}
