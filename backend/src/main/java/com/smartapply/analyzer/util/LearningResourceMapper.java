package com.smartapply.analyzer.util;

import java.util.Map;

/**
 * Answers the second half of the user's core question:
 * "match toh pata chal gaya, par MISSING skill kahan se seekhun?"
 * ("Ok I know what's missing, but where do I learn it?")
 *
 * For a curated set of popular skills we point to a specific, well-known
 * free resource. For anything else, we fall back to generating a
 * freeCodeCamp / YouTube search link so the user always gets *something*
 * actionable, never a dead end.
 */
public final class LearningResourceMapper {

    private LearningResourceMapper() {
    }

    /**
     * Hand-picked "best free resource" per skill. Keys MUST be lowercase to
     * match the lowercase skill names coming out of SkillsDatabase.
     */
    private static final Map<String, String> CURATED_RESOURCES = Map.ofEntries(
            Map.entry("java", "https://www.freecodecamp.org/news/learn-java-programming-course/"),
            Map.entry("spring boot", "https://spring.io/guides/gs/spring-boot"),
            Map.entry("python", "https://www.freecodecamp.org/learn/scientific-computing-with-python/"),
            Map.entry("javascript", "https://javascript.info/"),
            Map.entry("react", "https://react.dev/learn"),
            Map.entry("react.js", "https://react.dev/learn"),
            Map.entry("sql", "https://mode.com/sql-tutorial/"),
            Map.entry("mysql", "https://www.w3schools.com/mysql/"),
            Map.entry("docker", "https://docker-curriculum.com/"),
            Map.entry("kubernetes", "https://kubernetes.io/docs/tutorials/kubernetes-basics/"),
            Map.entry("aws", "https://aws.amazon.com/getting-started/"),
            Map.entry("git", "https://git-scm.com/book/en/v2"),
            Map.entry("rest api", "https://restfulapi.net/"),
            Map.entry("restful api", "https://restfulapi.net/"),
            Map.entry("data structures", "https://www.geeksforgeeks.org/data-structures/"),
            Map.entry("algorithms", "https://www.geeksforgeeks.org/fundamentals-of-algorithms/"),
            Map.entry("system design", "https://github.com/donnemartin/system-design-primer"),
            Map.entry("machine learning", "https://www.coursera.org/learn/machine-learning"),
            Map.entry("mongodb", "https://www.mongodb.com/docs/manual/tutorial/getting-started/"),
            Map.entry("html", "https://developer.mozilla.org/en-US/docs/Learn/HTML"),
            Map.entry("css", "https://developer.mozilla.org/en-US/docs/Learn/CSS")
    );

    /**
     * Returns the best free resource link we have for a skill. If we don't
     * have a curated one, we build a generic (still useful) search link.
     */
    public static String resourceFor(String skill) {
        String key = skill.toLowerCase().trim();
        if (CURATED_RESOURCES.containsKey(key)) {
            return CURATED_RESOURCES.get(key);
        }
        // Fallback: a YouTube search URL is always relevant, never a dead link.
        String query = key.replace(" ", "+");
        return "https://www.youtube.com/results?search_query=" + query + "+tutorial+for+beginners";
    }
}
