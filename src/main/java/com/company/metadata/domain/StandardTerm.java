package com.company.metadata.domain;

import java.time.LocalDateTime;

public record StandardTerm(
        String termName,
        String abbreviation,
        String description,
        boolean enabled,
        long usageCount,
        long abbreviationDuplicateCount,
        LocalDateTime createdDtm,
        LocalDateTime updatedDtm
) {
    public boolean hasDuplicateAbbreviation() {
        return abbreviationDuplicateCount > 1;
    }
}
