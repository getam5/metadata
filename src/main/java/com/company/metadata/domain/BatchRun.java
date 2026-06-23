package com.company.metadata.domain;

import java.time.LocalDateTime;

public record BatchRun(
        long runId,
        LocalDateTime runDtm,
        LocalDateTime completedDtm,
        String targetOwner,
        String status,
        long tableCount,
        long columnCount,
        long changeCount,
        String message
) {
}
