package com.smartapply.analyzer.service;

import com.smartapply.analyzer.dto.CoverLetterRequest;
import com.smartapply.analyzer.entity.JobAnalysis;
import com.smartapply.analyzer.entity.Resume;
import com.smartapply.analyzer.exception.ResourceNotFoundException;
import com.smartapply.analyzer.repository.JobAnalysisRepository;
import com.smartapply.analyzer.repository.ResumeRepository;
import org.springframework.stereotype.Service;

/**
 * Point #4 of the feature list:
 *  "Building an AI-powered cover letter generator that creates a custom
 *   cover letter tailored to each target job description."
 *
 * This service pulls together everything we already know (resume text,
 * job description, matched skills, missing skills) from a previously-run
 * JobAnalysis, builds a well-structured prompt, and asks the LLM to write
 * a tailored cover letter. The result is saved back onto that same
 * JobAnalysis row so it can be exported as PDF/DOCX afterwards.
 */
@Service
public class CoverLetterService {

    private final JobAnalysisRepository jobAnalysisRepository;
    private final ResumeRepository resumeRepository;
    private final LlmClientService llmClientService;

    public CoverLetterService(JobAnalysisRepository jobAnalysisRepository,
                               ResumeRepository resumeRepository,
                               LlmClientService llmClientService) {
        this.jobAnalysisRepository = jobAnalysisRepository;
        this.resumeRepository = resumeRepository;
        this.llmClientService = llmClientService;
    }

    /**
     * Generates (and saves) a cover letter for a previously-run job match analysis.
     *
     * @param request contains the analysisId plus optional personalization fields
     * @return the generated cover letter text
     */
    public String generateCoverLetter(CoverLetterRequest request) {

        // 1. Load the saved analysis (has JD + matched/missing skills already computed)
        JobAnalysis analysis = jobAnalysisRepository.findById(request.getAnalysisId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No analysis found with id: " + request.getAnalysisId()));

        // 2. Load the resume this analysis was based on (for extra context like education/experience)
        Resume resume = resumeRepository.findById(analysis.getResumeId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No resume found with id: " + analysis.getResumeId()));

        // 3. Build the two prompts we send to the LLM
        String systemPrompt = buildSystemPrompt();
        String userPrompt = buildUserPrompt(request, analysis, resume);

        // 4. Call the LLM
        String coverLetter = llmClientService.generateText(systemPrompt, userPrompt);

        // 5. Save it back onto the analysis so /api/export/... can turn it into PDF/DOCX later
        analysis.setCoverLetter(coverLetter);
        jobAnalysisRepository.save(analysis);

        return coverLetter;
    }

    /** Maximum characters of the candidate's raw resume text we pass to the LLM as grounding context. */
    private static final int MAX_RESUME_EXCERPT_CHARS = 2500;

    /**
     * Tells the LLM WHAT ROLE to play and, importantly, HOW to sound.
     * Kept generic and reusable across every request.
     *
     * The instructions here specifically target the two most common failure
     * modes of AI-written cover letters: (1) inventing facts not actually in
     * the resume, and (2) sounding like generic AI "corporate speak" instead
     * of a real person.
     */
    private String buildSystemPrompt() {
        return "You are a skilled human career writer who helps candidates write honest, " +
                "natural-sounding cover letters. You write the way a thoughtful person actually " +
                "talks about their own work -- plain, confident, specific -- never like a template " +
                "or a press release.\n\n" +
                "Hard rules you must always follow:\n" +
                "1. Use ONLY the resume facts given to you (education, experience, matched skills). " +
                "Never invent a company name, project, metric, certification, or skill that wasn't provided.\n" +
                "2. Do not use generic AI cliches such as 'I am thrilled to apply', 'I am a perfect fit', " +
                "'passionate about leveraging', 'dynamic professional', or 'in today's fast-paced world'. " +
                "Write like a real applicant, not a template.\n" +
                "3. Vary sentence length and structure -- avoid formulaic paragraphs that all sound alike.\n" +
                "4. When mentioning a skill gap, frame it honestly and positively (e.g. 'I'm currently " +
                "building hands-on experience with X'), never pretend the candidate already has it.\n" +
                "5. Keep it ATS-friendly: plain text, no special symbols/emojis, simple professional " +
                "vocabulary, no overly long or ornate sentences.\n" +
                "6. Aim for 250-320 words -- long enough to be substantive, short enough to actually get read.";
    }

    /**
     * Builds the actual task-specific prompt: injects the resume summary, job description,
     * and matched/missing skills we already computed, so the LLM has everything it needs
     * to write something genuinely tailored (not generic) and grounded only in real facts.
     */
    private String buildUserPrompt(CoverLetterRequest request, JobAnalysis analysis, Resume resume) {
        StringBuilder prompt = new StringBuilder();

        prompt.append("Write a cover letter using ONLY the real details below. ")
                .append("Do not add any skill, project, or experience that isn't mentioned here.\n\n");

        if (request.getApplicantName() != null && !request.getApplicantName().isBlank()) {
            prompt.append("Applicant name: ").append(request.getApplicantName()).append("\n");
        }
        if (request.getCompanyName() != null && !request.getCompanyName().isBlank()) {
            prompt.append("Target company: ").append(request.getCompanyName()).append("\n");
        }
        if (request.getRoleTitle() != null && !request.getRoleTitle().isBlank()) {
            prompt.append("Target role title: ").append(request.getRoleTitle()).append("\n");
        }

        prompt.append("\nCandidate's education: ").append(resume.getEducation());
        prompt.append("\nCandidate's experience summary: ").append(resume.getExperience());
        prompt.append("\nCandidate's skills that MATCH this job: ").append(analysis.getMatchedSkills());
        prompt.append("\nSkills the job wants that the candidate does not have yet: ")
                .append(analysis.getMissingSkills());

        // A short excerpt of the actual resume text gives the model real, specific
        // details (project names, tools, phrasing) to draw on -- this is what makes
        // the letter sound grounded and personal instead of generic and vague.
        String resumeExcerpt = truncate(resume.getRawText(), MAX_RESUME_EXCERPT_CHARS);
        prompt.append("\n\nRelevant excerpt from the candidate's actual resume (for grounding, do not quote verbatim):\n")
                .append(resumeExcerpt);

        prompt.append("\n\nJob description:\n").append(analysis.getJobDescription());

        prompt.append("\n\nWriting instructions: Output ONLY the final cover letter text -- no preamble, " +
                "no headers, no explanation, no markdown formatting. Open naturally by connecting the " +
                "candidate's real background to this specific role (not a generic greeting). Reference " +
                "2-3 of the matched skills with concrete relevance drawn from the resume excerpt above. " +
                "If there are missing skills, mention at most one, briefly and honestly, as something the " +
                "candidate is actively working on. Close with a simple, confident, non-cliche call to action.");

        return prompt.toString();
    }

    /** Keeps the resume excerpt within a safe prompt-size limit without cutting off mid-sentence too abruptly. */
    private String truncate(String text, int maxChars) {
        if (text == null) {
            return "";
        }
        if (text.length() <= maxChars) {
            return text;
        }
        return text.substring(0, maxChars) + "...";
    }
}
