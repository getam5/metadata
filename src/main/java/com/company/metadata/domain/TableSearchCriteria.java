package com.company.metadata.domain;

public record TableSearchCriteria(
        String owner,
        String tableName,
        String tableComment,
        Boolean missingComment
) {
}
