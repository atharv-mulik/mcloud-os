package com.mcloud.cad;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Rule 6.10: Extract part number, revision, and part name from CAD/drawing filename.
 */
public final class CadFilenameParser {

    private static final Pattern PART_NUMBER_PATTERN = Pattern.compile("([A-Z]{2,}[_-]\\d{3,})");
    private static final Pattern REVISION_PATTERN = Pattern.compile("\\bREV[-_\\s]?([A-Z0-9]+)\\b", Pattern.CASE_INSENSITIVE);

    private CadFilenameParser() {}

    public record ParsedFilename(String partNumber, String revision, String partName) {}

    public static ParsedFilename parse(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return new ParsedFilename("AUTO-NEW", "Rev A", "Uploaded Part");
        }
        String base = fileName.replaceAll("\\.[^.]+$", "");

        String partNumber = "AUTO-NEW";
        Matcher pnMatcher = PART_NUMBER_PATTERN.matcher(base);
        if (pnMatcher.find()) {
            partNumber = pnMatcher.group(1);
            base = base.replace(partNumber, " ");
        }

        String revision = "Rev A";
        String spaced = base.replace('_', ' ').replace('-', ' ');
        Matcher revMatcher = REVISION_PATTERN.matcher(spaced);
        if (revMatcher.find()) {
            revision = "Rev " + revMatcher.group(1).toUpperCase();
            base = spaced.replace(revMatcher.group(0), " ");
        }

        String[] tokens = base.split("[_\\-\\s]+");
        List<String> words = new ArrayList<>();
        for (String t : tokens) {
            if (!t.isBlank() && !t.matches("\\d+")) {
                words.add(Character.toUpperCase(t.charAt(0)) + t.substring(1).toLowerCase());
            }
        }
        String partName = "Uploaded Part";
        if (words.size() >= 2) {
            partName = words.get(words.size() - 2) + " " + words.get(words.size() - 1);
        } else if (words.size() == 1) {
            partName = words.get(0);
        }

        return new ParsedFilename(partNumber, revision, partName);
    }

    /**
     * Advances Rev A -> Rev B ... Rev Z -> Rev AA (Section 10.3 #6).
     */
    public static String nextRevision(String currentRevision) {
        if (currentRevision == null || currentRevision.isBlank()) {
            return "Rev B";
        }
        String token = currentRevision.replaceFirst("(?i)^Rev\\s*", "").trim().toUpperCase();
        if (token.isEmpty() || !token.matches("[A-Z]+")) {
            return "Rev B";
        }
        char[] chars = token.toCharArray();
        for (int i = chars.length - 1; i >= 0; i--) {
            if (chars[i] < 'Z') {
                chars[i]++;
                return "Rev " + new String(chars);
            }
            chars[i] = 'A';
        }
        return "Rev A" + new String(chars);
    }
}
