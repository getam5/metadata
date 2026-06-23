package com.company.metadata.domain;

public record IndexSearchCriteria(
        String owner,
        String tableName,
        String indexName,
        Boolean uniqueOnly
) {
}
