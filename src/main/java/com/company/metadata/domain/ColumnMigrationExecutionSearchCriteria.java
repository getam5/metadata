package com.company.metadata.domain;

public record ColumnMigrationExecutionSearchCriteria(
        String owner,
        String tableName,
        String columnName,
        String executionResult,
        String executedBy
) {
}
