package com.company.metadata.domain;

import java.time.LocalDateTime;

public record TableMetadata(
        String owner,
        String tableName,
        String tableComment,
        long columnCount,
        boolean hasPrimaryKey,
        String tablespaceName,
        Long numRows,
        LocalDateTime lastAnalyzed
) {
}
