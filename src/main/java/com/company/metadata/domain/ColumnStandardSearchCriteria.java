package com.company.metadata.domain;

public record ColumnStandardSearchCriteria(
        String owner,
        String tableName,
        String columnName,
        String issueType
) {
}
