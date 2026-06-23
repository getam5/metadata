package com.company.metadata.domain;

public record ColumnStandardIssue(
        String owner,
        String tableName,
        String columnName,
        String issueType,
        String message,
        String suggestion
) {
    public String issueTypeLabel() {
        return issueTypeLabel(issueType);
    }

    public String severityLabel() {
        return switch (issueType) {
            case "INVALID_CHARACTERS", "STARTS_WITH_NUMBER", "EDGE_UNDERSCORE", "CONSECUTIVE_UNDERSCORE" -> "오류";
            case "UNKNOWN_TERM" -> "점검";
            case "ABBREVIATION_RECOMMENDED" -> "권장";
            default -> "확인";
        };
    }

    public String severityClass() {
        return switch (issueType) {
            case "INVALID_CHARACTERS", "STARTS_WITH_NUMBER", "EDGE_UNDERSCORE", "CONSECUTIVE_UNDERSCORE" -> "danger";
            case "UNKNOWN_TERM" -> "warn";
            case "ABBREVIATION_RECOMMENDED" -> "info";
            default -> "muted";
        };
    }

    public static String issueTypeLabel(String issueType) {
        return switch (issueType) {
            case "INVALID_CHARACTERS" -> "허용 문자 위반";
            case "STARTS_WITH_NUMBER" -> "숫자 시작";
            case "EDGE_UNDERSCORE" -> "앞/뒤 언더스코어";
            case "CONSECUTIVE_UNDERSCORE" -> "연속 언더스코어";
            case "UNKNOWN_TERM" -> "미등록 용어";
            case "ABBREVIATION_RECOMMENDED" -> "약어 권장";
            default -> issueType;
        };
    }
}
