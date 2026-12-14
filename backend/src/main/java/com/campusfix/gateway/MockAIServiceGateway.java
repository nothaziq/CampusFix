package com.campusfix.gateway;

import com.campusfix.entity.AIAnalysis;
import com.campusfix.entity.Category;
import com.campusfix.entity.Priority;
import com.campusfix.exception.AIServiceException;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * A rule-based stand-in for the real AI. It counts keyword hits per category and picks the
 * best one, so the app, the tests and the demo all work without a network or an API key.
 * It is also the fallback when Gemini is unavailable (docs/decisions.md, decision 15).
 */
public class MockAIServiceGateway implements AIServiceGateway {

    private static final double NO_MATCH_CONFIDENCE = 0.30;
    private static final double ONE_HIT_CONFIDENCE = 0.65;
    private static final double TWO_HITS_CONFIDENCE = 0.80;
    private static final double MANY_HITS_CONFIDENCE = 0.90;
    private static final double TIE_CONFIDENCE = 0.50;
    private static final int MIN_PREFIX_LENGTH = 4;
    private static final int SUMMARY_LENGTH = 200;

    private static final Map<Category, List<String>> KEYWORDS = new EnumMap<>(Category.class);
    private static final List<String> CRITICAL_WORDS = List.of(
            "spark", "fire", "smoke", "burst", "flood", "wires", "stranger", "overflow");
    private static final List<String> HIGH_WORDS = List.of(
            "unsafe", "dead", "trip", "leak", "unknown", "broken", "night", "emergency");
    private static final List<String> LOW_WORDS = List.of(
            "request", "ask", "noise", "wobble", "slow", "dirty", "smell");

    /** Words that point so clearly at one category that a single hit counts double. */
    private static final Map<Category, List<String>> STRONG_KEYWORDS = new EnumMap<>(Category.class);
    private static final int STRONG_WEIGHT = 2;

    static {
        STRONG_KEYWORDS.put(Category.HVAC, List.of("ac", "hvac", "conditioner", "heater",
                "exhaust"));
        STRONG_KEYWORDS.put(Category.ELECTRICAL, List.of("breaker", "socket"));
        STRONG_KEYWORDS.put(Category.CLEANING, List.of("dustbin"));
        STRONG_KEYWORDS.put(Category.PLUMBING, List.of("overflow", "flush"));
        KEYWORDS.put(Category.ELECTRICAL, List.of("light", "lights", "socket", "switch",
                "switchboard", "wire", "wires", "power", "plug", "plugs", "breaker", "electric",
                "spark", "sparks", "sparking", "tube", "ceiling", "exit", "lit", "charger"));
        KEYWORDS.put(Category.PLUMBING, List.of("tap", "sink", "drain", "toilet", "flush",
                "pipe", "washroom", "leak", "clog", "clogged", "blocked", "pressure",
                "shower", "showers", "cooler", "supply"));
        KEYWORDS.put(Category.NETWORK_IT, List.of("wifi", "wi-fi", "internet", "network",
                "ethernet", "printer", "portal", "projector", "laptop", "laptops", "computer",
                "computers", "log", "login", "smart", "signal", "connect", "connection",
                "screen", "frozen"));
        KEYWORDS.put(Category.HVAC, List.of("air", "heating", "cooling", "ventilation", "hot",
                "warm", "split"));
        KEYWORDS.put(Category.FURNITURE, List.of("chair", "desk", "bench", "cupboard",
                "whiteboard", "bookshelf", "shelf", "table", "hinges", "furniture", "leg",
                "wobbles", "wobbling", "cabinet"));
        KEYWORDS.put(Category.CLEANING, List.of("dustbin", "clean", "cleaned", "dirty",
                "swept", "dust", "smell", "spilled", "crumbs", "sticky", "garbage", "trash",
                "mop", "sweep"));
        KEYWORDS.put(Category.SECURITY, List.of("lock", "gate", "cctv", "camera", "stranger",
                "latch", "theft", "stolen", "intruder", "unknown", "guard", "door"));
    }

    @Override
    public AIAnalysis analyze(String title, String description, Category studentCategory) {
        String text = join(title, description);
        if (text.isBlank()) {
            throw new AIServiceException("Cannot analyse a report with no title or description");
        }
        Set<String> words = new HashSet<>(Arrays.asList(text.split("[^a-z0-9-]+")));

        Map<Category, Integer> scores = new EnumMap<>(Category.class);
        for (Map.Entry<Category, List<String>> entry : KEYWORDS.entrySet()) {
            int strong = countHits(words, STRONG_KEYWORDS.getOrDefault(entry.getKey(), List.of()));
            scores.put(entry.getKey(), countHits(words, entry.getValue()) + STRONG_WEIGHT * strong);
        }

        int best = scores.values().stream().max(Integer::compare).orElse(0);
        List<Category> leaders = scores.entrySet().stream()
                .filter(e -> e.getValue() == best && best > 0)
                .map(Map.Entry::getKey)
                .toList();

        Category category = pick(leaders, studentCategory);
        double confidence = confidenceFor(best, leaders.size());
        return new AIAnalysis(category, priorityFor(words), confidence, summaryOf(title, description));
    }

    private static Category pick(List<Category> leaders, Category studentCategory) {
        if (leaders.isEmpty()) {
            return Category.OTHER;
        }
        if (studentCategory != null && leaders.contains(studentCategory)) {
            return studentCategory;
        }
        return leaders.get(0);
    }

    private static double confidenceFor(int hits, int leaders) {
        if (hits == 0) {
            return NO_MATCH_CONFIDENCE;
        }
        if (leaders > 1) {
            return TIE_CONFIDENCE;
        }
        if (hits == 1) {
            return ONE_HIT_CONFIDENCE;
        }
        return hits == 2 ? TWO_HITS_CONFIDENCE : MANY_HITS_CONFIDENCE;
    }

    private static Priority priorityFor(Set<String> words) {
        if (containsAny(words, CRITICAL_WORDS)) {
            return Priority.CRITICAL;
        }
        if (containsAny(words, HIGH_WORDS)) {
            return Priority.HIGH;
        }
        if (containsAny(words, LOW_WORDS)) {
            return Priority.LOW;
        }
        return Priority.MEDIUM;
    }

    private static int countHits(Set<String> words, List<String> keywords) {
        int hits = 0;
        for (String keyword : keywords) {
            if (matches(words, keyword)) {
                hits++;
            }
        }
        return hits;
    }

    private static boolean containsAny(Set<String> words, List<String> keywords) {
        return keywords.stream().anyMatch(k -> matches(words, k));
    }

    private static boolean matches(Set<String> words, String keyword) {
        if (words.contains(keyword)) {
            return true;
        }
        return keyword.length() >= MIN_PREFIX_LENGTH
                && words.stream().anyMatch(w -> w.startsWith(keyword));
    }

    private static String join(String title, String description) {
        String t = title == null ? "" : title;
        String d = description == null ? "" : description;
        return (t + " " + d).toLowerCase(Locale.ROOT).trim();
    }

    private static String summaryOf(String title, String description) {
        String t = title == null ? "" : title.trim();
        String d = description == null ? "" : description.trim();
        // A description that only repeats the title adds nothing, so it is left out (D-16).
        boolean repeatsTitle = d.equalsIgnoreCase(t);
        String text = t.isEmpty() ? d : d.isEmpty() || repeatsTitle ? t : t + ": " + d;
        return text.length() <= SUMMARY_LENGTH ? text : text.substring(0, SUMMARY_LENGTH);
    }
}