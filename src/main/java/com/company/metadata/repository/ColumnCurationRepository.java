package com.company.metadata.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.company.metadata.config.MetadataProperties;
import com.company.metadata.domain.ColumnCommentAudit;
import com.company.metadata.domain.ColumnCommentAuditSearchCriteria;
import com.company.metadata.domain.ColumnMetadata;
import com.company.metadata.domain.ColumnMigrationExecution;
import com.company.metadata.domain.ColumnMigrationExecutionSearchCriteria;
import com.company.metadata.domain.ColumnMigrationItem;
import com.company.metadata.domain.ColumnOverrideForm;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Repository
public class ColumnCurationRepository {

    private final JdbcTemplate jdbcTemplate;
    private final MetadataProperties metadataProperties;

    public ColumnCurationRepository(JdbcTemplate jdbcTemplate, MetadataProperties metadataProperties) {
        this.jdbcTemplate = jdbcTemplate;
        this.metadataProperties = metadataProperties;
    }

    public ColumnMetadata findColumn(String owner, String tableName, String physicalColumnName) {
        return jdbcTemplate.queryForObject("""
                select owner, table_name, table_comment, column_id, physical_column_name, column_name,
                       column_comment, source_column_comment, override_yn, data_type, data_length,
                       data_precision, data_scale, nullable, data_default, primary_key, foreign_key
                from meta_column_dictionary
                where owner = ? and table_name = ? and physical_column_name = ?
                """, this::columnRow, owner, tableName, physicalColumnName);
    }

    @Transactional
    public void saveOverride(ColumnOverrideForm form, String updatedBy) {
        ColumnMetadata before = findColumn(form.owner(), form.tableName(), form.physicalColumnName());
        String displayColumnName = normalize(form.displayColumnName());
        String columnComment = normalize(form.columnComment());
        MigrationState previousState = findMigrationState(form.owner(), form.tableName(), form.physicalColumnName());
        MigrationState nextState = contentChanged(before, form.physicalColumnName(), displayColumnName, columnComment)
                ? new MigrationState("PENDING", null, null, null)
                : previousState;

        jdbcTemplate.update("""
                delete from meta_column_comment_override
                where owner = ? and table_name = ? and column_name = ?
                """, form.owner(), form.tableName(), form.physicalColumnName());

        if (StringUtils.hasText(displayColumnName) || StringUtils.hasText(columnComment)) {
            jdbcTemplate.update("""
                    insert into meta_column_comment_override (
                        owner, table_name, column_name, display_column_name, column_comment,
                        migration_status, migration_status_by, migration_status_dtm, migration_note, updated_by
                    ) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    form.owner(),
                    form.tableName(),
                    form.physicalColumnName(),
                    displayColumnName,
                    columnComment,
                    nextState.status(),
                    nextState.statusBy(),
                    nextState.statusDtm(),
                    nextState.note(),
                    updatedBy);
        }

        jdbcTemplate.update("""
                insert into meta_comment_audit (
                    audit_id, owner, table_name, column_name,
                    before_display_column_name, after_display_column_name,
                    before_column_comment, after_column_comment, updated_by
                ) values (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                nextAuditId(),
                form.owner(),
                form.tableName(),
                form.physicalColumnName(),
                before.columnName(),
                StringUtils.hasText(displayColumnName) ? displayColumnName : form.physicalColumnName(),
                before.columnComment(),
                columnComment,
                updatedBy);
    }

    @Transactional
    public void applyDisplayColumnName(
            String owner,
            String tableName,
            String physicalColumnName,
            String displayColumnName,
            String updatedBy
    ) {
        String existingComment = findOverrideComment(owner, tableName, physicalColumnName);
        saveOverride(
                new ColumnOverrideForm(owner, tableName, physicalColumnName, displayColumnName, existingComment),
                updatedBy
        );
    }

    public List<ColumnMigrationItem> findMigrationItems(String migrationStatus) {
        Map<MigrationKey, String> validationMessages = migrationValidationMessages();
        StringBuilder sql = new StringBuilder("""
                select owner, table_name, column_name, display_column_name, column_comment,
                       migration_status, migration_status_by, migration_status_dtm, migration_note,
                       updated_by, updated_dtm
                from meta_column_comment_override
                where 1 = 1
                """);
        List<Object> params = new java.util.ArrayList<>();
        if (StringUtils.hasText(migrationStatus)) {
            sql.append(" and migration_status = ? ");
            params.add(migrationStatus);
        }
        sql.append(" order by updated_dtm desc, owner, table_name, column_name ");

        return jdbcTemplate.query(sql.toString(), (rs, rowNum) -> {
            String owner = rs.getString("owner");
            String tableName = rs.getString("table_name");
            String physicalColumnName = rs.getString("column_name");
            String displayColumnName = rs.getString("display_column_name");
            String columnComment = rs.getString("column_comment");
            return new ColumnMigrationItem(
                    owner,
                    tableName,
                    physicalColumnName,
                    displayColumnName,
                    columnComment,
                    rs.getString("migration_status"),
                    rs.getString("migration_status_by"),
                    getNullableDateTime(rs, "migration_status_dtm"),
                    rs.getString("migration_note"),
                    rs.getString("updated_by"),
                    getNullableDateTime(rs, "updated_dtm"),
                    validationMessages.get(new MigrationKey(owner, tableName, physicalColumnName)),
                    renameSql(owner, tableName, physicalColumnName, displayColumnName),
                    commentSql(owner, tableName, StringUtils.hasText(displayColumnName) ? displayColumnName : physicalColumnName, columnComment)
            );
        }, params.toArray());
    }

    public boolean hasMigrationValidationIssue(String owner, String tableName, String columnName) {
        return migrationValidationMessages().containsKey(new MigrationKey(owner, tableName, columnName));
    }

    @Transactional
    public boolean deleteOverride(String owner, String tableName, String columnName, String updatedBy) {
        MigrationState state = findMigrationState(owner, tableName, columnName);
        if ("COMPLETED".equals(state.status())) {
            return false;
        }

        ColumnMetadata before = findColumn(owner, tableName, columnName);
        int deleted = jdbcTemplate.update("""
                delete from meta_column_comment_override
                where owner = ? and table_name = ? and column_name = ?
                """, owner, tableName, columnName);
        if (deleted == 0) {
            return false;
        }

        ColumnMetadata after = findColumn(owner, tableName, columnName);
        jdbcTemplate.update("""
                insert into meta_comment_audit (
                    audit_id, owner, table_name, column_name,
                    before_display_column_name, after_display_column_name,
                    before_column_comment, after_column_comment, updated_by
                ) values (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                nextAuditId(),
                owner,
                tableName,
                columnName,
                before.columnName(),
                after.columnName(),
                before.columnComment(),
                after.columnComment(),
                updatedBy);
        return true;
    }

    public void updateMigrationStatus(
            String owner,
            String tableName,
            String columnName,
            String migrationStatus,
            String note,
            String updatedBy
    ) {
        jdbcTemplate.update("""
                update meta_column_comment_override
                set migration_status = ?,
                    migration_status_by = ?,
                    migration_status_dtm = current_timestamp,
                    migration_note = ?
                where owner = ? and table_name = ? and column_name = ?
                """,
                migrationStatus,
                updatedBy,
                normalize(note),
                owner,
                tableName,
                columnName);
    }

    @Transactional
    public void recordMigrationExecution(
            String owner,
            String tableName,
            String columnName,
            String executionResult,
            String executionMessage,
            String executedBy
    ) {
        jdbcTemplate.update("""
                insert into meta_migration_execution_log (
                    execution_id, owner, table_name, column_name,
                    execution_result, execution_message, executed_by
                ) values (?, ?, ?, ?, ?, ?, ?)
                """,
                nextMigrationExecutionId(),
                owner,
                tableName,
                columnName,
                executionResult,
                normalize(executionMessage),
                executedBy);

        if ("SUCCESS".equals(executionResult)) {
            updateMigrationStatus(owner, tableName, columnName, "COMPLETED", executionMessage, executedBy);
        } else {
            jdbcTemplate.update("""
                    update meta_column_comment_override
                    set migration_status_by = ?,
                        migration_status_dtm = current_timestamp,
                        migration_note = ?
                    where owner = ? and table_name = ? and column_name = ?
                    """,
                    executedBy,
                    normalize(executionMessage),
                    owner,
                    tableName,
                    columnName);
        }
    }

    public List<ColumnMigrationExecution> findRecentMigrationExecutions() {
        return findMigrationExecutions(new ColumnMigrationExecutionSearchCriteria(null, null, null, null, null));
    }

    public List<ColumnMigrationExecution> findMigrationExecutions(ColumnMigrationExecutionSearchCriteria criteria) {
        StringBuilder sql = new StringBuilder("""
                select execution_id, owner, table_name, column_name,
                       execution_result, execution_message, executed_by, executed_dtm
                from meta_migration_execution_log
                where 1 = 1
                """);
        List<Object> params = new java.util.ArrayList<>();

        if (StringUtils.hasText(criteria.owner())) {
            sql.append(" and upper(owner) like ? ");
            params.add(like(criteria.owner()));
        }
        if (StringUtils.hasText(criteria.tableName())) {
            sql.append(" and upper(table_name) like ? ");
            params.add(like(criteria.tableName()));
        }
        if (StringUtils.hasText(criteria.columnName())) {
            sql.append(" and upper(column_name) like ? ");
            params.add(like(criteria.columnName()));
        }
        if (StringUtils.hasText(criteria.executionResult())) {
            sql.append(" and execution_result = ? ");
            params.add(criteria.executionResult());
        }
        if (StringUtils.hasText(criteria.executedBy())) {
            sql.append(" and upper(executed_by) like ? ");
            params.add(like(criteria.executedBy()));
        }

        sql.append(" order by execution_id desc fetch first 300 rows only ");
        return jdbcTemplate.query(sql.toString(), (rs, rowNum) -> new ColumnMigrationExecution(
                rs.getLong("execution_id"),
                rs.getString("owner"),
                rs.getString("table_name"),
                rs.getString("column_name"),
                rs.getString("execution_result"),
                rs.getString("execution_message"),
                rs.getString("executed_by"),
                getNullableDateTime(rs, "executed_dtm")
        ), params.toArray());
    }

    public List<ColumnCommentAudit> findAudits(ColumnCommentAuditSearchCriteria criteria) {
        StringBuilder sql = new StringBuilder("""
                select audit_id, owner, table_name, column_name,
                       before_display_column_name, after_display_column_name,
                       before_column_comment, after_column_comment,
                       updated_by, updated_dtm
                from meta_comment_audit
                where 1 = 1
                """);
        List<Object> params = new java.util.ArrayList<>();

        if (StringUtils.hasText(criteria.owner())) {
            sql.append(" and upper(owner) like ? ");
            params.add(like(criteria.owner()));
        }
        if (StringUtils.hasText(criteria.tableName())) {
            sql.append(" and upper(table_name) like ? ");
            params.add(like(criteria.tableName()));
        }
        if (StringUtils.hasText(criteria.columnName())) {
            sql.append(" and upper(column_name) like ? ");
            params.add(like(criteria.columnName()));
        }
        if (StringUtils.hasText(criteria.updatedBy())) {
            sql.append(" and upper(updated_by) like ? ");
            params.add(like(criteria.updatedBy()));
        }

        sql.append(" order by audit_id desc fetch first 300 rows only ");
        return jdbcTemplate.query(sql.toString(), (rs, rowNum) -> new ColumnCommentAudit(
                rs.getLong("audit_id"),
                rs.getString("owner"),
                rs.getString("table_name"),
                rs.getString("column_name"),
                rs.getString("before_display_column_name"),
                rs.getString("after_display_column_name"),
                rs.getString("before_column_comment"),
                rs.getString("after_column_comment"),
                rs.getString("updated_by"),
                getNullableDateTime(rs, "updated_dtm")
        ), params.toArray());
    }

    private long nextAuditId() {
        String sql = "oracle".equalsIgnoreCase(metadataProperties.sourceMode())
                ? "select meta_comment_audit_seq.nextval from dual"
                : "select next value for meta_comment_audit_seq";
        Number value = jdbcTemplate.queryForObject(sql, Number.class);
        return value.longValue();
    }

    private long nextMigrationExecutionId() {
        String sql = "oracle".equalsIgnoreCase(metadataProperties.sourceMode())
                ? "select meta_migration_execution_seq.nextval from dual"
                : "select next value for meta_migration_execution_seq";
        Number value = jdbcTemplate.queryForObject(sql, Number.class);
        return value.longValue();
    }

    private MigrationState findMigrationState(String owner, String tableName, String columnName) {
        return jdbcTemplate.query("""
                select migration_status, migration_status_by, migration_status_dtm, migration_note
                from meta_column_comment_override
                where owner = ? and table_name = ? and column_name = ?
                """, rs -> {
            if (!rs.next()) {
                return new MigrationState("PENDING", null, null, null);
            }
            String status = rs.getString("migration_status");
            return new MigrationState(
                    StringUtils.hasText(status) ? status : "PENDING",
                    rs.getString("migration_status_by"),
                    getNullableDateTime(rs, "migration_status_dtm"),
                    rs.getString("migration_note")
            );
        }, owner, tableName, columnName);
    }

    private String findOverrideComment(String owner, String tableName, String columnName) {
        return jdbcTemplate.query("""
                select column_comment
                from meta_column_comment_override
                where owner = ? and table_name = ? and column_name = ?
                """, rs -> rs.next() ? rs.getString("column_comment") : null, owner, tableName, columnName);
    }

    private Map<MigrationKey, String> migrationValidationMessages() {
        Map<TargetKey, List<String>> sourcesByTarget = new LinkedHashMap<>();
        jdbcTemplate.query("""
                select c.owner,
                       c.table_name,
                       c.column_name as physical_column_name,
                       coalesce(nullif(trim(o.display_column_name), ''), c.column_name) as target_column_name
                from meta_column_info c
                join (
                    select max(run_id) as run_id
                    from meta_batch_run
                    where status = 'SUCCESS'
                ) latest
                    on latest.run_id = c.run_id
                left join meta_column_comment_override o
                    on o.owner = c.owner
                   and o.table_name = c.table_name
                   and o.column_name = c.column_name
                   and o.migration_status in ('PENDING', 'APPROVED', 'EXCLUDED')
                order by c.owner, c.table_name, target_column_name, c.column_name
                """, rs -> {
            String owner = rs.getString("owner");
            String tableName = rs.getString("table_name");
            String physicalColumnName = rs.getString("physical_column_name");
            String targetColumnName = rs.getString("target_column_name");
            sourcesByTarget
                    .computeIfAbsent(new TargetKey(owner, tableName, targetColumnName), key -> new ArrayList<>())
                    .add(physicalColumnName);
        });

        Map<MigrationKey, String> messages = new LinkedHashMap<>();
        sourcesByTarget.forEach((target, sources) -> {
            if (sources.size() < 2) {
                return;
            }
            String message = "컬럼명 충돌: 최종 컬럼명 " + target.targetColumnName()
                    + "이(가) " + String.join(", ", sources) + "에 중복됩니다.";
            for (String source : sources) {
                messages.put(new MigrationKey(target.owner(), target.tableName(), source), message);
            }
        });
        return messages;
    }

    private static boolean contentChanged(
            ColumnMetadata before,
            String physicalColumnName,
            String displayColumnName,
            String columnComment
    ) {
        String nextDisplayName = StringUtils.hasText(displayColumnName) ? displayColumnName : physicalColumnName;
        return !Objects.equals(before.columnName(), nextDisplayName)
                || !Objects.equals(before.columnComment(), columnComment);
    }

    private ColumnMetadata columnRow(ResultSet rs, int rowNum) throws SQLException {
        return new ColumnMetadata(
                rs.getString("owner"),
                rs.getString("table_name"),
                rs.getString("table_comment"),
                rs.getInt("column_id"),
                rs.getString("physical_column_name"),
                rs.getString("column_name"),
                rs.getString("column_comment"),
                rs.getString("source_column_comment"),
                "Y".equals(rs.getString("override_yn")),
                rs.getString("data_type"),
                getNullableInteger(rs, "data_length"),
                getNullableInteger(rs, "data_precision"),
                getNullableInteger(rs, "data_scale"),
                rs.getString("nullable"),
                rs.getString("data_default"),
                "Y".equals(rs.getString("primary_key")),
                "Y".equals(rs.getString("foreign_key"))
        );
    }

    private static String renameSql(String owner, String tableName, String physicalColumnName, String displayColumnName) {
        if (!StringUtils.hasText(displayColumnName) || physicalColumnName.equals(displayColumnName)) {
            return "";
        }
        return "ALTER TABLE " + q(owner) + "." + q(tableName) + " RENAME COLUMN "
                + q(physicalColumnName) + " TO " + q(displayColumnName) + ";";
    }

    private static String commentSql(String owner, String tableName, String columnName, String columnComment) {
        if (!StringUtils.hasText(columnComment)) {
            return "";
        }
        return "COMMENT ON COLUMN " + q(owner) + "." + q(tableName) + "." + q(columnName)
                + " IS '" + columnComment.replace("'", "''") + "';";
    }

    private static String q(String value) {
        return value;
    }

    private static String normalize(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private static String like(String value) {
        return "%" + value.trim().toUpperCase() + "%";
    }

    private static Integer getNullableInteger(ResultSet rs, String column) throws SQLException {
        int value = rs.getInt(column);
        return rs.wasNull() ? null : value;
    }

    private static LocalDateTime getNullableDateTime(ResultSet rs, String column) throws SQLException {
        Timestamp value = rs.getTimestamp(column);
        return value == null ? null : value.toLocalDateTime();
    }

    private record MigrationState(
            String status,
            String statusBy,
            LocalDateTime statusDtm,
            String note
    ) {
    }

    private record MigrationKey(String owner, String tableName, String columnName) {
    }

    private record TargetKey(String owner, String tableName, String targetColumnName) {
    }
}
