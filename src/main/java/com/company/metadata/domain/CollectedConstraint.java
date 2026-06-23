package com.company.metadata.domain;

public record CollectedConstraint(
        String owner,
        String tableName,
        String constraintName,
        String constraintType,
        String columnName,
        Integer position,
        String referencedOwner,
        String referencedConstraintName,
        String referencedTableName,
        String referencedColumnName
) {
}
