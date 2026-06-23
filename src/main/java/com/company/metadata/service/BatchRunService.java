package com.company.metadata.service;

import java.util.List;

import com.company.metadata.domain.BatchRun;
import com.company.metadata.domain.TargetSchema;
import com.company.metadata.repository.BatchRunRepository;
import org.springframework.stereotype.Service;

@Service
public class BatchRunService {

    private final BatchRunRepository batchRunRepository;

    public BatchRunService(BatchRunRepository batchRunRepository) {
        this.batchRunRepository = batchRunRepository;
    }

    public List<BatchRun> findRecentRuns() {
        return batchRunRepository.findRecentRuns();
    }

    public List<TargetSchema> findEnabledTargetSchemas() {
        return batchRunRepository.findEnabledTargetSchemas();
    }

    public List<TargetSchema> findAllTargetSchemas() {
        return batchRunRepository.findAllTargetSchemas();
    }

    public boolean hasFailedRuns() {
        return batchRunRepository.hasFailedRuns();
    }
}
