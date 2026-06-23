package com.company.metadata.domain;

public record StandardTermSearchCriteria(
        String termName,
        String abbreviation,
        String description,
        String enabled,
        Boolean duplicateOnly
) {
}
