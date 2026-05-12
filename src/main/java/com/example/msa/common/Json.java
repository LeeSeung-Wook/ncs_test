package com.example.msa.common;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Json {
    private Json() {
    }

    public static String quote(String value) {
        if (value == null) {
            return "null";
        }
        return "\"" + value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r") + "\"";
    }

    public static String error(String code, String message) {
        return "{"
                + "\"success\":false,"
                + "\"code\":" + quote(code) + ","
                + "\"message\":" + quote(message)
                + "}";
    }

    public static int intValue(String json, String fieldName) {
        Pattern pattern = Pattern.compile("\"" + Pattern.quote(fieldName) + "\"\\s*:\\s*(-?\\d+)");
        Matcher matcher = pattern.matcher(json == null ? "" : json);
        if (!matcher.find()) {
            throw new IllegalArgumentException(fieldName + " 값이 필요합니다.");
        }
        return Integer.parseInt(matcher.group(1));
    }

    public static int intValue(String json, String fieldName, int defaultValue) {
        Pattern pattern = Pattern.compile("\"" + Pattern.quote(fieldName) + "\"\\s*:\\s*(-?\\d+)");
        Matcher matcher = pattern.matcher(json == null ? "" : json);
        return matcher.find() ? Integer.parseInt(matcher.group(1)) : defaultValue;
    }

    public static boolean booleanValue(String json, String fieldName, boolean defaultValue) {
        Pattern pattern = Pattern.compile("\"" + Pattern.quote(fieldName) + "\"\\s*:\\s*(true|false)");
        Matcher matcher = pattern.matcher(json == null ? "" : json);
        return matcher.find() ? Boolean.parseBoolean(matcher.group(1)) : defaultValue;
    }
}
