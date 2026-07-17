package com.smartapply.analyzer.util;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Most resumes are organized into clearly labelled sections: "EDUCATION",
 * "EXPERIENCE", "PROJECTS", "SKILLS", "INTERNSHIPS", etc. -- usually as a
 * short line on its own, often in caps or bold (bold is lost once we've
 * extracted plain text, but the short standalone line pattern remains).
 *
 * This helper finds a target section by name and returns just the text
 * that belongs to it (up until the next recognizable section starts).
 * That's far more reliable than scanning the WHOLE resume with generic
 * keyword regexes, which tends to pick up unrelated stray text.
 */
public final class ResumeSectionExtractor {

    private ResumeSectionExtractor() {
    }

    /** Section header names we recognize as "the start of a new section", used as stop-points. */
    private static final List<String> ALL_SECTION_HEADERS = List.of(
            "education", "academic background", "academic qualifications", "academic details",
            "experience", "work experience", "professional experience", "employment history",
            "internship", "internships",
            "projects", "personal projects", "academic projects",
            "skills", "technical skills", "skill set", "core competencies",
            "certifications", "certificates", "achievements", "accomplishments",
            "hackathons", "extracurricular", "extra curricular activities",
            "summary", "objective", "profile", "about me",
            "publications", "awards", "languages", "hobbies", "interests", "references"
    );

    /**
     * Looks for a line that (once trimmed and lowercased) matches one of the
     * given target header names, then returns everything AFTER that line up
     * until the next section header (or end of document).
     *
     * @param resumeText   the full cleaned resume text
     * @param targetHeaders which header name(s) count as "this is the section we want"
     *                      (e.g. List.of("education", "academic background"))
     * @return the section's body text, or an empty string if no matching header was found
     */
    public static String extractSection(String resumeText, List<String> targetHeaders) {
        if (resumeText == null || resumeText.isBlank()) {
            return "";
        }

        String[] lines = resumeText.split("\n");
        int startIndex = -1;

        // Step 1: find the line that IS one of our target section headers.
        // We require the line to be short (a real header, not a paragraph that
        // happens to contain the word) and to closely match a known header name.
        for (int i = 0; i < lines.length; i++) {
            String normalized = normalizeHeaderLine(lines[i]);
            if (normalized.isEmpty() || normalized.length() > 40) {
                continue; // too long to plausibly be a section header
            }
            for (String header : targetHeaders) {
                if (normalized.equals(header) || normalized.startsWith(header)) {
                    startIndex = i;
                    break;
                }
            }
            if (startIndex != -1) break;
        }

        if (startIndex == -1) {
            return ""; // no such section found
        }

        // Step 2: find where the NEXT section starts (any header, not just our target one)
        int endIndex = lines.length;
        for (int i = startIndex + 1; i < lines.length; i++) {
            String normalized = normalizeHeaderLine(lines[i]);
            if (normalized.isEmpty() || normalized.length() > 40) {
                continue;
            }
            boolean isAnotherSectionHeader = ALL_SECTION_HEADERS.stream()
                    .anyMatch(h -> normalized.equals(h) || normalized.startsWith(h));
            if (isAnotherSectionHeader) {
                endIndex = i;
                break;
            }
        }

        StringBuilder section = new StringBuilder();
        for (int i = startIndex + 1; i < endIndex; i++) {
            if (!lines[i].isBlank()) {
                section.append(lines[i].trim()).append("\n");
            }
        }
        return section.toString().trim();
    }

    /** Lowercases + strips punctuation/decoration so "== EDUCATION ==" and "Education:" both normalize to "education". */
    private static String normalizeHeaderLine(String line) {
        String cleaned = line.toLowerCase().trim();
        cleaned = cleaned.replaceAll("[^a-z ]", " "); // strip colons, dashes, bullets, numbers...
        cleaned = cleaned.replaceAll("\\s+", " ").trim();
        return cleaned;
    }

    /** Counts roughly how many distinct bullet points / entries a section has (used for experience heuristics). */
    public static int countEntries(String sectionText) {
        if (sectionText == null || sectionText.isBlank()) {
            return 0;
        }
        Pattern bulletLine = Pattern.compile("(?m)^\\s*([-•*▪●o]|\\d+[.)])\\s+.+");
        Matcher matcher = bulletLine.matcher(sectionText);
        int count = 0;
        while (matcher.find()) {
            count++;
        }
        // If the section has no bullet characters at all (some resumes just use
        // plain lines), fall back to counting non-empty lines as a rough proxy.
        if (count == 0) {
            count = (int) sectionText.lines().filter(l -> !l.isBlank()).count();
        }
        return count;
    }
}
