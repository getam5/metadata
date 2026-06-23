package com.company.metadata.domain;

public record IndexMetadata(
        String owner,
        String tableName,
        String indexName,
        String uniqueness,
        String columnName,
        Integer columnPosition
) {
}
