package com.company.metadata.domain;

import java.time.LocalDateTime;

public record ChangeHistory(
        long changeId,
        long runId,
        String owner,
        String tableName,
        String columnName,
        String changeType,
        String beforeValue,
        String afterValue,
        LocalDateTime changeDtm
) {
}
