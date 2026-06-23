package com.company.metadata.domain;

public record CollectedIndex(
        String owner,
        String tableName,
        String indexName,
        String uniqueness,
        String columnName,
        Integer columnPosition
) {
}
