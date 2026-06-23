package com.company.metadata.controller;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import com.company.metadata.domain.ChangeHistory;
import com.company.metadata.domain.ChangeSearchCriteria;
import com.company.metadata.domain.ColumnMetadata;
import com.company.metadata.domain.ColumnSearchCriteria;
import com.company.metadata.domain.ColumnStandardIssue;
import com.company.metadata.domain.ColumnStandardSearchCriteria;
import com.company.metadata.domain.ConstraintMetadata;
import com.company.metadata.domain.ConstraintSearchCriteria;
import com.company.metadata.domain.IndexMetadata;
import com.company.metadata.domain.IndexSearchCriteria;
import com.company.metadata.domain.MissingCommentSearchCriteria;
import com.company.metadata.domain.TableMetadata;
import com.company.metadata.domain.TableSearchCriteria;
import com.company.metadata.service.ChangeHistoryService;
import com.company.metadata.service.ExportFileService;
import com.company.metadata.service.MetadataService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class DownloadController {

    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final MetadataService metadataService;
    private final ChangeHistoryService changeHistoryService;
    private final ExportFileService exportFileService;

    public DownloadController(
            MetadataService metadataService,
            ChangeHistoryService changeHistoryService,
            ExportFileService exportFileService
    ) {
        this.metadataService = metadataService;
        this.changeHistoryService = changeHistoryService;
        this.exportFileService = exportFileService;
    }

    @GetMapping("/download/tables.csv")
    public ResponseEntity<byte[]> tablesCsv(
            @RequestParam(required = false) String owner,
            @RequestParam(required = false) String tableName,
            @RequestParam(required = false) String tableComment,
            @RequestParam(required = false) Boolean missingComment
    ) {
        List<TableMetadata> tables = metadataService.findTables(new TableSearchCriteria(owner, tableName, tableComment, missingComment));
        return file(csvName("tables"), "text/csv; charset=UTF-8", exportFileService.csv(tableHeaders(), tableRows(tables)));
    }

    @GetMapping("/download/tables.xlsx")
    public ResponseEntity<byte[]> tablesExcel(
            @RequestParam(required = false) String owner,
            @RequestParam(required = false) String tableName,
            @RequestParam(required = false) String tableComment,
            @RequestParam(required = false) Boolean missingComment
    ) {
        List<TableMetadata> tables = metadataService.findTables(new TableSearchCriteria(owner, tableName, tableComment, missingComment));
        return file(excelName("tables"), excelContentType(),
                exportFileService.excel("tables", tableHeaders(), tableRows(tables)));
    }

    @GetMapping("/download/columns.csv")
    public ResponseEntity<byte[]> columnsCsv(
            @RequestParam(required = false) String tableName,
            @RequestParam(required = false) String columnName,
            @RequestParam(required = false) String columnComment,
            @RequestParam(required = false) String dataType,
            @RequestParam(required = false) String nullable,
            @RequestParam(required = false) Boolean primaryKey
    ) {
        List<ColumnMetadata> columns = metadataService.findColumns(new ColumnSearchCriteria(
                tableName, columnName, columnComment, dataType, nullable, primaryKey));
        return file(csvName("columns"), "text/csv; charset=UTF-8", exportFileService.csv(columnHeaders(), columnRows(columns)));
    }

    @GetMapping("/download/columns.xlsx")
    public ResponseEntity<byte[]> columnsExcel(
            @RequestParam(required = false) String tableName,
            @RequestParam(required = false) String columnName,
            @RequestParam(required = false) String columnComment,
            @RequestParam(required = false) String dataType,
            @RequestParam(required = false) String nullable,
            @RequestParam(required = false) Boolean primaryKey
    ) {
        List<ColumnMetadata> columns = metadataService.findColumns(new ColumnSearchCriteria(
                tableName, columnName, columnComment, dataType, nullable, primaryKey));
        return file(excelName("columns"), excelContentType(),
                exportFileService.excel("columns", columnHeaders(), columnRows(columns)));
    }

    @GetMapping("/download/constraints.csv")
    public ResponseEntity<byte[]> constraintsCsv(
            @RequestParam(required = false) String owner,
            @RequestParam(required = false) String tableName,
            @RequestParam(required = false) String constraintName,
            @RequestParam(required = false) String constraintType
    ) {
        List<ConstraintMetadata> constraints = metadataService.findConstraints(new ConstraintSearchCriteria(
                owner, tableName, constraintName, constraintType));
        return file(csvName("constraints"), "text/csv; charset=UTF-8",
                exportFileService.csv(constraintHeaders(), constraintRows(constraints)));
    }

    @GetMapping("/download/constraints.xlsx")
    public ResponseEntity<byte[]> constraintsExcel(
            @RequestParam(required = false) String owner,
            @RequestParam(required = false) String tableName,
            @RequestParam(required = false) String constraintName,
            @RequestParam(required = false) String constraintType
    ) {
        List<ConstraintMetadata> constraints = metadataService.findConstraints(new ConstraintSearchCriteria(
                owner, tableName, constraintName, constraintType));
        return file(excelName("constraints"), excelContentType(),
                exportFileService.excel("constraints", constraintHeaders(), constraintRows(constraints)));
    }

    @GetMapping("/download/indexes.csv")
    public ResponseEntity<byte[]> indexesCsv(
            @RequestParam(required = false) String owner,
            @RequestParam(required = false) String tableName,
            @RequestParam(required = false) String indexName,
            @RequestParam(required = false) Boolean uniqueOnly
    ) {
        List<IndexMetadata> indexes = metadataService.findIndexes(new IndexSearchCriteria(
                owner, tableName, indexName, uniqueOnly));
        return file(csvName("indexes"), "text/csv; charset=UTF-8",
                exportFileService.csv(indexHeaders(), indexRows(indexes)));
    }

    @GetMapping("/download/indexes.xlsx")
    public ResponseEntity<byte[]> indexesExcel(
            @RequestParam(required = false) String owner,
            @RequestParam(required = false) String tableName,
            @RequestParam(required = false) String indexName,
            @RequestParam(required = false) Boolean uniqueOnly
    ) {
        List<IndexMetadata> indexes = metadataService.findIndexes(new IndexSearchCriteria(
                owner, tableName, indexName, uniqueOnly));
        return file(excelName("indexes"), excelContentType(),
                exportFileService.excel("indexes", indexHeaders(), indexRows(indexes)));
    }

    @GetMapping("/download/missing-comments.csv")
    public ResponseEntity<byte[]> missingCommentsCsv(
            @RequestParam(required = false) String owner,
            @RequestParam(required = false) String tableName
    ) {
        MissingCommentSearchCriteria criteria = new MissingCommentSearchCriteria(owner, tableName);
        List<TableMetadata> tables = metadataService.findMissingTableComments(criteria);
        List<ColumnMetadata> columns = metadataService.findMissingColumnComments(criteria);
        return file(csvName("missing-comments"), "text/csv; charset=UTF-8",
                exportFileService.csv(missingCommentHeaders(), missingCommentRows(tables, columns)));
    }

    @GetMapping("/download/missing-comments.xlsx")
    public ResponseEntity<byte[]> missingCommentsExcel(
            @RequestParam(required = false) String owner,
            @RequestParam(required = false) String tableName
    ) {
        MissingCommentSearchCriteria criteria = new MissingCommentSearchCriteria(owner, tableName);
        List<TableMetadata> tables = metadataService.findMissingTableComments(criteria);
        List<ColumnMetadata> columns = metadataService.findMissingColumnComments(criteria);
        return file(excelName("missing-comments"), excelContentType(),
                exportFileService.excel("missing-comments", missingCommentHeaders(), missingCommentRows(tables, columns)));
    }

    @GetMapping("/download/column-standards.csv")
    public ResponseEntity<byte[]> columnStandardsCsv(
            @RequestParam(required = false) String owner,
            @RequestParam(required = false) String tableName,
            @RequestParam(required = false) String columnName,
            @RequestParam(required = false) String issueType
    ) {
        List<ColumnStandardIssue> issues = metadataService.findColumnStandardIssues(
                new ColumnStandardSearchCriteria(owner, tableName, columnName, issueType));
        return file(csvName("column-standards"), "text/csv; charset=UTF-8",
                exportFileService.csv(columnStandardHeaders(), columnStandardRows(issues)));
    }

    @GetMapping("/download/column-standards.xlsx")
    public ResponseEntity<byte[]> columnStandardsExcel(
            @RequestParam(required = false) String owner,
            @RequestParam(required = false) String tableName,
            @RequestParam(required = false) String columnName,
            @RequestParam(required = false) String issueType
    ) {
        List<ColumnStandardIssue> issues = metadataService.findColumnStandardIssues(
                new ColumnStandardSearchCriteria(owner, tableName, columnName, issueType));
        return file(excelName("column-standards"), excelContentType(),
                exportFileService.excel("column-standards", columnStandardHeaders(), columnStandardRows(issues)));
    }

    @GetMapping("/download/changes.csv")
    public ResponseEntity<byte[]> changesCsv(
            @RequestParam(required = false) Long runId,
            @RequestParam(required = false) String owner,
            @RequestParam(required = false) String tableName,
            @RequestParam(required = false) String columnName,
            @RequestParam(required = false) String changeType
    ) {
        List<ChangeHistory> changes = changeHistoryService.findChanges(new ChangeSearchCriteria(
                runId, owner, tableName, columnName, changeType));
        return file(csvName("changes"), "text/csv; charset=UTF-8", exportFileService.csv(changeHeaders(), changeRows(changes)));
    }

    @GetMapping("/download/changes.xlsx")
    public ResponseEntity<byte[]> changesExcel(
            @RequestParam(required = false) Long runId,
            @RequestParam(required = false) String owner,
            @RequestParam(required = false) String tableName,
            @RequestParam(required = false) String columnName,
            @RequestParam(required = false) String changeType
    ) {
        List<ChangeHistory> changes = changeHistoryService.findChanges(new ChangeSearchCriteria(
                runId, owner, tableName, columnName, changeType));
        return file(excelName("changes"), excelContentType(),
                exportFileService.excel("changes", changeHeaders(), changeRows(changes)));
    }

    private static ResponseEntity<byte[]> file(String filename, String contentType, byte[] body) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(filename, java.nio.charset.StandardCharsets.UTF_8)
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

    private static List<String> tableHeaders() {
        return List.of("스키마", "테이블명", "테이블 설명", "컬럼 수", "PK 여부", "테이블스페이스", "통계 행 수", "분석 일시");
    }

    private static List<List<String>> tableRows(List<TableMetadata> tables) {
        return tables.stream()
                .map(table -> List.of(
                        text(table.owner()),
                        text(table.tableName()),
                        text(table.tableComment()),
                        text(table.columnCount()),
                        table.hasPrimaryKey() ? "Y" : "N",
                        text(table.tablespaceName()),
                        text(table.numRows()),
                        text(table.lastAnalyzed())
                ))
                .toList();
    }

    private static List<String> columnHeaders() {
        return List.of("스키마", "테이블명", "테이블 설명", "순서", "원본 컬럼명", "표시 컬럼명", "컬럼 설명", "수정 여부",
                "데이터 타입", "길이", "Precision", "Scale", "NULL 허용", "기본값", "PK 여부", "FK 여부");
    }

    private static List<List<String>> columnRows(List<ColumnMetadata> columns) {
        return columns.stream()
                .map(column -> List.of(
                        text(column.owner()),
                        text(column.tableName()),
                        text(column.tableComment()),
                        text(column.columnId()),
                        text(column.physicalColumnName()),
                        text(column.columnName()),
                        text(column.columnComment()),
                        column.overridden() ? "Y" : "N",
                        text(column.dataType()),
                        text(column.dataLength()),
                        text(column.dataPrecision()),
                        text(column.dataScale()),
                        text(column.nullable()),
                        text(column.dataDefault()),
                        column.primaryKey() ? "Y" : "N",
                        column.foreignKey() ? "Y" : "N"
                ))
                .toList();
    }

    private static List<String> constraintHeaders() {
        return List.of("스키마", "테이블명", "제약조건명", "유형", "컬럼명", "순서",
                "참조 스키마", "참조 제약조건", "참조 테이블", "참조 컬럼");
    }

    private static List<List<String>> constraintRows(List<ConstraintMetadata> constraints) {
        return constraints.stream()
                .map(constraint -> List.of(
                        text(constraint.owner()),
                        text(constraint.tableName()),
                        text(constraint.constraintName()),
                        text(constraint.constraintType()),
                        text(constraint.columnName()),
                        text(constraint.position()),
                        text(constraint.referencedOwner()),
                        text(constraint.referencedConstraintName()),
                        text(constraint.referencedTableName()),
                        text(constraint.referencedColumnName())
                ))
                .toList();
    }

    private static List<String> indexHeaders() {
        return List.of("스키마", "테이블명", "인덱스명", "Unique 여부", "컬럼명", "순서");
    }

    private static List<List<String>> indexRows(List<IndexMetadata> indexes) {
        return indexes.stream()
                .map(index -> List.of(
                        text(index.owner()),
                        text(index.tableName()),
                        text(index.indexName()),
                        text(index.uniqueness()),
                        text(index.columnName()),
                        text(index.columnPosition())
                ))
                .toList();
    }

    private static List<String> missingCommentHeaders() {
        return List.of("대상구분", "스키마", "테이블명", "컬럼명", "데이터 타입", "NULL 허용", "PK 여부", "FK 여부", "비고");
    }

    private static List<List<String>> missingCommentRows(List<TableMetadata> tables, List<ColumnMetadata> columns) {
        List<List<String>> rows = new java.util.ArrayList<>();
        for (TableMetadata table : tables) {
            rows.add(List.of(
                    "TABLE",
                    text(table.owner()),
                    text(table.tableName()),
                    "",
                    "",
                    "",
                    table.hasPrimaryKey() ? "Y" : "N",
                    "",
                    "테이블 설명 미작성"
            ));
        }
        for (ColumnMetadata column : columns) {
            rows.add(List.of(
                    "COLUMN",
                    text(column.owner()),
                    text(column.tableName()),
                    text(column.columnName()),
                    text(column.dataType()),
                    text(column.nullable()),
                    column.primaryKey() ? "Y" : "N",
                    column.foreignKey() ? "Y" : "N",
                    "컬럼 설명 미작성"
            ));
        }
        return rows;
    }

    private static List<String> columnStandardHeaders() {
        return List.of("스키마", "테이블명", "컬럼명", "심각도", "위반 유형", "위반 코드", "점검 내용", "권장 이름");
    }

    private static List<List<String>> columnStandardRows(List<ColumnStandardIssue> issues) {
        return issues.stream()
                .map(issue -> List.of(
                        text(issue.owner()),
                        text(issue.tableName()),
                        text(issue.columnName()),
                        text(issue.severityLabel()),
                        text(issue.issueTypeLabel()),
                        text(issue.issueType()),
                        text(issue.message()),
                        text(issue.suggestion())
                ))
                .toList();
    }

    private static List<String> changeHeaders() {
        return List.of("CHANGE_ID", "RUN_ID", "변경 일시", "스키마", "테이블명", "컬럼명",
                "변경 유형", "변경 전", "변경 후");
    }

    private static List<List<String>> changeRows(List<ChangeHistory> changes) {
        return changes.stream()
                .map(change -> List.of(
                        text(change.changeId()),
                        text(change.runId()),
                        text(change.changeDtm()),
                        text(change.owner()),
                        text(change.tableName()),
                        text(change.columnName()),
                        text(change.changeType()),
                        text(change.beforeValue()),
                        text(change.afterValue())
                ))
                .toList();
    }

    private static String text(Object value) {
        return value == null ? "" : String.valueOf(value);
    }
}
