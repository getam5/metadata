package com.company.metadata.domain;

public record CollectedColumn(
        String owner,
        String tableName,
        String tableComment,
        Integer columnId,
        String columnName,
        String columnComment,
        String dataType,
        Integer dataLength,
        Integer dataPrecision,
        Integer dataScale,
        String nullable,
        String dataDefault,
        String primaryKey,
        String foreignKey
) {
}
