package com.company.metadata.domain;

public record StandardTermImportResult(
        int processedCount,
        int skippedCount
) {
}
