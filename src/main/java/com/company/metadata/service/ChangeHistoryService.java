package com.company.metadata.service;

import java.util.List;

import com.company.metadata.domain.ChangeHistory;
import com.company.metadata.domain.ChangeSearchCriteria;
import com.company.metadata.repository.ChangeHistoryRepository;
import org.springframework.stereotype.Service;

@Service
public class ChangeHistoryService {

    private final ChangeHistoryRepository changeHistoryRepository;

    public ChangeHistoryService(ChangeHistoryRepository changeHistoryRepository) {
        this.changeHistoryRepository = changeHistoryRepository;
    }

    public List<ChangeHistory> findChanges(ChangeSearchCriteria criteria) {
        return changeHistoryRepository.findChanges(criteria);
    }

    public List<String> findChangeTypes() {
        return changeHistoryRepository.findChangeTypes();
    }
}
