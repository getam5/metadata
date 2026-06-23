package com.company.metadata.domain;

import java.time.LocalDateTime;

public record ColumnMigrationExecution(
        long executionId,
        String owner,
        String tableName,
        String columnName,
        String executionResult,
        String executionMessage,
        String executedBy,
        LocalDateTime executedDtm
) {
    public String resultLabel() {
        return switch (executionResult) {
            case "SUCCESS" -> "성공";
            case "FAILED" -> "실패";
            default -> executionResult;
        };
    }

    public String resultClass() {
        return switch (executionResult) {
            case "SUCCESS" -> "ok";
            case "FAILED" -> "danger";
            default -> "muted";
        };
    }
}
