package com.company.metadata.domain;

public record ColumnSearchCriteria(
        String tableName,
        String columnName,
        String columnComment,
        String dataType,
        String nullable,
        Boolean primaryKey
) {
}
