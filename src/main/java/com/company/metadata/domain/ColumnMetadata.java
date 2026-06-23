package com.company.metadata.domain;

public record ColumnMetadata(
        String owner,
        String tableName,
        String tableComment,
        Integer columnId,
        String physicalColumnName,
        String columnName,
        String columnComment,
        String sourceColumnComment,
        boolean overridden,
        String dataType,
        Integer dataLength,
        Integer dataPrecision,
        Integer dataScale,
        String nullable,
        String dataDefault,
        boolean primaryKey,
        boolean foreignKey
) {
}
