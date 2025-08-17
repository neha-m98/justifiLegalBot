package com.justifi.utils;

public class ResponseCleaner {

    /**
     * Cleans raw LLM response text by:
     * - Removing line breaks
     * - Removing markdown bold (**), italics (*)
     * - Removing bullet points
     * - Removing numbered list markers (e.g., "1. ", "2. ")
     * - Removing single and double quotes
     * - Collapsing multiple spaces
     * 
     * You can extend this to remove other unwanted characters.
     */
    public static String cleanText(String rawText) {
        if (rawText == null) {
            return "";
        }

        String cleaned = rawText;

        // Remove line breaks
        cleaned = cleaned.replaceAll("\\r?\\n", " ");

        // Remove markdown bold and italics symbols
        cleaned = cleaned.replaceAll("\\*\\*|\\*", "");

        // Remove bullet points (common ones like '* ', '- ', '• ')
        cleaned = cleaned.replaceAll("(?m)^[\\s]*[-*•]\\s+", "");

        // Remove numbered list markers at start of lines (e.g., "1. ", "2. ")
        cleaned = cleaned.replaceAll("(?m)^[\\s]*\\d+\\.\\s+", "");

        // Remove single and double quotes
        cleaned = cleaned.replaceAll("[\"']", "");

        // Replace multiple spaces with single space
        cleaned = cleaned.replaceAll("\\s{2,}", " ");

        // Trim leading/trailing spaces
        cleaned = cleaned.trim();

        return cleaned;
    }
}
