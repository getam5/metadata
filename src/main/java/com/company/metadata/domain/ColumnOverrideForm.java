package com.company.metadata.domain;

public record ColumnOverrideForm(
        String owner,
        String tableName,
        String physicalColumnName,
        String displayColumnName,
        String columnComment
) {
}
