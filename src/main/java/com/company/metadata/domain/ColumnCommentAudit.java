package com.company.metadata.domain;

import java.time.LocalDateTime;

public record ColumnCommentAudit(
        long auditId,
        String owner,
        String tableName,
        String columnName,
        String beforeDisplayColumnName,
        String afterDisplayColumnName,
        String beforeColumnComment,
        String afterColumnComment,
        String updatedBy,
        LocalDateTime updatedDtm
) {
}
