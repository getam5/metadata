package com.company.metadata.service;

import java.util.List;

import com.company.metadata.domain.ColumnStandardIssue;
import com.company.metadata.domain.ColumnStandardSearchCriteria;
import com.company.metadata.domain.ColumnMetadata;
import com.company.metadata.domain.ColumnSearchCriteria;
import com.company.metadata.domain.ConstraintMetadata;
import com.company.metadata.domain.ConstraintSearchCriteria;
import com.company.metadata.domain.DashboardSummary;
import com.company.metadata.domain.IndexMetadata;
import com.company.metadata.domain.IndexSearchCriteria;
import com.company.metadata.domain.MissingCommentSearchCriteria;
import com.company.metadata.domain.TableMetadata;
import com.company.metadata.domain.TableSearchCriteria;
import com.company.metadata.repository.MetadataRepository;
import org.springframework.stereotype.Service;

@Service
public class MetadataService {

    private final MetadataRepository metadataRepository;

    public MetadataService(MetadataRepository metadataRepository) {
        this.metadataRepository = metadataRepository;
    }

    public DashboardSummary dashboardSummary() {
        return metadataRepository.dashboardSummary();
    }

    public List<TableMetadata> findTables(TableSearchCriteria criteria) {
        return metadataRepository.findTables(criteria);
    }

    public List<TableMetadata> findMissingTableComments(MissingCommentSearchCriteria criteria) {
        return metadataRepository.findMissingTableComments(criteria);
    }

    public TableMetadata findTable(String owner, String tableName) {
        return metadataRepository.findTable(owner, tableName);
    }

    public List<ColumnMetadata> findColumns(ColumnSearchCriteria criteria) {
        return metadataRepository.findColumns(criteria);
    }

    public List<ColumnMetadata> findMissingColumnComments(MissingCommentSearchCriteria criteria) {
        return metadataRepository.findMissingColumnComments(criteria);
    }

    public List<ColumnStandardIssue> findColumnStandardIssues(ColumnStandardSearchCriteria criteria) {
        return metadataRepository.findColumnStandardIssues(criteria);
    }

    public List<ColumnMetadata> findColumnsByTable(String owner, String tableName) {
        return metadataRepository.findColumnsByTable(owner, tableName);
    }

    public List<ConstraintMetadata> findConstraints(ConstraintSearchCriteria criteria) {
        return metadataRepository.findConstraints(criteria);
    }

    public List<ConstraintMetadata> findConstraintsByTable(String owner, String tableName) {
        return metadataRepository.findConstraintsByTable(owner, tableName);
    }

    public List<IndexMetadata> findIndexes(IndexSearchCriteria criteria) {
        return metadataRepository.findIndexes(criteria);
    }

    public List<IndexMetadata> findIndexesByTable(String owner, String tableName) {
        return metadataRepository.findIndexesByTable(owner, tableName);
    }
}
