package com.smartapply.analyzer.util;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A curated database of known skills, PLUS the many different ways people
 * actually write them on a resume or in a job description.
 *
 * WHY a hardcoded list instead of calling an LLM for skill extraction?
 *  - It's instant, free, deterministic, and 100% explainable (no "AI black box"
 *    guessing which skills you have).
 *  - Resume <-> Job matching is done by simple, transparent keyword overlap,
 *    which is exactly the kind of "why doesn't my resume match" clarity
 *    students need. The LLM is reserved for the creative part: the cover letter.
 *
 * HOW ALIASES WORK
 * Every skill has ONE canonical name (what we report back to the user, e.g.
 * "react") and a list of surface forms/aliases that should all be recognized
 * as that same skill (e.g. "react", "react.js", "reactjs", "react js").
 * Without this, a resume that says "ReactJS" and a job description that says
 * "React.js" would be treated as two DIFFERENT skills and wrongly show up
 * as "you're missing React" even though the candidate clearly has it.
 *
 * HOW WE AVOID FALSE MATCHES (the "java" vs "javascript" bug)
 * A naive `text.contains("java")` would also match inside "javascript",
 * wrongly crediting someone with Java just because they wrote JavaScript.
 * We fix this with a word-boundary-aware regex: a skill only counts as
 * found if it's not glued onto other letters/digits on either side.
 */
public final class SkillsDatabase {

    private SkillsDatabase() {
    }

    /**
     * canonical skill name -> list of surface forms that should map to it.
     * The canonical name itself does NOT need to be repeated in its own
     * alias list -- it's always checked automatically.
     *
     * Keys (canonical names) are what gets returned to the user, so they're
     * written in a clean, readable form (proper capitalization-independent,
     * since everything is lowercased when displayed/compared).
     */
    private static final Map<String, List<String>> SKILL_ALIASES = buildSkillAliases();

    private static Map<String, List<String>> buildSkillAliases() {
        Map<String, List<String>> map = new LinkedHashMap<>();

        // ---------------- Programming languages ----------------
        map.put("java", List.of());
        map.put("python", List.of());
        map.put("javascript", List.of("js", "java script"));
        map.put("typescript", List.of("ts"));
        map.put("c++", List.of("cpp"));
        map.put("c#", List.of("csharp", "c sharp"));
        map.put("c", List.of());
        map.put("go", List.of("golang"));
        map.put("rust", List.of());
        map.put("kotlin", List.of());
        map.put("swift", List.of());
        map.put("php", List.of());
        map.put("ruby", List.of());
        map.put("scala", List.of());
        map.put("r", List.of());

        // ---------------- Backend frameworks ----------------
        map.put("spring boot", List.of("springboot", "spring-boot"));
        map.put("spring", List.of("spring framework"));
        map.put("spring mvc", List.of(
                "springmvc",
                "mvc",
                "model view controller"
        ));
        map.put("hibernate", List.of(
                "hibernate orm",
                "spring data jpa",
                "jpa",
                "hibernate framework"
        ));
        map.put("django", List.of());
        map.put("flask", List.of());
        map.put("fastapi", List.of("fast api"));
        map.put("express", List.of("express.js", "expressjs"));
        map.put("node.js", List.of("nodejs", "node js", "node"));
        map.put("nestjs", List.of("nest.js", "nest js"));
        map.put(".net", List.of("dotnet", "dot net", "asp.net", "aspnet"));
        map.put("laravel", List.of());
        map.put("ruby on rails", List.of("rails", "ror"));

        // ---------------- Frontend ----------------
        map.put("react", List.of("react.js", "reactjs", "react js"));
        map.put("angular", List.of("angular.js", "angularjs"));
        map.put("vue", List.of("vue.js", "vuejs", "vue js"));
        map.put("next.js", List.of("nextjs", "next js"));
        map.put("html", List.of("html5"));
        map.put("css", List.of("css3"));
        map.put("tailwind css", List.of("tailwind", "tailwindcss"));
        map.put("bootstrap", List.of());
        map.put("redux", List.of());
        map.put("jquery", List.of());
        map.put("react native", List.of("reactnative"));
        map.put("flutter", List.of());

        // ---------------- Databases ----------------
        map.put("sql", List.of(
                "mysql",
                "my sql",
                "postgresql",
                "postgres",
                "sqlite",
                "sql server",
                "oracle database",
                "database"
        ));
        map.put("postgresql", List.of("postgres", "postgre sql"));
        map.put("mongodb", List.of("mongo db", "mongo"));
        map.put("sqlite", List.of("sql lite"));
        map.put("oracle", List.of("oracle db"));
        map.put("sql server", List.of("mssql", "ms sql"));
        map.put("redis", List.of());
        map.put("cassandra", List.of());
        map.put("dynamodb", List.of("dynamo db"));
        map.put("sql", List.of());
        map.put("nosql", List.of("no sql"));

        // ---------------- Cloud & DevOps ----------------
        map.put("aws", List.of("amazon web services"));
        map.put("azure", List.of("microsoft azure"));
        map.put("gcp", List.of("google cloud", "google cloud platform"));
        map.put("docker", List.of(
                "docker compose",
                "docker-compose"
        ));
        map.put("kubernetes", List.of("k8s"));
        map.put("jenkins", List.of());
        map.put("ci/cd", List.of("cicd", "ci cd", "continuous integration"));
        map.put("terraform", List.of());
        map.put("ansible", List.of());
        map.put("linux", List.of());
        map.put("nginx", List.of());
        map.put("apache", List.of("apache server"));
        map.put("github actions", List.of());

        // ---------------- APIs & tools ----------------
        map.put("rest api", List.of(
                "rest",
                "restful",
                "rest api",
                "rest apis",
                "restful api",
                "restful apis",
                "rest service",
                "rest services",
                "api development"
        ));
        map.put("graphql", List.of("graph ql"));
        map.put("grpc", List.of("g rpc"));
        map.put("soap", List.of());
        map.put("microservices", List.of("micro services", "microservice"));
        map.put("git", List.of());
        map.put("github", List.of(
                "github.com"
        ));
        map.put("gitlab", List.of());
        map.put("bitbucket", List.of());
        map.put("postman", List.of());
        map.put("swagger", List.of("openapi", "open api"));
        map.put("maven", List.of(
                "apache maven"
        ));
        map.put("gradle", List.of());
        map.put("jira", List.of());
        map.put("confluence", List.of());

        // ---------------- Testing ----------------
        map.put("junit", List.of("j unit"));
        map.put("mockito", List.of());
        map.put("selenium", List.of());
        map.put("cypress", List.of());
        map.put("jest", List.of());
        map.put("testng", List.of("test ng"));
        map.put("unit testing", List.of());

        // ---------------- Data / ML ----------------
        map.put("machine learning", List.of("ml"));
        map.put("deep learning", List.of("dl"));
        map.put("tensorflow", List.of("tensor flow"));
        map.put("pytorch", List.of("py torch"));
        map.put("pandas", List.of());
        map.put("numpy", List.of("num py"));
        map.put("scikit-learn", List.of("sklearn", "scikit learn"));
        map.put("data analysis", List.of());
        map.put("data structures", List.of("dsa", "data structure"));
        map.put("algorithms", List.of("algorithm"));
        map.put("nlp", List.of("natural language processing"));
        map.put("computer vision", List.of());
        map.put("llm", List.of("large language model", "large language models"));
        map.put("generative ai", List.of("genai", "gen ai"));
        map.put("prompt engineering", List.of());
        map.put("power bi", List.of("powerbi"));
        map.put("tableau", List.of());
        map.put("excel", List.of("ms excel", "microsoft excel"));

        // ---------------- Messaging / architecture ----------------
        map.put("kafka", List.of("apache kafka"));
        map.put("rabbitmq", List.of("rabbit mq"));
        map.put("websocket", List.of("websockets", "web socket"));
        map.put("oauth", List.of("oauth2", "oauth 2.0"));
        map.put("jwt", List.of(
                "json web token",
                "jwt authentication",
                "bearer token"
        ));
        map.put("system design", List.of());

        // ---------------- Mobile ----------------
        map.put("android", List.of());
        map.put("ios", List.of());

        // ---------------- Soft / general professional skills ----------------
        map.put("communication", List.of());
        map.put("leadership", List.of());
        map.put("teamwork", List.of("team work"));
        map.put("problem solving", List.of());
        map.put("project management", List.of());
        map.put("agile", List.of());
        map.put("scrum", List.of());
        map.put("time management", List.of());
        map.put("critical thinking", List.of());
        map.put("collaboration", List.of());
        map.put("presentation skills", List.of());

        return map;
    }

    /** Read-only view of every canonical skill name we know about (sorted, no aliases). */
    public static List<String> allSkills() {
        return SKILL_ALIASES.keySet().stream().sorted().toList();
    }

    /**
     * Scans the given free-text (resume text OR job description text) and
     * returns every known skill that appears in it -- matched against the
     * canonical name AND all of its known aliases, using word-boundary-safe
     * matching so "java" never wrongly matches inside "javascript" (and
     * similar false-positive traps).
     *
     * Returned as a sorted TreeSet of CANONICAL names only, so "ReactJS" and
     * "React.js" in the same resume both collapse to a single "react" entry
     * instead of showing up as two separate (duplicate) skills.
     */
    public static Set<String> extractSkillsFromText(String text) {
        Set<String> found = new TreeSet<>();
        if (text == null || text.isBlank()) {
            return found;
        }
        String lowerText = text.toLowerCase();

        for (Map.Entry<String, List<String>> entry : SKILL_ALIASES.entrySet()) {
            String canonical = entry.getKey();

            if (containsWholeToken(lowerText, canonical)) {
                found.add(canonical);
                continue; // no need to check aliases, already found
            }

            for (String alias : entry.getValue()) {
                if (containsWholeToken(lowerText, alias)) {
                    found.add(canonical);
                    break;
                }
            }
        }
        return found;
    }

    /**
     * Checks whether `token` appears in `text` as a whole word/phrase --
     * i.e. not glued onto other letters or digits on either side.
     *
     * We deliberately do NOT require a strict regex \b word boundary on both
     * sides, because tokens like "c++", "c#", ".net" contain characters that
     * \b handles inconsistently. Instead we manually check the characters
     * immediately before/after every match: if they're letters or digits,
     * it's a false partial match (like "java" inside "javascript") and we
     * reject it; anything else (space, punctuation, start/end of string) is
     * a valid boundary.
     */
    private static boolean containsWholeToken(String lowerText, String token) {
        Pattern pattern = Pattern.compile(Pattern.quote(token));
        Matcher matcher = pattern.matcher(lowerText);

        while (matcher.find()) {
            int start = matcher.start();
            int end = matcher.end();

            boolean validStart = (start == 0) || !isWordChar(lowerText.charAt(start - 1));
            boolean validEnd = (end == lowerText.length()) || !isWordChar(lowerText.charAt(end));

            if (validStart && validEnd) {
                return true;
            }
        }
        return false;
    }

    private static boolean isWordChar(char c) {
        return Character.isLetterOrDigit(c);
    }
}
