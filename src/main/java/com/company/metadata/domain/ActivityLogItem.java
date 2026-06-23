package com.company.metadata.domain;

import java.time.LocalDateTime;

public record ActivityLogItem(
        String activityType,
        String activityTypeLabel,
        String eventLabel,
        String resultClass,
        long referenceId,
        String owner,
        String tableName,
        String columnName,
        String actor,
        LocalDateTime occurredAt,
        String summary,
        String beforeValue,
        String afterValue,
        String sourceUrl
) {
}
