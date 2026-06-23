package com.company.metadata.domain;

public record DashboardSummary(
        long tableCount,
        long columnCount,
        long missingTableCommentCount,
        long missingColumnCommentCount,
        long primaryKeyTableCount,
        long abbreviationRecommendedCount,
        long unknownTermCount,
        long migrationPendingCount,
        long migrationApprovedCount,
        long migrationConflictCount,
        long migrationExecutionSuccessCount,
        long migrationExecutionFailedCount
) {
    public long documentedTableCount() {
        return Math.max(0, tableCount - missingTableCommentCount);
    }

    public long documentedColumnCount() {
        return Math.max(0, columnCount - missingColumnCommentCount);
    }

    public int tableCommentPercent() {
        return percent(documentedTableCount(), tableCount);
    }

    public int columnCommentPercent() {
        return percent(documentedColumnCount(), columnCount);
    }

    public int primaryKeyTablePercent() {
        return percent(primaryKeyTableCount, tableCount);
    }

    public int missingTableCommentPercent() {
        return percent(missingTableCommentCount, tableCount);
    }

    public int missingColumnCommentPercent() {
        return percent(missingColumnCommentCount, columnCount);
    }

    private static int percent(long value, long total) {
        if (total <= 0) {
            return 0;
        }
        return (int) Math.round((double) value * 100 / total);
    }
}
