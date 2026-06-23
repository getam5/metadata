package com.company.metadata.domain;

import java.time.LocalDateTime;

public record CollectedTable(
        String owner,
        String tableName,
        String tableComment,
        String tablespaceName,
        Long numRows,
        LocalDateTime lastAnalyzed
) {
}
