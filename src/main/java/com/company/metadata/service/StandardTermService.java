package com.company.metadata.service;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Locale;

import com.company.metadata.domain.StandardTerm;
import com.company.metadata.domain.StandardTermAudit;
import com.company.metadata.domain.StandardTermImportResult;
import com.company.metadata.domain.StandardTermSearchCriteria;
import com.company.metadata.repository.StandardTermRepository;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class StandardTermService {

    private final StandardTermRepository standardTermRepository;

    public StandardTermService(StandardTermRepository standardTermRepository) {
        this.standardTermRepository = standardTermRepository;
    }

    public List<StandardTerm> findAll() {
        return standardTermRepository.findAll();
    }

    public List<StandardTerm> find(StandardTermSearchCriteria criteria) {
        return standardTermRepository.findAll().stream()
                .filter(term -> matches(term.termName(), criteria.termName()))
                .filter(term -> matches(term.abbreviation(), criteria.abbreviation()))
                .filter(term -> matches(term.description(), criteria.description()))
                .filter(term -> matchesEnabled(term, criteria.enabled()))
                .filter(term -> !Boolean.TRUE.equals(criteria.duplicateOnly()) || term.hasDuplicateAbbreviation())
                .toList();
    }

    @Transactional
    public void save(String termName, String abbreviation, String description, boolean enabled) {
        save(termName, abbreviation, description, enabled, "system");
    }

    @Transactional
    public void save(String termName, String abbreviation, String description, boolean enabled, String updatedBy) {
        String normalizedTermName = normalizeRequired(termName, "용어명을 입력하세요.");
        String normalizedAbbreviation = normalizeOptional(abbreviation);
        String normalizedDescription = StringUtils.hasText(description) ? description.trim() : null;
        StandardTerm before = findByTermName(normalizedTermName);
        if (standardTermRepository.exists(normalizedTermName)) {
            standardTermRepository.update(normalizedTermName, normalizedAbbreviation, normalizedDescription, enabled);
            standardTermRepository.insertAudit(
                    "UPDATE",
                    normalizedTermName,
                    before == null ? null : before.abbreviation(),
                    normalizedAbbreviation,
                    before == null ? null : before.description(),
                    normalizedDescription,
                    before == null ? null : enabledFlag(before.enabled()),
                    enabledFlag(enabled),
                    normalizeActor(updatedBy)
            );
        } else {
            standardTermRepository.insert(normalizedTermName, normalizedAbbreviation, normalizedDescription, enabled);
            standardTermRepository.insertAudit(
                    "INSERT",
                    normalizedTermName,
                    null,
                    normalizedAbbreviation,
                    null,
                    normalizedDescription,
                    null,
                    enabledFlag(enabled),
                    normalizeActor(updatedBy)
            );
        }
    }

    @Transactional
    public void setEnabled(String termName, boolean enabled) {
        setEnabled(termName, enabled, "system");
    }

    @Transactional
    public void setEnabled(String termName, boolean enabled, String updatedBy) {
        String normalizedTermName = normalizeRequired(termName, "용어명을 입력하세요.");
        StandardTerm before = findRequired(normalizedTermName);
        standardTermRepository.setEnabled(normalizedTermName, enabled);
        standardTermRepository.insertAudit(
                "UPDATE",
                normalizedTermName,
                before.abbreviation(),
                before.abbreviation(),
                before.description(),
                before.description(),
                enabledFlag(before.enabled()),
                enabledFlag(enabled),
                normalizeActor(updatedBy)
        );
    }

    @Transactional
    public void delete(String termName) {
        delete(termName, false, "system");
    }

    @Transactional
    public void delete(String termName, boolean confirmDelete, String updatedBy) {
        String normalizedTermName = normalizeRequired(termName, "삭제할 용어명을 입력하세요.");
        StandardTerm before = findRequired(normalizedTermName);
        if ((before.enabled() || before.usageCount() > 0) && !confirmDelete) {
            throw new IllegalArgumentException("활성 또는 사용 중인 약어입니다. 삭제 확인을 체크하거나 비활성 처리를 먼저 검토하세요.");
        }
        standardTermRepository.insertAudit(
                "DELETE",
                normalizedTermName,
                before.abbreviation(),
                null,
                before.description(),
                null,
                enabledFlag(before.enabled()),
                null,
                normalizeActor(updatedBy)
        );
        standardTermRepository.delete(normalizedTermName);
    }

    public List<StandardTermAudit> findAudits() {
        return standardTermRepository.findAudits();
    }

    @Transactional
    public StandardTermImportResult importExcel(InputStream inputStream, String updatedBy) {
        int processedCount = 0;
        int skippedCount = 0;
        DataFormatter formatter = new DataFormatter();
        try (var workbook = WorkbookFactory.create(inputStream)) {
            var sheet = workbook.getSheetAt(0);
            for (int rowIndex = 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
                Row row = sheet.getRow(rowIndex);
                if (row == null) {
                    skippedCount++;
                    continue;
                }
                String termName = cell(row, 0, formatter);
                if (!StringUtils.hasText(termName)) {
                    skippedCount++;
                    continue;
                }
                save(
                        termName,
                        cell(row, 1, formatter),
                        cell(row, 2, formatter),
                        enabled(cell(row, 3, formatter)),
                        updatedBy
                );
                processedCount++;
            }
        } catch (IOException ex) {
            throw new IllegalArgumentException("Excel 파일을 읽을 수 없습니다.", ex);
        }
        return new StandardTermImportResult(processedCount, skippedCount);
    }

    private StandardTerm findRequired(String termName) {
        StandardTerm term = findByTermName(termName);
        if (term == null) {
            throw new IllegalArgumentException("표준 용어를 찾을 수 없습니다: " + termName);
        }
        return term;
    }

    private StandardTerm findByTermName(String termName) {
        return standardTermRepository.findAll().stream()
                .filter(term -> term.termName().equals(termName))
                .findFirst()
                .orElse(null);
    }

    private static String normalizeRequired(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
        return value.trim().toUpperCase(Locale.ROOT);
    }

    private static String normalizeOptional(String value) {
        return StringUtils.hasText(value) ? value.trim().toUpperCase(Locale.ROOT) : null;
    }

    private static boolean matches(String value, String keyword) {
        if (!StringUtils.hasText(keyword)) {
            return true;
        }
        return value != null && value.toUpperCase(Locale.ROOT).contains(keyword.trim().toUpperCase(Locale.ROOT));
    }

    private static boolean matchesEnabled(StandardTerm term, String enabled) {
        if (!StringUtils.hasText(enabled)) {
            return true;
        }
        return ("Y".equals(enabled) && term.enabled()) || ("N".equals(enabled) && !term.enabled());
    }

    private static String enabledFlag(boolean enabled) {
        return enabled ? "Y" : "N";
    }

    private static String normalizeActor(String updatedBy) {
        return StringUtils.hasText(updatedBy) ? updatedBy.trim() : "system";
    }

    private static String cell(Row row, int index, DataFormatter formatter) {
        return formatter.formatCellValue(row.getCell(index)).trim();
    }

    private static boolean enabled(String value) {
        if (!StringUtils.hasText(value)) {
            return true;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        return normalized.equals("Y")
                || normalized.equals("YES")
                || normalized.equals("TRUE")
                || normalized.equals("1")
                || normalized.equals("활성");
    }
}
