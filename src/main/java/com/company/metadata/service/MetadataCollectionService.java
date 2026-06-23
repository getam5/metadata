package com.company.metadata.service;

import java.util.List;

import com.company.metadata.domain.CollectedColumn;
import com.company.metadata.domain.CollectedConstraint;
import com.company.metadata.domain.CollectedIndex;
import com.company.metadata.domain.CollectedTable;
import com.company.metadata.domain.TargetSchema;
import com.company.metadata.repository.BatchRunRepository;
import com.company.metadata.repository.ChangeHistoryRepository;
import com.company.metadata.repository.SourceMetadataRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MetadataCollectionService {

    private final BatchRunRepository batchRunRepository;
    private final SourceMetadataRepository sourceMetadataRepository;
    private final ChangeHistoryRepository changeHistoryRepository;

    public MetadataCollectionService(
            BatchRunRepository batchRunRepository,
            SourceMetadataRepository sourceMetadataRepository,
            ChangeHistoryRepository changeHistoryRepository
    ) {
        this.batchRunRepository = batchRunRepository;
        this.sourceMetadataRepository = sourceMetadataRepository;
        this.changeHistoryRepository = changeHistoryRepository;
    }

    @Transactional(noRollbackFor = RuntimeException.class)
    public long collectNow() {
        List<String> owners = batchRunRepository.findEnabledTargetSchemas()
                .stream()
                .map(TargetSchema::owner)
                .toList();
        if (owners.isEmpty()) {
            throw new IllegalStateException("활성화된 수집 대상 스키마가 없습니다.");
        }

        long runId = batchRunRepository.nextRunId();
        batchRunRepository.startRun(runId, owners);
        try {
            List<CollectedTable> tables = sourceMetadataRepository.collectTables(owners);
            List<CollectedColumn> columns = sourceMetadataRepository.collectColumns(owners);
            List<CollectedConstraint> constraints = sourceMetadataRepository.collectConstraints(owners);
            List<CollectedIndex> indexes = sourceMetadataRepository.collectIndexes(owners);
            batchRunRepository.insertTables(runId, tables);
            batchRunRepository.insertColumns(runId, columns);
            batchRunRepository.insertConstraints(runId, constraints);
            batchRunRepository.insertIndexes(runId, indexes);
            batchRunRepository.completeRun(runId, tables.size(), columns.size());
            changeHistoryRepository.generateChanges(runId);
            return runId;
        } catch (RuntimeException ex) {
            batchRunRepository.failRun(runId, ex.getMessage());
            throw ex;
        }
    }

    @Scheduled(cron = "${metadata.collect-schedule}")
    public void scheduledCollect() {
        collectNow();
    }
}
