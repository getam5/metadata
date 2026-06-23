package com.company.metadata.domain;

public record TargetSchema(
        String owner,
        boolean enabled,
        String description
) {
}
