package com.company.metadata.domain;

import java.time.LocalDateTime;

public record ColumnMigrationItem(
        String owner,
        String tableName,
        String physicalColumnName,
        String displayColumnName,
        String columnComment,
        String migrationStatus,
        String migrationStatusBy,
        LocalDateTime migrationStatusDtm,
        String migrationNote,
        String updatedBy,
        LocalDateTime updatedDtm,
        String validationMessage,
        String renameSql,
        String commentSql
) {
    public boolean hasValidationIssue() {
        return validationMessage != null && !validationMessage.isBlank();
    }
}
