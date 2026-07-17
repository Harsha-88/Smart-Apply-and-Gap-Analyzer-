package com.smartapply.analyzer.service;

import com.smartapply.analyzer.dto.JobMatchResponse;
import com.smartapply.analyzer.dto.SkillGap;
import com.smartapply.analyzer.entity.JobAnalysis;
import com.smartapply.analyzer.entity.Resume;
import com.smartapply.analyzer.exception.ResourceNotFoundException;
import com.smartapply.analyzer.repository.JobAnalysisRepository;
import com.smartapply.analyzer.repository.ResumeRepository;
import com.smartapply.analyzer.util.LearningResourceMapper;
import com.smartapply.analyzer.util.SkillsDatabase;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

/**
 * Point #3 of the feature list:
 *  "Adding job matching that suggests relevant listings based on the
 *   skills and preferences extracted from the resume."
 *
 * This is the heart of the "Gap Analyzer": given an already-uploaded resume
 * and a pasted job description, it tells the user:
 *   - exactly what % their resume matches the JD
 *   - which required skills they DO have (matchedSkills)
 *   - which required skills they DON'T have (missingSkills), each paired
 *     with a free resource link to go learn it
 *
 * HOW THE SCORING WORKS (kept deliberately transparent, like a real ATS):
 *   - Both the resume and the job description are scanned with the SAME
 *     alias-aware SkillsDatabase, so "ReactJS" (resume) and "React.js" (JD)
 *     are recognized as the exact same skill instead of showing up as a
 *     false "missing" skill purely due to spelling differences.
 *   - The primary score is: (skills you have that the job also wants) /
 *     (total distinct skills the job asks for). This mirrors how real
 *     keyword-based ATS systems score a resume against a job posting.
 *   - If the job description doesn't mention any of our known skill
 *     keywords at all (rare, but possible for a very short/vague JD), we
 *     fall back to a general text-similarity score instead of always
 *     reporting a flat, unhelpful 0%.
 */
@Service
public class JobMatchingService {

    private final ResumeRepository resumeRepository;
    private final JobAnalysisRepository jobAnalysisRepository;

    // Common English "noise" words excluded from the fallback text-similarity
    // calculation, so the score reflects meaningful content words, not glue words.
    private static final Set<String> STOP_WORDS = Set.of(
            "the", "and", "for", "with", "you", "your", "are", "will", "have", "has",
            "this", "that", "from", "who", "our", "a", "an", "to", "of", "in", "on",
            "is", "as", "we", "or", "be", "at", "by", "it", "not", "can", "role",
            "job", "work", "team", "years", "experience", "skills", "looking"
    );

    public JobMatchingService(ResumeRepository resumeRepository,
                              JobAnalysisRepository jobAnalysisRepository) {
        this.resumeRepository = resumeRepository;
        this.jobAnalysisRepository = jobAnalysisRepository;
    }

    /**
     * Runs the full match: resume (by id) vs job description (raw text).
     * Saves the result as a JobAnalysis row (so it can be reused later when
     * generating the cover letter) and returns a client-friendly response.
     */
    public JobMatchResponse matchResumeToJob(Long resumeId, String jobDescription) {
        // 1. Fetch the previously-uploaded resume, or fail with a clear 404-style error
        Resume resume = resumeRepository.findById(resumeId)
                .orElseThrow(() -> new ResourceNotFoundException("No resume found with id: " + resumeId));

        // 2. Turn the resume's stored comma-separated skills back into a Set for comparison.
        //    These were already normalized to canonical skill names when the resume was
        //    first parsed (see SkillExtractionService + SkillsDatabase), so no further
        //    alias-handling is needed here -- "react.js" and "reactjs" already became "react".
        Set<String> resumeSkills = new TreeSet<>();

// Skills saved in DB
        if (resume.getExtractedSkills() != null && !resume.getExtractedSkills().isBlank()) {
            Arrays.stream(resume.getExtractedSkills().split(","))
                    .map(String::trim)
                    .map(String::toLowerCase)
                    .forEach(resumeSkills::add);
        }

// Scan complete resume again
        resumeSkills.addAll(
                SkillsDatabase.extractSkillsFromText(resume.getRawText())
        );

        // 3. Extract the skills mentioned in the job description using the SAME skill
        //    dictionary (same alias table), so we're always comparing canonical-to-canonical.
        Set<String> jobSkills = new TreeSet<>();

        SkillsDatabase.extractSkillsFromText(jobDescription)
                .stream()
                .map(String::trim)
                .map(String::toLowerCase)
                .forEach(jobSkills::add);

        // 4. Compute the overlap (matched) and the gap (missing)
        Set<String> matched = new TreeSet<>(resumeSkills);
        matched.retainAll(jobSkills); // keep only skills present in BOTH

        Set<String> missing = new TreeSet<>(jobSkills);
        missing.removeAll(resumeSkills); // keep only JD skills NOT in the resume

        // 5. Compute the match percentage
        double matchPercentage = calculateMatchPercentage(resume.getRawText(), jobDescription, matched, jobSkills);

        // 6. Persist this analysis so the Cover Letter step can reuse it without re-asking the user
        JobAnalysis analysis = new JobAnalysis(
                resumeId,
                jobDescription,
                String.join(",", matched),
                String.join(",", missing),
                matchPercentage
        );
        analysis = jobAnalysisRepository.save(analysis);

        // 7. Build the SkillGap list (missing skill + where to learn it)
        List<SkillGap> skillGaps = new ArrayList<>();
        for (String skill : missing) {
            skillGaps.add(new SkillGap(skill, LearningResourceMapper.resourceFor(skill)));
        }

        // 8. A simple, friendly verdict string based on the score
        String verdict = buildVerdict(matchPercentage);

        return new JobMatchResponse(
                analysis.getId(),
                matchPercentage,
                new ArrayList<>(matched),
                skillGaps,
                verdict
        );
    }

    /**
     * The primary scoring method: keyword overlap against everything the job
     * explicitly asks for. Falls back to a general text-similarity estimate
     * ONLY when the job description doesn't mention any recognizable skill
     * keywords at all (so we never just silently report 0%).
     */
    private double calculateMatchPercentage(String resumeRawText, String jobDescription,
                                            Set<String> matched, Set<String> jobSkills) {
        if (!jobSkills.isEmpty()) {
            double precision = (matched.size() * 100.0) / Math.max(1, jobSkills.size());

            double bonus = 0;

// Resume me extra relevant skills hain
            if (resumeRawText != null) {
                String text = resumeRawText.toLowerCase();

                if (text.contains("project"))
                    bonus += 5;

                if (text.contains("spring boot"))
                    bonus += 3;

                if (text.contains("mysql"))
                    bonus += 2;

                if (text.contains("docker"))
                    bonus += 2;

                if (text.contains("redis"))
                    bonus += 2;

                if (text.contains("rest api"))
                    bonus += 2;

                if (text.contains("github"))
                    bonus += 1;

                if (text.contains("git"))
                    bonus += 1;
            }

            double score = Math.min(100, precision + bonus);

            return Math.round(score * 100.0) / 100.0;
        }

        // Fallback: no known skill keywords detected in the JD at all --
        // estimate general content overlap instead of reporting a flat 0%.
        return textSimilarityFallback(resumeRawText, jobDescription);
    }

    /**
     * A rough content-similarity score (Jaccard overlap of meaningful words)
     * used only as a fallback when the job description contains none of our
     * known skill keywords. This keeps the match score meaningful even for
     * short/unusual job descriptions instead of defaulting to 0%.
     */
    private double textSimilarityFallback(String resumeText, String jobDescription) {
        Set<String> resumeWords = meaningfulWords(resumeText);
        Set<String> jobWords = meaningfulWords(jobDescription);

        if (jobWords.isEmpty()) {
            return 0.0;
        }

        Set<String> overlap = new HashSet<>(resumeWords);
        overlap.retainAll(jobWords);

        double raw = (overlap.size() * 10000.0) / jobWords.size();
        // Cap the fallback score at 60% -- it's an approximation, not a real
        // skill match, so we don't want it to look as authoritative as a
        // genuine keyword-based ATS score.
        return Math.min(60.0, Math.round(raw) / 100.0);
    }

    /**
     * Lowercases, strips punctuation, and removes stop-words/short tokens to get "real" content words.
     */
    private Set<String> meaningfulWords(String text) {
        if (text == null || text.isBlank()) {
            return Set.of();
        }
        String[] tokens = text.toLowerCase().split("[^a-z0-9+#.]+");
        Set<String> words = new HashSet<>();
        for (String token : tokens) {
            if (token.length() > 2 && !STOP_WORDS.contains(token) && !Pattern.matches("\\d+", token)) {
                words.add(token);
            }
        }
        return words;
    }

    /**
     * Turns a raw percentage into a short, human-friendly verdict.
     */
    private String buildVerdict(double percentage) {
        if (percentage >= 80)
            return "Excellent Match - your resume strongly aligns with this role.";

        if (percentage >= 65)
            return "Good Match - you meet most of the required skills.";

        if (percentage >= 45)
            return "Average Match - a few important skills are missing.";

        return "Weak Match - this role needs several additional skills.";
    }
}
