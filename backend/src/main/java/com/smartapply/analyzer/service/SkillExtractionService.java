package com.smartapply.analyzer.service;

import com.smartapply.analyzer.util.ResumeSectionExtractor;
import com.smartapply.analyzer.util.SkillsDatabase;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Takes raw (already-cleaned) resume text and pulls out structured
 * information from it:
 *   1. Skills      -> keyword/alias match against SkillsDatabase
 *   2. Education   -> finds the actual "Education" section and reads it
 *   3. Experience  -> years of experience if stated, otherwise a meaningful
 *                     summary built from projects/internships/hackathons
 *                     (so freshers don't just get a dead-end "Not mentioned")
 *
 * This is intentionally rule-based (not LLM-based) so results are fast,
 * free, deterministic, and easy to debug/extend.
 */
@Service
public class SkillExtractionService {

    // ---------------------------------------------------------------
    // Education patterns
    // ---------------------------------------------------------------

    // Recognized degree keywords, matched as WHOLE WORDS only (via \b) so we
    // never accidentally match a degree keyword hiding inside an unrelated
    // word (this was a real bug in a naive "contains" style search).
    private static final Pattern DEGREE_PATTERN = Pattern.compile(
            "(?i)\\b(b\\.?\\s?tech|bachelor of technology|b\\.?\\s?e\\.?|bachelor of engineering|" +
                    "m\\.?\\s?tech|master of technology|m\\.?\\s?e\\.?|master of engineering|" +
                    "bachelor(?:'s)?\\s+of\\s+\\w+(?:\\s+\\w+)?|master(?:'s)?\\s+of\\s+\\w+(?:\\s+\\w+)?|" +
                    "mba|bca|mca|b\\.?sc\\.?|m\\.?sc\\.?|phd|ph\\.d\\.?|" +
                    "higher secondary|senior secondary|12th|10th|ssc|hsc)\\b"
    );

    // Lines that mention an institution, even without a degree keyword right next to them
    private static final Pattern INSTITUTION_PATTERN = Pattern.compile(
            "(?i)\\b(university|college|institute|polytechnic|school)\\b"
    );

    // ---------------------------------------------------------------
    // Experience patterns
    // ---------------------------------------------------------------

    // "3 years", "3+ years", "3.5 years of experience" -- word-boundary safe
    private static final Pattern EXPERIENCE_YEARS_PATTERN = Pattern.compile(
            "(?i)\\b(\\d+(?:\\.\\d+)?)\\+?\\s*(?:years?|yrs?)\\b"
    );

    public List<String> extractSkills(String resumeText) {
        return new ArrayList<>(SkillsDatabase.extractSkillsFromText(resumeText));
    }

    // =================================================================
    // EDUCATION
    // =================================================================

    /**
     * Extracts education details using a two-step strategy:
     *   1. Try to find an actual "Education" section in the resume and read
     *      its content directly -- this is by far the most reliable source.
     *   2. If no such section exists (some resumes skip the header), fall
     *      back to scanning the WHOLE resume for lines that contain a real
     *      degree keyword as a whole word (never a partial/random match).
     *
     * Returns "Not clearly mentioned" only if neither strategy finds anything.
     */
    public String extractEducation(String resumeText) {
        if (resumeText == null || resumeText.isBlank()) {
            return "Not clearly mentioned";
        }

        // Strategy 1: dedicated "Education" section
        String sectionBody = ResumeSectionExtractor.extractSection(
                resumeText,
                List.of("education", "academic background", "academic qualifications", "academic details")
        );

        if (!sectionBody.isBlank()) {
            String cleaned = summarizeEducationLines(sectionBody);
            if (!cleaned.isBlank()) {
                return cleaned;
            }
        }

        // Strategy 2: fallback -- scan the whole resume for real degree keywords only
        List<String> fallbackMatches = new ArrayList<>();
        Matcher matcher = DEGREE_PATTERN.matcher(resumeText);
        while (matcher.find() && fallbackMatches.size() < 4) {
            // Grab a little context around the match (same line) instead of just the keyword
            String line = extractLineContaining(resumeText, matcher.start());
            if (line != null && !fallbackMatches.contains(line)) {
                fallbackMatches.add(line);
            }
        }

        if (fallbackMatches.isEmpty()) {
            return "Not clearly mentioned";
        }
        return String.join(" | ", fallbackMatches);
    }

    /**
     * Given the raw text of an "Education" section, keeps only the lines that
     * actually look like education content (a degree keyword OR an institution
     * name), so stray unrelated text that leaked into the section boundary
     * doesn't get reported as someone's education.
     */
    private String summarizeEducationLines(String sectionBody) {
        List<String> relevantLines = new ArrayList<>();

        for (String line : sectionBody.split("\n")) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            boolean looksLikeEducation = DEGREE_PATTERN.matcher(trimmed).find()
                    || INSTITUTION_PATTERN.matcher(trimmed).find()
                    || trimmed.matches(".*(19|20)\\d{2}.*"); // contains a plausible graduation year

            if (looksLikeEducation && relevantLines.size() < 5) {
                relevantLines.add(trimmed);
            }
        }

        // If the whole section looked relevant but our line-level filter was too
        // strict (e.g. a resume just lists "XYZ University" with no other keyword
        // on a bare line), fall back to the first couple of non-empty lines of
        // the section rather than returning nothing.
        if (relevantLines.isEmpty()) {
            for (String line : sectionBody.split("\n")) {
                String trimmed = line.trim();
                if (!trimmed.isEmpty() && relevantLines.size() < 3) {
                    relevantLines.add(trimmed);
                }
            }
        }

        return String.join(" | ", relevantLines);
    }

    /** Finds the full line of text that contains the character at `position` in `fullText`. */
    private String extractLineContaining(String fullText, int position) {
        int lineStart = fullText.lastIndexOf('\n', position) + 1;
        int lineEnd = fullText.indexOf('\n', position);
        if (lineEnd == -1) {
            lineEnd = fullText.length();
        }
        String line = fullText.substring(lineStart, lineEnd).trim();
        return line.isEmpty() ? null : line;
    }

    // =================================================================
    // EXPERIENCE
    // =================================================================

    /**
     * Extracts a meaningful experience summary using a layered strategy:
     *   1. If the resume states explicit years ("2 years", "3+ yrs"), report the largest figure found.
     *   2. Otherwise, look for real signals of hands-on experience even for a
     *      fresher: PROJECTS, INTERNSHIPS, HACKATHONS, and FREELANCE sections,
     *      and summarize how many entries were found in each -- this is far
     *      more useful to a student than a flat "Fresher / Not mentioned".
     *   3. Only if NONE of the above produce anything do we fall back to
     *      "Fresher / Not mentioned".
     */
    public String extractExperience(String resumeText) {
        if (resumeText == null || resumeText.isBlank()) {
            return "Fresher / Not mentioned";
        }


        // Strategy 1: explicit "X years" statement anywhere in the resume
        String explicitYears = findExplicitYearsOfExperience(resumeText);
        if (explicitYears != null) {
            return explicitYears;
        }

        // Strategy 2: fresher-friendly signals -- projects / internships / hackathons / freelance
        List<String> signals = new ArrayList<>();

        int projectCount = sectionEntryCount(resumeText, List.of("projects", "personal projects", "academic projects"));
        if (projectCount > 0) {
            signals.add(projectCount + (projectCount == 1 ? " project" : " projects"));
        }

        int internshipCount = sectionEntryCount(resumeText, List.of("internship", "internships"));
        if (internshipCount > 0) {
            signals.add(internshipCount + (internshipCount == 1 ? " internship" : " internships"));
        }

        int hackathonCount = sectionEntryCount(resumeText, List.of("hackathons"));
        if (hackathonCount == 0 && containsWholeWord(resumeText, "hackathon")) {
            hackathonCount = 1; // mentioned but not as its own section -- still worth noting
        }
        if (hackathonCount > 0) {
            signals.add(hackathonCount + (hackathonCount == 1 ? " hackathon" : " hackathons"));
        }
        int certificationCount = sectionEntryCount(
                resumeText,
                List.of("certifications", "certification", "licenses", "courses")
        );

        if (certificationCount > 0) {
            signals.add(certificationCount + (certificationCount == 1
                    ? " certification"
                    : " certifications"));
        }

        int publicationCount = sectionEntryCount(
                resumeText,
                List.of("publications", "research", "research paper", "paper")
        );

        if (publicationCount > 0) {
            signals.add(publicationCount + (publicationCount == 1
                    ? " research paper"
                    : " research papers"));
        }

        int leadershipCount = sectionEntryCount(
                resumeText,
                List.of("leadership", "positions of responsibility", "volunteer", "volunteering")
        );

        if (leadershipCount > 0) {
            signals.add("leadership experience");
        }

        if (containsWholeWord(resumeText, "freelance") || containsWholeWord(resumeText, "freelancer")) {
            signals.add("freelance work");
        }

        // A generic "Work Experience"/"Experience" section with content, but no explicit year count
        int workExperienceCount = sectionEntryCount(resumeText, List.of("experience", "work experience", "professional experience"));
        if (workExperienceCount > 0 && signals.isEmpty()) {
            signals.add(workExperienceCount + " role" + (workExperienceCount == 1 ? "" : "s") + " listed");
        }

        if (!signals.isEmpty()) {
            return "Fresher with hands-on experience: " + String.join(", ", signals);
        }

        // Strategy 3: genuinely nothing found
        return "Fresher / Not mentioned";
    }

    /** Scans the WHOLE resume (not just one section) for the largest "X years" figure mentioned. */
    private String findExplicitYearsOfExperience(String resumeText) {
        Matcher matcher = EXPERIENCE_YEARS_PATTERN.matcher(resumeText);
        double maxYears = -1;

        while (matcher.find()) {
            try {
                double years = Double.parseDouble(matcher.group(1));
                // Sanity check: ignore absurd values that are almost certainly false
                // positives (e.g. a phone number or a percentage caught by the regex)
                if (years > maxYears && years <= 50) {
                    maxYears = years;
                }
            } catch (NumberFormatException ignored) {
                // Skip anything that doesn't parse cleanly as a number
            }
        }

        if (maxYears < 0) {
            return null;
        }
        return maxYears + (maxYears == 1 ? " year" : " years");
    }

    /** Counts how many distinct entries a given section (by any of its possible header names) contains. */
    private int sectionEntryCount(String resumeText, List<String> sectionHeaders) {
        String sectionBody = ResumeSectionExtractor.extractSection(resumeText, sectionHeaders);
        if (sectionBody.isBlank()) {
            return 0;
        }
        return ResumeSectionExtractor.countEntries(sectionBody);
    }

    /** Simple whole-word contains check (case-insensitive), used for one-off keyword signals. */
    private boolean containsWholeWord(String text, String word) {
        return Pattern.compile("(?i)\\b" + Pattern.quote(word) + "\\b").matcher(text).find();
    }
}
