package com.company.metadata.service;

import java.util.List;
import java.util.Locale;

import com.company.metadata.domain.TargetSchema;
import com.company.metadata.repository.BatchRunRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class TargetSchemaService {

    private final BatchRunRepository batchRunRepository;

    public TargetSchemaService(BatchRunRepository batchRunRepository) {
        this.batchRunRepository = batchRunRepository;
    }

    public List<TargetSchema> findAll() {
        return batchRunRepository.findAllTargetSchemas();
    }

    @Transactional
    public void save(String owner, boolean enabled, String description) {
        String normalizedOwner = normalizeOwner(owner);
        if (batchRunRepository.existsTargetSchema(normalizedOwner)) {
            batchRunRepository.updateTargetSchema(normalizedOwner, enabled, normalizeDescription(description));
        } else {
            batchRunRepository.insertTargetSchema(normalizedOwner, enabled, normalizeDescription(description));
        }
    }

    @Transactional
    public void setEnabled(String owner, boolean enabled) {
        String normalizedOwner = normalizeOwner(owner);
        TargetSchema schema = findAll().stream()
                .filter(item -> item.owner().equals(normalizedOwner))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("대상 스키마를 찾을 수 없습니다: " + normalizedOwner));
        batchRunRepository.updateTargetSchema(normalizedOwner, enabled, schema.description());
    }

    private static String normalizeOwner(String owner) {
        if (!StringUtils.hasText(owner)) {
            throw new IllegalArgumentException("스키마명을 입력하세요.");
        }
        return owner.trim().toUpperCase(Locale.ROOT);
    }

    private static String normalizeDescription(String description) {
        return StringUtils.hasText(description) ? description.trim() : null;
    }
}
