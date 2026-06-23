package com.company.metadata.domain;

public record ActivitySearchCriteria(
        String activityType,
        String owner,
        String tableName,
        String columnName,
        String actor
) {
}
