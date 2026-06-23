package com.company.metadata.domain;

public record ConstraintSearchCriteria(
        String owner,
        String tableName,
        String constraintName,
        String constraintType
) {
}
