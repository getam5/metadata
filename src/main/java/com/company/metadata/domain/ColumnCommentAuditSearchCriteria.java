package com.company.metadata.domain;

public record ColumnCommentAuditSearchCriteria(
        String owner,
        String tableName,
        String columnName,
        String updatedBy
) {
}
