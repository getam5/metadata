package com.company.metadata.service;

import java.util.List;

import com.company.metadata.domain.ColumnCommentAudit;
import com.company.metadata.domain.ColumnCommentAuditSearchCriteria;
import com.company.metadata.domain.ColumnMetadata;
import com.company.metadata.domain.ColumnMigrationExecution;
import com.company.metadata.domain.ColumnMigrationExecutionSearchCriteria;
import com.company.metadata.domain.ColumnMigrationItem;
import com.company.metadata.domain.ColumnOverrideForm;
import com.company.metadata.repository.ColumnCurationRepository;
import org.springframework.stereotype.Service;

@Service
public class ColumnCurationService {

    private final ColumnCurationRepository columnCurationRepository;

    public ColumnCurationService(ColumnCurationRepository columnCurationRepository) {
        this.columnCurationRepository = columnCurationRepository;
    }

    public ColumnMetadata findColumn(String owner, String tableName, String physicalColumnName) {
        return columnCurationRepository.findColumn(owner, tableName, physicalColumnName);
    }

    public void saveOverride(ColumnOverrideForm form, String updatedBy) {
        columnCurationRepository.saveOverride(form, updatedBy);
    }

    public void applyDisplayColumnName(
            String owner,
            String tableName,
            String physicalColumnName,
            String displayColumnName,
            String updatedBy
    ) {
        columnCurationRepository.applyDisplayColumnName(owner, tableName, physicalColumnName, displayColumnName, updatedBy);
    }

    public List<ColumnMigrationItem> findMigrationItems() {
        return columnCurationRepository.findMigrationItems(null);
    }

    public List<ColumnMigrationItem> findMigrationItems(String migrationStatus) {
        return columnCurationRepository.findMigrationItems(migrationStatus);
    }

    public void updateMigrationStatus(
            String owner,
            String tableName,
            String columnName,
            String migrationStatus,
            String note,
            String updatedBy
    ) {
        columnCurationRepository.updateMigrationStatus(owner, tableName, columnName, migrationStatus, note, updatedBy);
    }

    public boolean hasMigrationValidationIssue(String owner, String tableName, String columnName) {
        return columnCurationRepository.hasMigrationValidationIssue(owner, tableName, columnName);
    }

    public boolean deleteOverride(String owner, String tableName, String columnName, String updatedBy) {
        return columnCurationRepository.deleteOverride(owner, tableName, columnName, updatedBy);
    }

    public void recordMigrationExecution(
            String owner,
            String tableName,
            String columnName,
            String executionResult,
            String executionMessage,
            String executedBy
    ) {
        columnCurationRepository.recordMigrationExecution(owner, tableName, columnName, executionResult, executionMessage, executedBy);
    }

    public List<ColumnMigrationExecution> findRecentMigrationExecutions() {
        return columnCurationRepository.findRecentMigrationExecutions();
    }

    public List<ColumnMigrationExecution> findMigrationExecutions(ColumnMigrationExecutionSearchCriteria criteria) {
        return columnCurationRepository.findMigrationExecutions(criteria);
    }

    public List<ColumnCommentAudit> findAudits(ColumnCommentAuditSearchCriteria criteria) {
        return columnCurationRepository.findAudits(criteria);
    }
}
