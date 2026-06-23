package com.company.metadata.domain;

public record ChangeSearchCriteria(
        Long runId,
        String owner,
        String tableName,
        String columnName,
        String changeType
) {
}
