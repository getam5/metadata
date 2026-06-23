package com.company.metadata.service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import com.company.metadata.domain.ActivityLogItem;
import com.company.metadata.domain.ActivitySearchCriteria;
import com.company.metadata.domain.ActivitySummary;
import com.company.metadata.domain.ChangeHistory;
import com.company.metadata.domain.ChangeSearchCriteria;
import com.company.metadata.domain.ColumnCommentAudit;
import com.company.metadata.domain.ColumnCommentAuditSearchCriteria;
import com.company.metadata.domain.ColumnMigrationExecution;
import com.company.metadata.domain.ColumnMigrationExecutionSearchCriteria;
import com.company.metadata.domain.StandardTermAudit;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class ActivityLogService {

    public static final String TYPE_COLUMN_AUDIT = "COLUMN_AUDIT";
    public static final String TYPE_MIGRATION_EXECUTION = "MIGRATION_EXECUTION";
    public static final String TYPE_METADATA_CHANGE = "METADATA_CHANGE";
    public static final String TYPE_STANDARD_TERM_AUDIT = "STANDARD_TERM_AUDIT";

    private final ColumnCurationService columnCurationService;
    private final ChangeHistoryService changeHistoryService;
    private final StandardTermService standardTermService;

    public ActivityLogService(
            ColumnCurationService columnCurationService,
            ChangeHistoryService changeHistoryService,
            StandardTermService standardTermService
    ) {
        this.columnCurationService = columnCurationService;
        this.changeHistoryService = changeHistoryService;
        this.standardTermService = standardTermService;
    }

    public List<ActivityLogItem> findActivities(ActivitySearchCriteria criteria) {
        return Stream.of(columnAudits(criteria), migrationExecutions(criteria), metadataChanges(criteria), standardTermAudits(criteria))
                .flatMap(List::stream)
                .sorted(Comparator
                        .comparing(ActivityLogItem::occurredAt, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(ActivityLogItem::referenceId, Comparator.reverseOrder()))
                .limit(300)
                .toList();
    }

    public ActivitySummary summary(List<ActivityLogItem> activities) {
        return new ActivitySummary(
                activities.size(),
                count(activities, TYPE_COLUMN_AUDIT),
                count(activities, TYPE_MIGRATION_EXECUTION),
                count(activities, TYPE_METADATA_CHANGE),
                count(activities, TYPE_STANDARD_TERM_AUDIT)
        );
    }

    private List<ActivityLogItem> columnAudits(ActivitySearchCriteria criteria) {
        if (!matchesType(criteria, TYPE_COLUMN_AUDIT)) {
            return List.of();
        }
        return columnCurationService.findAudits(new ColumnCommentAuditSearchCriteria(
                        criteria.owner(),
                        criteria.tableName(),
                        criteria.columnName(),
                        criteria.actor()
                )).stream()
                .map(this::columnAuditItem)
                .toList();
    }

    private List<ActivityLogItem> migrationExecutions(ActivitySearchCriteria criteria) {
        if (!matchesType(criteria, TYPE_MIGRATION_EXECUTION)) {
            return List.of();
        }
        return columnCurationService.findMigrationExecutions(new ColumnMigrationExecutionSearchCriteria(
                        criteria.owner(),
                        criteria.tableName(),
                        criteria.columnName(),
                        null,
                        criteria.actor()
                )).stream()
                .map(this::migrationExecutionItem)
                .toList();
    }

    private List<ActivityLogItem> metadataChanges(ActivitySearchCriteria criteria) {
        if (!matchesType(criteria, TYPE_METADATA_CHANGE)) {
            return List.of();
        }
        if (hasText(criteria.actor())) {
            return List.of();
        }
        return changeHistoryService.findChanges(new ChangeSearchCriteria(
                        null,
                        criteria.owner(),
                        criteria.tableName(),
                        criteria.columnName(),
                        null
                )).stream()
                .map(this::metadataChangeItem)
                .toList();
    }

    private List<ActivityLogItem> standardTermAudits(ActivitySearchCriteria criteria) {
        if (!matchesType(criteria, TYPE_STANDARD_TERM_AUDIT)) {
            return List.of();
        }
        if (hasText(criteria.owner()) || hasText(criteria.tableName()) || hasText(criteria.columnName())) {
            return List.of();
        }
        return standardTermService.findAudits().stream()
                .filter(audit -> !hasText(criteria.actor()) || containsIgnoreCase(audit.updatedBy(), criteria.actor()))
                .map(this::standardTermAuditItem)
                .toList();
    }

    private ActivityLogItem columnAuditItem(ColumnCommentAudit audit) {
        return new ActivityLogItem(
                TYPE_COLUMN_AUDIT,
                "컬럼 보정",
                "표시명/설명 수정",
                "info",
                audit.auditId(),
                audit.owner(),
                audit.tableName(),
                audit.columnName(),
                audit.updatedBy(),
                audit.updatedDtm(),
                audit.owner() + "." + audit.tableName() + "." + audit.columnName() + " 보정안 수정",
                changePair(audit.beforeDisplayColumnName(), audit.beforeColumnComment()),
                changePair(audit.afterDisplayColumnName(), audit.afterColumnComment()),
                UriComponentsBuilder.fromPath("/column-audits")
                        .queryParam("owner", audit.owner())
                        .queryParam("tableName", audit.tableName())
                        .queryParam("columnName", audit.columnName())
                        .build()
                        .toUriString()
        );
    }

    private ActivityLogItem migrationExecutionItem(ColumnMigrationExecution execution) {
        return new ActivityLogItem(
                TYPE_MIGRATION_EXECUTION,
                "이관 실행",
                execution.resultLabel(),
                execution.resultClass(),
                execution.executionId(),
                execution.owner(),
                execution.tableName(),
                execution.columnName(),
                execution.executedBy(),
                execution.executedDtm(),
                execution.owner() + "." + execution.tableName() + "." + execution.columnName() + " 원본 DB 반영 " + execution.resultLabel(),
                "-",
                hasText(execution.executionMessage()) ? execution.executionMessage() : "-",
                UriComponentsBuilder.fromPath("/migration/executions")
                        .queryParam("owner", execution.owner())
                        .queryParam("tableName", execution.tableName())
                        .queryParam("columnName", execution.columnName())
                        .queryParam("executionResult", execution.executionResult())
                        .build()
                        .toUriString()
        );
    }

    private ActivityLogItem metadataChangeItem(ChangeHistory change) {
        return new ActivityLogItem(
                TYPE_METADATA_CHANGE,
                "메타 변경",
                change.changeType(),
                "muted",
                change.changeId(),
                change.owner(),
                change.tableName(),
                change.columnName(),
                "-",
                change.changeDtm(),
                change.owner() + "." + change.tableName()
                        + (hasText(change.columnName()) ? "." + change.columnName() : "")
                        + " " + change.changeType(),
                text(change.beforeValue()),
                text(change.afterValue()),
                UriComponentsBuilder.fromPath("/changes")
                        .queryParam("runId", change.runId())
                        .queryParam("owner", change.owner())
                        .queryParam("tableName", change.tableName())
                        .queryParamIfPresent("columnName", optionalText(change.columnName()))
                        .queryParam("changeType", change.changeType())
                        .build()
                        .toUriString()
        );
    }

    private ActivityLogItem standardTermAuditItem(StandardTermAudit audit) {
        return new ActivityLogItem(
                TYPE_STANDARD_TERM_AUDIT,
                "약어 변경",
                audit.actionLabel(),
                audit.resultClass(),
                audit.auditId(),
                "약어",
                audit.termName(),
                null,
                audit.updatedBy(),
                audit.updatedDtm(),
                audit.termName() + " 약어 데이터 " + audit.actionLabel(),
                "약어: " + text(audit.beforeAbbreviation())
                        + " / 설명: " + text(audit.beforeDescription())
                        + " / 활성: " + text(audit.beforeEnabled()),
                "약어: " + text(audit.afterAbbreviation())
                        + " / 설명: " + text(audit.afterDescription())
                        + " / 활성: " + text(audit.afterEnabled()),
                UriComponentsBuilder.fromPath("/settings/abbreviations")
                        .queryParam("termName", audit.termName())
                        .build()
                        .toUriString()
        );
    }

    private static boolean matchesType(ActivitySearchCriteria criteria, String type) {
        return !hasText(criteria.activityType()) || type.equals(criteria.activityType());
    }

    private static int count(List<ActivityLogItem> activities, String type) {
        return (int) activities.stream()
                .filter(activity -> type.equals(activity.activityType()))
                .count();
    }

    private static String changePair(String displayColumnName, String columnComment) {
        return "표시명: " + text(displayColumnName) + " / 설명: " + text(columnComment);
    }

    private static String text(String value) {
        return hasText(value) ? value : "-";
    }

    private static java.util.Optional<String> optionalText(String value) {
        return hasText(value) ? java.util.Optional.of(value) : java.util.Optional.empty();
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static boolean containsIgnoreCase(String value, String keyword) {
        return value != null && keyword != null
                && value.toUpperCase(java.util.Locale.ROOT).contains(keyword.trim().toUpperCase(java.util.Locale.ROOT));
    }
}
