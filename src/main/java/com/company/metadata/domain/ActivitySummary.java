package com.company.metadata.domain;

public record ActivitySummary(
        int totalCount,
        int columnAuditCount,
        int migrationExecutionCount,
        int metadataChangeCount,
        int standardTermAuditCount
) {
}
