package com.company.metadata.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

import com.company.metadata.domain.BatchRun;
import com.company.metadata.domain.CollectedColumn;
import com.company.metadata.domain.CollectedConstraint;
import com.company.metadata.domain.CollectedIndex;
import com.company.metadata.domain.CollectedTable;
import com.company.metadata.domain.TargetSchema;
import com.company.metadata.config.MetadataProperties;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class BatchRunRepository {

    private final JdbcTemplate jdbcTemplate;
    private final MetadataProperties metadataProperties;

    public BatchRunRepository(JdbcTemplate jdbcTemplate, MetadataProperties metadataProperties) {
        this.jdbcTemplate = jdbcTemplate;
        this.metadataProperties = metadataProperties;
    }

    public long nextRunId() {
        String sql = "oracle".equalsIgnoreCase(metadataProperties.sourceMode())
                ? "select meta_batch_run_seq.nextval from dual"
                : "select next value for meta_batch_run_seq";
        Number value = jdbcTemplate.queryForObject(sql, Number.class);
        return value.longValue();
    }

    public void startRun(long runId, List<String> owners) {
        jdbcTemplate.update("""
                insert into meta_batch_run (run_id, run_dtm, target_owner, status, message)
                values (?, current_timestamp, ?, 'RUNNING', '메타데이터 수집 실행 중')
                """, runId, String.join(",", owners));
    }

    public void completeRun(long runId, long tableCount, long columnCount) {
        jdbcTemplate.update("""
                update meta_batch_run
                   set completed_dtm = current_timestamp,
                       status = 'SUCCESS',
                       table_count = ?,
                       column_count = ?,
                       message = '메타데이터 수집 완료'
                 where run_id = ?
                """, tableCount, columnCount, runId);
    }

    public void failRun(long runId, String message) {
        jdbcTemplate.update("""
                update meta_batch_run
                   set completed_dtm = current_timestamp,
                       status = 'FAILED',
                       message = ?
                 where run_id = ?
                """, truncate(message), runId);
    }

    public List<TargetSchema> findEnabledTargetSchemas() {
        return jdbcTemplate.query("""
                select owner, enabled, description
                from meta_target_schema
                where enabled = 'Y'
                order by owner
                """, (rs, rowNum) -> new TargetSchema(
                rs.getString("owner"),
                "Y".equals(rs.getString("enabled")),
                rs.getString("description")
        ));
    }

    public List<TargetSchema> findAllTargetSchemas() {
        return jdbcTemplate.query("""
                select owner, enabled, description
                from meta_target_schema
                order by owner
                """, (rs, rowNum) -> new TargetSchema(
                rs.getString("owner"),
                "Y".equals(rs.getString("enabled")),
                rs.getString("description")
        ));
    }

    public boolean existsTargetSchema(String owner) {
        Integer count = jdbcTemplate.queryForObject("""
                select count(*)
                from meta_target_schema
                where owner = ?
                """, Integer.class, owner);
        return count != null && count > 0;
    }

    public void insertTargetSchema(String owner, boolean enabled, String description) {
        jdbcTemplate.update("""
                insert into meta_target_schema (owner, enabled, description)
                values (?, ?, ?)
                """, owner, enabled ? "Y" : "N", description);
    }

    public void updateTargetSchema(String owner, boolean enabled, String description) {
        jdbcTemplate.update("""
                update meta_target_schema
                   set enabled = ?,
                       description = ?
                 where owner = ?
                """, enabled ? "Y" : "N", description, owner);
    }

    public boolean hasFailedRuns() {
        Integer count = jdbcTemplate.queryForObject("""
                select count(*)
                from meta_batch_run
                where status = 'FAILED'
                """, Integer.class);
        return count != null && count > 0;
    }

    public List<BatchRun> findRecentRuns() {
        return jdbcTemplate.query("""
                select r.run_id, r.run_dtm, r.completed_dtm, r.target_owner, r.status,
                       r.table_count, r.column_count, count(c.change_id) as change_count, r.message
                from meta_batch_run r
                left join meta_change_history c
                    on c.run_id = r.run_id
                group by r.run_id, r.run_dtm, r.completed_dtm, r.target_owner, r.status,
                         r.table_count, r.column_count, r.message
                order by run_id desc
                fetch first 50 rows only
                """, (rs, rowNum) -> new BatchRun(
                rs.getLong("run_id"),
                getNullableDateTime(rs, "run_dtm"),
                getNullableDateTime(rs, "completed_dtm"),
                rs.getString("target_owner"),
                rs.getString("status"),
                rs.getLong("table_count"),
                rs.getLong("column_count"),
                rs.getLong("change_count"),
                rs.getString("message")
        ));
    }

    public void insertTables(long runId, List<CollectedTable> tables) {
        jdbcTemplate.batchUpdate("""
                insert into meta_table_info (
                    run_id, owner, table_name, table_comment, tablespace_name, num_rows, last_analyzed
                ) values (?, ?, ?, ?, ?, ?, ?)
                """, tables, 100, (ps, table) -> {
            ps.setLong(1, runId);
            ps.setString(2, table.owner());
            ps.setString(3, table.tableName());
            ps.setString(4, table.tableComment());
            ps.setString(5, table.tablespaceName());
            setNullableLong(ps, 6, table.numRows());
            ps.setTimestamp(7, table.lastAnalyzed() == null ? null : Timestamp.valueOf(table.lastAnalyzed()));
        });
    }

    public void insertColumns(long runId, List<CollectedColumn> columns) {
        jdbcTemplate.batchUpdate("""
                insert into meta_column_info (
                    run_id, owner, table_name, table_comment, column_id, column_name, column_comment,
                    data_type, data_length, data_precision, data_scale, nullable, data_default, primary_key, foreign_key
                ) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, columns, 200, (ps, column) -> {
            ps.setLong(1, runId);
            ps.setString(2, column.owner());
            ps.setString(3, column.tableName());
            ps.setString(4, column.tableComment());
            ps.setInt(5, column.columnId());
            ps.setString(6, column.columnName());
            ps.setString(7, column.columnComment());
            ps.setString(8, column.dataType());
            setNullableInteger(ps, 9, column.dataLength());
            setNullableInteger(ps, 10, column.dataPrecision());
            setNullableInteger(ps, 11, column.dataScale());
            ps.setString(12, column.nullable());
            ps.setString(13, column.dataDefault());
            ps.setString(14, column.primaryKey());
            ps.setString(15, column.foreignKey());
        });
    }

    public void insertConstraints(long runId, List<CollectedConstraint> constraints) {
        jdbcTemplate.batchUpdate("""
                insert into meta_constraint_info (
                    run_id, owner, table_name, constraint_name, constraint_type, column_name, position,
                    referenced_owner, referenced_constraint_name, referenced_table_name, referenced_column_name
                ) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, constraints, 200, (ps, constraint) -> {
            ps.setLong(1, runId);
            ps.setString(2, constraint.owner());
            ps.setString(3, constraint.tableName());
            ps.setString(4, constraint.constraintName());
            ps.setString(5, constraint.constraintType());
            ps.setString(6, constraint.columnName());
            setNullableInteger(ps, 7, constraint.position());
            ps.setString(8, constraint.referencedOwner());
            ps.setString(9, constraint.referencedConstraintName());
            ps.setString(10, constraint.referencedTableName());
            ps.setString(11, constraint.referencedColumnName());
        });
    }

    public void insertIndexes(long runId, List<CollectedIndex> indexes) {
        jdbcTemplate.batchUpdate("""
                insert into meta_index_info (
                    run_id, owner, table_name, index_name, uniqueness, column_name, column_position
                ) values (?, ?, ?, ?, ?, ?, ?)
                """, indexes, 200, (ps, index) -> {
            ps.setLong(1, runId);
            ps.setString(2, index.owner());
            ps.setString(3, index.tableName());
            ps.setString(4, index.indexName());
            ps.setString(5, index.uniqueness());
            ps.setString(6, index.columnName());
            setNullableInteger(ps, 7, index.columnPosition());
        });
    }

    private static void setNullableLong(java.sql.PreparedStatement ps, int index, Long value) throws SQLException {
        if (value == null) {
            ps.setNull(index, java.sql.Types.NUMERIC);
        } else {
            ps.setLong(index, value);
        }
    }

    private static void setNullableInteger(java.sql.PreparedStatement ps, int index, Integer value) throws SQLException {
        if (value == null) {
            ps.setNull(index, java.sql.Types.NUMERIC);
        } else {
            ps.setInt(index, value);
        }
    }

    private static LocalDateTime getNullableDateTime(ResultSet rs, String column) throws SQLException {
        Timestamp value = rs.getTimestamp(column);
        return value == null ? null : value.toLocalDateTime();
    }

    private static String truncate(String message) {
        if (message == null) {
            return null;
        }
        return message.length() > 4000 ? message.substring(0, 4000) : message;
    }
}
