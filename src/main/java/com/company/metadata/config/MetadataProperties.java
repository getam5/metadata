package com.company.metadata.config;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "metadata")
public record MetadataProperties(
        List<String> targetOwners,
        String collectSchedule,
        String sourceMode
) {
}
