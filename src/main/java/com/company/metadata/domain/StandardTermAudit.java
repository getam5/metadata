package com.company.metadata.domain;

import java.time.LocalDateTime;

public record StandardTermAudit(
        long auditId,
        String actionType,
        String termName,
        String beforeAbbreviation,
        String afterAbbreviation,
        String beforeDescription,
        String afterDescription,
        String beforeEnabled,
        String afterEnabled,
        String updatedBy,
        LocalDateTime updatedDtm
) {
    public String actionLabel() {
        return switch (actionType) {
            case "INSERT" -> "등록";
            case "UPDATE" -> "수정";
            case "DELETE" -> "삭제";
            default -> actionType;
        };
    }

    public String resultClass() {
        return switch (actionType) {
            case "INSERT" -> "ok";
            case "DELETE" -> "danger";
            default -> "info";
        };
    }
}
