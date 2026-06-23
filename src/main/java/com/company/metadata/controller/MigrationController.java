package com.company.metadata.controller;

import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

import com.company.metadata.domain.ColumnMigrationExecution;
import com.company.metadata.domain.ColumnMigrationExecutionSearchCriteria;
import com.company.metadata.domain.ColumnMigrationItem;
import com.company.metadata.service.ColumnCurationService;
import com.company.metadata.service.ExportFileService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class MigrationController {

    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final DateTimeFormatter DISPLAY_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final List<String> MIGRATION_STATUSES = List.of("PENDING", "APPROVED", "COMPLETED", "EXCLUDED");
    private static final List<String> EXECUTION_RESULTS = List.of("SUCCESS", "FAILED");

    private final ColumnCurationService columnCurationService;
    private final ExportFileService exportFileService;

    public MigrationController(ColumnCurationService columnCurationService, ExportFileService exportFileService) {
        this.columnCurationService = columnCurationService;
        this.exportFileService = exportFileService;
    }

    @GetMapping("/migration/columns")
    public String columnMigration(
            @RequestParam(required = false) String migrationStatus,
            Model model
    ) {
        List<ColumnMigrationItem> approvedItems = columnCurationService.findMigrationItems("APPROVED");
        model.addAttribute("migrationStatus", migrationStatus);
        model.addAttribute("statuses", MIGRATION_STATUSES);
        model.addAttribute("items", columnCurationService.findMigrationItems(migrationStatus));
        model.addAttribute("approvedSqlPreview", sqlScript(approvedItems));
        model.addAttribute("approvedSqlSummary", sqlSummary(approvedItems));
        model.addAttribute("approvedSqlItemCount", approvedItems.size());
        model.addAttribute("executionLogs", columnCurationService.findRecentMigrationExecutions());
        return "migration/columns";
    }

    @GetMapping("/migration/executions")
    public String migrationExecutions(
            @RequestParam(required = false) String owner,
            @RequestParam(required = false) String tableName,
            @RequestParam(required = false) String columnName,
            @RequestParam(required = false) String executionResult,
            @RequestParam(required = false) String executedBy,
            Model model
    ) {
        ColumnMigrationExecutionSearchCriteria criteria = new ColumnMigrationExecutionSearchCriteria(
                owner,
                tableName,
                columnName,
                executionResult,
                executedBy
        );
        model.addAttribute("criteria", criteria);
        model.addAttribute("executionResults", EXECUTION_RESULTS);
        model.addAttribute("logs", columnCurationService.findMigrationExecutions(criteria));
        return "migration/executions";
    }

    @PostMapping("/migration/columns/status")
    public String updateColumnMigrationStatus(
            @RequestParam String owner,
            @RequestParam String tableName,
            @RequestParam String columnName,
            @RequestParam String migrationStatus,
            @RequestParam(required = false) String note,
            Principal principal,
            RedirectAttributes redirectAttributes
    ) {
        if ("APPROVED".equals(migrationStatus)
                && columnCurationService.hasMigrationValidationIssue(owner, tableName, columnName)) {
            redirectAttributes.addFlashAttribute("error", "컬럼명 충돌이 있어 승인할 수 없습니다. 보정안을 먼저 수정하세요.");
            return "redirect:/migration/columns";
        }
        columnCurationService.updateMigrationStatus(
                owner,
                tableName,
                columnName,
                migrationStatus,
                note,
                principal == null ? "system" : principal.getName()
        );
        redirectAttributes.addFlashAttribute("notice", "이관 상태가 " + statusLabel(migrationStatus) + "(으)로 변경되었습니다.");
        return "redirect:/migration/columns";
    }

    @PostMapping("/migration/columns/status-selected")
    public String updateSelectedColumnMigrationStatus(
            @RequestParam(required = false) List<String> selectedMigrations,
            @RequestParam String migrationStatus,
            @RequestParam(required = false) String note,
            @RequestParam(required = false) String currentMigrationStatus,
            Principal principal,
            RedirectAttributes redirectAttributes
    ) {
        if (selectedMigrations == null || selectedMigrations.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "상태를 변경할 이관 항목을 선택하세요.");
            return "redirect:" + migrationRedirect(currentMigrationStatus);
        }
        if (!MIGRATION_STATUSES.contains(migrationStatus)) {
            redirectAttributes.addFlashAttribute("error", "지원하지 않는 이관 상태입니다.");
            return "redirect:" + migrationRedirect(currentMigrationStatus);
        }

        List<ColumnMigrationItem> items = columnCurationService.findMigrationItems(null);
        String updatedBy = principal == null ? "system" : principal.getName();
        int updatedCount = 0;
        int skippedCount = 0;

        for (String selectedMigration : selectedMigrations.stream().distinct().toList()) {
            Optional<ColumnMigrationItem> item = findItem(items, selectedMigration);
            if (item.isEmpty() || !canChangeStatus(item.get(), migrationStatus)) {
                skippedCount++;
                continue;
            }
            columnCurationService.updateMigrationStatus(
                    item.get().owner(),
                    item.get().tableName(),
                    item.get().physicalColumnName(),
                    migrationStatus,
                    note,
                    updatedBy
            );
            updatedCount++;
        }

        if (updatedCount == 0) {
            redirectAttributes.addFlashAttribute("error", "변경 가능한 이관 항목이 없습니다.");
        } else {
            redirectAttributes.addFlashAttribute("notice", updatedCount + "건을 " + statusLabel(migrationStatus) + "(으)로 변경했습니다.");
        }
        if (skippedCount > 0) {
            redirectAttributes.addFlashAttribute("error", skippedCount + "건은 현재 상태 또는 검증 결과 때문에 건너뛰었습니다.");
        }
        return "redirect:" + migrationRedirect(currentMigrationStatus);
    }

    @PostMapping("/migration/columns/revert")
    public String revertColumnMigration(
            @RequestParam String owner,
            @RequestParam String tableName,
            @RequestParam String columnName,
            @RequestParam(required = false) String currentMigrationStatus,
            Principal principal,
            RedirectAttributes redirectAttributes
    ) {
        boolean deleted = columnCurationService.deleteOverride(
                owner,
                tableName,
                columnName,
                principal == null ? "system" : principal.getName()
        );
        if (deleted) {
            redirectAttributes.addFlashAttribute("notice", columnName + " 보정안을 삭제하고 원본 상태로 되돌렸습니다.");
        } else {
            redirectAttributes.addFlashAttribute("error", "삭제할 수 없는 보정안입니다. 완료 상태이거나 이미 삭제되었는지 확인하세요.");
        }
        return "redirect:" + migrationRedirect(currentMigrationStatus);
    }

    @PostMapping("/migration/columns/execution")
    public String recordColumnMigrationExecution(
            @RequestParam String owner,
            @RequestParam String tableName,
            @RequestParam String columnName,
            @RequestParam String executionResult,
            @RequestParam(required = false) String executionMessage,
            @RequestParam(required = false) String currentMigrationStatus,
            Principal principal,
            RedirectAttributes redirectAttributes
    ) {
        if (!List.of("SUCCESS", "FAILED").contains(executionResult)) {
            redirectAttributes.addFlashAttribute("error", "지원하지 않는 실행 결과입니다.");
            return "redirect:" + migrationRedirect(currentMigrationStatus);
        }

        Optional<ColumnMigrationItem> item = columnCurationService.findMigrationItems(null).stream()
                .filter(candidate -> candidate.owner().equals(owner)
                        && candidate.tableName().equals(tableName)
                        && candidate.physicalColumnName().equals(columnName))
                .findFirst();
        if (item.isEmpty() || !"APPROVED".equals(item.get().migrationStatus())) {
            redirectAttributes.addFlashAttribute("error", "승인 상태의 이관 항목만 실행 결과를 기록할 수 있습니다.");
            return "redirect:" + migrationRedirect(currentMigrationStatus);
        }

        columnCurationService.recordMigrationExecution(
                owner,
                tableName,
                columnName,
                executionResult,
                executionMessage,
                principal == null ? "system" : principal.getName()
        );
        redirectAttributes.addFlashAttribute("notice", "이관 실행 결과가 " + executionResultLabel(executionResult) + "(으)로 기록되었습니다.");
        return "redirect:" + migrationRedirect(currentMigrationStatus);
    }

    @GetMapping("/migration/columns.sql")
    public ResponseEntity<byte[]> columnMigrationSql() {
        List<ColumnMigrationItem> items = columnCurationService.findMigrationItems("APPROVED");
        String filename = "column-migration-" + LocalDateTime.now().format(FILE_TIME) + ".sql";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(filename, StandardCharsets.UTF_8)
                        .build()
                        .toString())
                .contentType(MediaType.parseMediaType("application/sql; charset=UTF-8"))
                .body(sqlScript(items).getBytes(StandardCharsets.UTF_8));
    }

    @GetMapping("/migration/executions.csv")
    public ResponseEntity<byte[]> migrationExecutionsCsv(
            @RequestParam(required = false) String owner,
            @RequestParam(required = false) String tableName,
            @RequestParam(required = false) String columnName,
            @RequestParam(required = false) String executionResult,
            @RequestParam(required = false) String executedBy
    ) {
        List<ColumnMigrationExecution> logs = columnCurationService.findMigrationExecutions(
                new ColumnMigrationExecutionSearchCriteria(owner, tableName, columnName, executionResult, executedBy)
        );
        return file(csvName("migration-executions"), "text/csv; charset=UTF-8",
                exportFileService.csv(migrationExecutionHeaders(), migrationExecutionRows(logs)));
    }

    @GetMapping("/migration/executions.xlsx")
    public ResponseEntity<byte[]> migrationExecutionsExcel(
            @RequestParam(required = false) String owner,
            @RequestParam(required = false) String tableName,
            @RequestParam(required = false) String columnName,
            @RequestParam(required = false) String executionResult,
            @RequestParam(required = false) String executedBy
    ) {
        List<ColumnMigrationExecution> logs = columnCurationService.findMigrationExecutions(
                new ColumnMigrationExecutionSearchCriteria(owner, tableName, columnName, executionResult, executedBy)
        );
        return file(excelName("migration-executions"), excelContentType(),
                exportFileService.excel("migration-executions", migrationExecutionHeaders(), migrationExecutionRows(logs)));
    }

    private static String sqlScript(List<ColumnMigrationItem> items) {
        MigrationSqlSummary summary = sqlSummary(items);
        StringBuilder builder = new StringBuilder();
        builder.append("-- Metadata Dictionary column migration script\r\n");
        builder.append("-- Review carefully before applying to the source database.\r\n");
        builder.append("-- Generated at: ").append(LocalDateTime.now()).append("\r\n\r\n");
        builder.append("-- 승인 대상 건수: ").append(summary.approvedItemCount()).append("\r\n");
        builder.append("-- 실행 가능 항목: ").append(summary.executableItemCount()).append("\r\n");
        builder.append("-- 실행 SQL 문 수: ").append(summary.statementCount())
                .append(" (컬럼명 변경 ").append(summary.renameStatementCount())
                .append(", 코멘트 변경 ").append(summary.commentStatementCount()).append(")\r\n");
        builder.append("-- 승인자: ").append(summary.approverSummary()).append("\r\n");
        builder.append("-- 승인 일시: ").append(summary.approvedAtRange()).append("\r\n");
        builder.append("-- 주의: 대상 건수와 승인자/승인일을 확인한 뒤 원본 DB에 적용하세요.\r\n\r\n");

        int count = 0;
        for (ColumnMigrationItem item : items) {
            if (item.hasValidationIssue()) {
                builder.append("-- Skipped due to validation issue: ")
                        .append(item.validationMessage()).append("\r\n")
                        .append("-- ")
                        .append(item.owner()).append(".")
                        .append(item.tableName()).append(".")
                        .append(item.physicalColumnName()).append("\r\n\r\n");
                continue;
            }
            if (hasText(item.renameSql()) || hasText(item.commentSql())) {
                builder.append("-- ")
                        .append(item.owner()).append(".")
                        .append(item.tableName()).append(".")
                        .append(item.physicalColumnName()).append("\r\n");
                builder.append("-- approved by ")
                        .append(text(item.migrationStatusBy()))
                        .append(" at ")
                        .append(formatMigrationDtm(item.migrationStatusDtm()))
                        .append("\r\n");
                if (hasText(item.renameSql())) {
                    builder.append(item.renameSql()).append("\r\n");
                    count++;
                }
                if (hasText(item.commentSql())) {
                    builder.append(item.commentSql()).append("\r\n");
                    count++;
                }
                builder.append("\r\n");
            }
        }

        if (count == 0) {
            builder.append("-- No migration SQL to export.\r\n");
        }
        return builder.toString();
    }

    private static MigrationSqlSummary sqlSummary(List<ColumnMigrationItem> items) {
        int executableItemCount = 0;
        int skippedItemCount = 0;
        int renameStatementCount = 0;
        int commentStatementCount = 0;
        for (ColumnMigrationItem item : items) {
            if (item.hasValidationIssue()) {
                skippedItemCount++;
                continue;
            }
            boolean hasRenameSql = hasText(item.renameSql());
            boolean hasCommentSql = hasText(item.commentSql());
            if (hasRenameSql || hasCommentSql) {
                executableItemCount++;
            }
            if (hasRenameSql) {
                renameStatementCount++;
            }
            if (hasCommentSql) {
                commentStatementCount++;
            }
        }

        String approverSummary = items.stream()
                .map(ColumnMigrationItem::migrationStatusBy)
                .filter(MigrationController::hasText)
                .distinct()
                .sorted()
                .reduce((left, right) -> left + ", " + right)
                .orElse("-");

        List<LocalDateTime> approvedTimes = items.stream()
                .map(ColumnMigrationItem::migrationStatusDtm)
                .filter(java.util.Objects::nonNull)
                .sorted()
                .toList();
        String approvedAtRange = approvedTimes.isEmpty()
                ? "-"
                : formatMigrationDtm(approvedTimes.getFirst())
                + (approvedTimes.size() == 1 ? "" : " ~ " + formatMigrationDtm(approvedTimes.getLast()));

        return new MigrationSqlSummary(
                items.size(),
                executableItemCount,
                skippedItemCount,
                renameStatementCount,
                commentStatementCount,
                renameStatementCount + commentStatementCount,
                approverSummary,
                approvedAtRange
        );
    }

    private static String formatMigrationDtm(LocalDateTime value) {
        return value == null ? "-" : value.format(DISPLAY_TIME);
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static String statusLabel(String status) {
        return switch (status) {
            case "APPROVED" -> "승인";
            case "COMPLETED" -> "완료";
            case "EXCLUDED" -> "제외";
            default -> "대기";
        };
    }

    private static String executionResultLabel(String executionResult) {
        return switch (executionResult) {
            case "SUCCESS" -> "성공";
            case "FAILED" -> "실패";
            default -> executionResult;
        };
    }

    private static Optional<ColumnMigrationItem> findItem(List<ColumnMigrationItem> items, String selectedMigration) {
        String[] parts = selectedMigration.split("\\|", 3);
        if (parts.length != 3) {
            return Optional.empty();
        }
        return items.stream()
                .filter(item -> item.owner().equals(parts[0])
                        && item.tableName().equals(parts[1])
                        && item.physicalColumnName().equals(parts[2]))
                .findFirst();
    }

    private static boolean canChangeStatus(ColumnMigrationItem item, String migrationStatus) {
        return switch (migrationStatus) {
            case "APPROVED" -> !item.hasValidationIssue()
                    && ("PENDING".equals(item.migrationStatus()) || "EXCLUDED".equals(item.migrationStatus()));
            case "COMPLETED" -> !item.hasValidationIssue() && "APPROVED".equals(item.migrationStatus());
            case "EXCLUDED" -> !"COMPLETED".equals(item.migrationStatus()) && !"EXCLUDED".equals(item.migrationStatus());
            case "PENDING" -> !"COMPLETED".equals(item.migrationStatus()) && !"PENDING".equals(item.migrationStatus());
            default -> false;
        };
    }

    private static String migrationRedirect(String migrationStatus) {
        if (!hasText(migrationStatus)) {
            return "/migration/columns";
        }
        return "/migration/columns?migrationStatus=" + migrationStatus;
    }

    private static List<String> migrationExecutionHeaders() {
        return List.of("실행 ID", "결과", "결과 코드", "스키마", "테이블명", "컬럼명", "실행자", "실행 일시", "메모");
    }

    private static List<List<String>> migrationExecutionRows(List<ColumnMigrationExecution> logs) {
        return logs.stream()
                .map(log -> List.of(
                        text(log.executionId()),
                        text(log.resultLabel()),
                        text(log.executionResult()),
                        text(log.owner()),
                        text(log.tableName()),
                        text(log.columnName()),
                        text(log.executedBy()),
                        text(log.executedDtm()),
                        text(log.executionMessage())
                ))
                .toList();
    }

    private static ResponseEntity<byte[]> file(String filename, String contentType, byte[] body) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(filename, StandardCharsets.UTF_8)
                        .build()
                        .toString())
                .contentType(MediaType.parseMediaType(contentType))
                .body(body);
    }

    private static String csvName(String prefix) {
        return prefix + "-" + LocalDateTime.now().format(FILE_TIME) + ".csv";
    }

    private static String excelName(String prefix) {
        return prefix + "-" + LocalDateTime.now().format(FILE_TIME) + ".xlsx";
    }

    private static String excelContentType() {
        return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
    }

    private static String text(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private record MigrationSqlSummary(
            int approvedItemCount,
            int executableItemCount,
            int skippedItemCount,
            int renameStatementCount,
            int commentStatementCount,
            int statementCount,
            String approverSummary,
            String approvedAtRange
    ) {
    }
}
