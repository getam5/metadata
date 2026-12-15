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
import com.company.metadata.domain.ChangeHistory;
import com.company.metadata.domain.ChangeSearchCriteria;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

@Repository
public class ChangeHistoryRepository {

    private final JdbcTemplate jdbcTemplate;
    private final MetadataProperties metadataProperties;

    public ChangeHistoryRepository(JdbcTemplate jdbcTemplate, MetadataProperties metadataProperties) {
        this.jdbcTemplate = jdbcTemplate;
        this.metadataProperties = metadataProperties;
    }

    public void generateChanges(long currentRunId) {
        Long previousRunId = findPreviousSuccessfulRunId(currentRunId);
        if (previousRunId == null) {
            return;
        }
        List<PendingChange> changes = new ArrayList<>();
        compareTables(currentRunId, previousRunId, changes);
        compareColumns(currentRunId, previousRunId, changes);
        compareConstraints(currentRunId, previousRunId, changes);
        compareIndexes(currentRunId, previousRunId, changes);
        insertChanges(changes);
    }

    public List<ChangeHistory> findChanges(ChangeSearchCriteria criteria) {
        StringBuilder sql = new StringBuilder("""
                select change_id, run_id, owner, table_name, column_name, change_type,
                       before_value, after_value, change_dtm
                from meta_change_history
                where 1 = 1
                """);
        List<Object> params = new ArrayList<>();

        if (criteria.runId() != null) {
            sql.append(" and run_id = ? ");
            params.add(criteria.runId());
        }
        if (hasText(criteria.owner())) {
            sql.append(" and upper(owner) like ? ");
            params.add(like(criteria.owner()));
        }
        if (hasText(criteria.tableName())) {
            sql.append(" and upper(table_name) like ? ");
            params.add(like(criteria.tableName()));
        }
        if (hasText(criteria.columnName())) {
            sql.append(" and upper(column_name) like ? ");
            params.add(like(criteria.columnName()));
        }
        if (hasText(criteria.changeType())) {
            sql.append(" and change_type = ? ");
            params.add(criteria.changeType());
        }

        sql.append(" order by change_id desc fetch first 300 rows only ");
        return jdbcTemplate.query(sql.toString(), (rs, rowNum) -> new ChangeHistory(
                rs.getLong("change_id"),
                rs.getLong("run_id"),
                rs.getString("owner"),
                rs.getString("table_name"),
                rs.getString("column_name"),
                rs.getString("change_type"),
                rs.getString("before_value"),
                rs.getString("after_value"),
                getNullableDateTime(rs, "change_dtm")
        ), params.toArray());
    }

    public List<String> findChangeTypes() {
        return jdbcTemplate.queryForList("""
                select distinct change_type
                from meta_change_history
                order by change_type
                """, String.class);
    }

    private Long findPreviousSuccessfulRunId(long currentRunId) {
        return jdbcTemplate.query("""
                select max(run_id)
                from meta_batch_run
                where status = 'SUCCESS'
                  and run_id < ?
                """, rs -> rs.next() ? getNullableLong(rs, 1) : null, currentRunId);
    }

    private void compareTables(long currentRunId, long previousRunId, List<PendingChange> changes) {
        Map<String, TableSnapshot> previous = tableSnapshots(previousRunId);
        Map<String, TableSnapshot> current = tableSnapshots(currentRunId);

        for (TableSnapshot cur : current.values()) {
            TableSnapshot prev = previous.get(cur.key());
            if (prev == null) {
                changes.add(new PendingChange(currentRunId, cur.owner(), cur.tableName(), null,
                        "TABLE_ADDED", null, cur.tableName()));
                continue;
            }
            addIfChanged(changes, currentRunId, cur.owner(), cur.tableName(), null,
                    "TABLE_COMMENT_CHANGED", prev.tableComment(), cur.tableComment());
        }

        for (TableSnapshot prev : previous.values()) {
            if (!current.containsKey(prev.key())) {
                changes.add(new PendingChange(currentRunId, prev.owner(), prev.tableName(), null,
                        "TABLE_DELETED", prev.tableName(), null));
            }
        }
    }

    private void compareColumns(long currentRunId, long previousRunId, List<PendingChange> changes) {
        Map<String, ColumnSnapshot> previous = columnSnapshots(previousRunId);
        Map<String, ColumnSnapshot> current = columnSnapshots(currentRunId);

        for (ColumnSnapshot cur : current.values()) {
            ColumnSnapshot prev = previous.get(cur.key());
            if (prev == null) {
                changes.add(new PendingChange(currentRunId, cur.owner(), cur.tableName(), cur.columnName(),
                        "COLUMN_ADDED", null, cur.columnName()));
                continue;
            }
            addIfChanged(changes, currentRunId, cur.owner(), cur.tableName(), cur.columnName(),
                    "DATA_TYPE_CHANGED", prev.dataType(), cur.dataType());
            addIfChanged(changes, currentRunId, cur.owner(), cur.tableName(), cur.columnName(),
                    "DATA_LENGTH_CHANGED", prev.dataLength(), cur.dataLength());
            addIfChanged(changes, currentRunId, cur.owner(), cur.tableName(), cur.columnName(),
                    "DATA_PRECISION_CHANGED", prev.dataPrecision(), cur.dataPrecision());
            addIfChanged(changes, currentRunId, cur.owner(), cur.tableName(), cur.columnName(),
                    "DATA_SCALE_CHANGED", prev.dataScale(), cur.dataScale());
            addIfChanged(changes, currentRunId, cur.owner(), cur.tableName(), cur.columnName(),
                    "NULLABLE_CHANGED", prev.nullable(), cur.nullable());
            addIfChanged(changes, currentRunId, cur.owner(), cur.tableName(), cur.columnName(),
                    "DATA_DEFAULT_CHANGED", prev.dataDefault(), cur.dataDefault());
            addIfChanged(changes, currentRunId, cur.owner(), cur.tableName(), cur.columnName(),
                    "COLUMN_COMMENT_CHANGED", prev.columnComment(), cur.columnComment());
            addIfChanged(changes, currentRunId, cur.owner(), cur.tableName(), cur.columnName(),
                    "PRIMARY_KEY_CHANGED", prev.primaryKey(), cur.primaryKey());
            addIfChanged(changes, currentRunId, cur.owner(), cur.tableName(), cur.columnName(),
                    "FOREIGN_KEY_CHANGED", prev.foreignKey(), cur.foreignKey());
        }

        for (ColumnSnapshot prev : previous.values()) {
            if (!current.containsKey(prev.key())) {
                changes.add(new PendingChange(currentRunId, prev.owner(), prev.tableName(), prev.columnName(),
                        "COLUMN_DELETED", prev.columnName(), null));
            }
        }
    }

    private Map<String, TableSnapshot> tableSnapshots(long runId) {
        List<TableSnapshot> snapshots = jdbcTemplate.query("""
                select owner, table_name, table_comment
                from meta_table_info
                where run_id = ?
                order by owner, table_name
                """, (rs, rowNum) -> new TableSnapshot(
                rs.getString("owner"),
                rs.getString("table_name"),
                rs.getString("table_comment")
        ), runId);
        Map<String, TableSnapshot> result = new LinkedHashMap<>();
        for (TableSnapshot snapshot : snapshots) {
            result.put(snapshot.key(), snapshot);
        }
        return result;
    }

    private Map<String, ColumnSnapshot> columnSnapshots(long runId) {
        List<ColumnSnapshot> snapshots = jdbcTemplate.query("""
                select owner, table_name, column_name, column_comment, data_type, data_length,
                       data_precision, data_scale, nullable, data_default, primary_key, foreign_key
                from meta_column_info
                where run_id = ?
                order by owner, table_name, column_name
                """, (rs, rowNum) -> new ColumnSnapshot(
                rs.getString("owner"),
                rs.getString("table_name"),
                rs.getString("column_name"),
                rs.getString("column_comment"),
                rs.getString("data_type"),
                rs.getString("data_length"),
                rs.getString("data_precision"),
                rs.getString("data_scale"),
                rs.getString("nullable"),
                rs.getString("data_default"),
                rs.getString("primary_key"),
                rs.getString("foreign_key")
        ), runId);
        Map<String, ColumnSnapshot> result = new LinkedHashMap<>();
        for (ColumnSnapshot snapshot : snapshots) {
            result.put(snapshot.key(), snapshot);
        }
        return result;
    }

    private void compareConstraints(long currentRunId, long previousRunId, List<PendingChange> changes) {
        Map<String, ConstraintSnapshot> previous = constraintSnapshots(previousRunId);
        Map<String, ConstraintSnapshot> current = constraintSnapshots(currentRunId);

        for (ConstraintSnapshot cur : current.values()) {
            ConstraintSnapshot prev = previous.get(cur.key());
            if (prev == null) {
                changes.add(new PendingChange(currentRunId, cur.owner(), cur.tableName(), null,
                        "CONSTRAINT_ADDED", null, cur.summary()));
                continue;
            }
            addIfChanged(changes, currentRunId, cur.owner(), cur.tableName(), null,
                    "CONSTRAINT_TYPE_CHANGED", prev.typeSummary(), cur.typeSummary());
            addIfChanged(changes, currentRunId, cur.owner(), cur.tableName(), null,
                    "CONSTRAINT_COLUMNS_CHANGED", prev.columnSummary(), cur.columnSummary());
            addIfChanged(changes, currentRunId, cur.owner(), cur.tableName(), null,
                    "CONSTRAINT_REFERENCE_CHANGED", prev.referenceSummary(), cur.referenceSummary());
        }

        for (ConstraintSnapshot prev : previous.values()) {
            if (!current.containsKey(prev.key())) {
                changes.add(new PendingChange(currentRunId, prev.owner(), prev.tableName(), null,
                        "CONSTRAINT_DELETED", prev.summary(), null));
            }
        }
    }

    private void compareIndexes(long currentRunId, long previousRunId, List<PendingChange> changes) {
        Map<String, IndexSnapshot> previous = indexSnapshots(previousRunId);
        Map<String, IndexSnapshot> current = indexSnapshots(currentRunId);

        for (IndexSnapshot cur : current.values()) {
            IndexSnapshot prev = previous.get(cur.key());
            if (prev == null) {
                changes.add(new PendingChange(currentRunId, cur.owner(), cur.tableName(), null,
                        "INDEX_ADDED", null, cur.summary()));
                continue;
            }
            addIfChanged(changes, currentRunId, cur.owner(), cur.tableName(), null,
                    "INDEX_UNIQUENESS_CHANGED", prev.uniquenessSummary(), cur.uniquenessSummary());
            addIfChanged(changes, currentRunId, cur.owner(), cur.tableName(), null,
                    "INDEX_COLUMNS_CHANGED", prev.columnSummary(), cur.columnSummary());
        }

        for (IndexSnapshot prev : previous.values()) {
            if (!current.containsKey(prev.key())) {
                changes.add(new PendingChange(currentRunId, prev.owner(), prev.tableName(), null,
                        "INDEX_DELETED", prev.summary(), null));
            }
        }
    }

    private Map<String, ConstraintSnapshot> constraintSnapshots(long runId) {
        List<ConstraintRow> rows = jdbcTemplate.query("""
                select owner, table_name, constraint_name, constraint_type, column_name, position,
                       referenced_owner, referenced_constraint_name, referenced_table_name, referenced_column_name
                from meta_constraint_info
                where run_id = ?
                order by owner, table_name, constraint_name, position, column_name
                """, (rs, rowNum) -> new ConstraintRow(
                rs.getString("owner"),
                rs.getString("table_name"),
                rs.getString("constraint_name"),
                rs.getString("constraint_type"),
                rs.getString("column_name"),
                rs.getString("referenced_owner"),
                rs.getString("referenced_constraint_name"),
                rs.getString("referenced_table_name"),
                rs.getString("referenced_column_name")
        ), runId);

        Map<String, ConstraintAccumulator> grouped = new LinkedHashMap<>();
        for (ConstraintRow row : rows) {
            String key = row.owner() + "." + row.tableName() + "." + row.constraintName();
            grouped.computeIfAbsent(key, ignored -> new ConstraintAccumulator(row)).add(row);
        }

        Map<String, ConstraintSnapshot> result = new LinkedHashMap<>();
        for (ConstraintAccumulator accumulator : grouped.values()) {
            ConstraintSnapshot snapshot = accumulator.snapshot();
            result.put(snapshot.key(), snapshot);
        }
        return result;
    }

    private Map<String, IndexSnapshot> indexSnapshots(long runId) {
        List<IndexRow> rows = jdbcTemplate.query("""
                select owner, table_name, index_name, uniqueness, column_name, column_position
                from meta_index_info
                where run_id = ?
                order by owner, table_name, index_name, column_position, column_name
                """, (rs, rowNum) -> new IndexRow(
                rs.getString("owner"),
                rs.getString("table_name"),
                rs.getString("index_name"),
                rs.getString("uniqueness"),
                rs.getString("column_name")
        ), runId);

        Map<String, IndexAccumulator> grouped = new LinkedHashMap<>();
        for (IndexRow row : rows) {
            String key = row.owner() + "." + row.tableName() + "." + row.indexName();
            grouped.computeIfAbsent(key, ignored -> new IndexAccumulator(row)).add(row);
        }

        Map<String, IndexSnapshot> result = new LinkedHashMap<>();
        for (IndexAccumulator accumulator : grouped.values()) {
            IndexSnapshot snapshot = accumulator.snapshot();
            result.put(snapshot.key(), snapshot);
        }
        return result;
    }

    private void addIfChanged(
            List<PendingChange> changes,
            long runId,
            String owner,
            String tableName,
            String columnName,
            String changeType,
            String beforeValue,
            String afterValue
    ) {
        if (!Objects.equals(beforeValue, afterValue)) {
            changes.add(new PendingChange(runId, owner, tableName, columnName, changeType, beforeValue, afterValue));
        }
    }

    private List<PendingChange> findTableAdded(long currentRunId, long previousRunId) {
        return jdbcTemplate.query("""
                select ? as run_id, cur.owner, cur.table_name, null as column_name,
                       'TABLE_ADDED' as change_type, null as before_value, cur.table_name as after_value
                from meta_table_info cur
                left join meta_table_info prev
                    on prev.run_id = ?
                   and prev.owner = cur.owner
                   and prev.table_name = cur.table_name
                where cur.run_id = ?
                  and prev.table_name is null
                """, this::pendingChange, currentRunId, previousRunId, currentRunId);
    }

    private List<PendingChange> findTableDeleted(long currentRunId, long previousRunId) {
        return jdbcTemplate.query("""
                select ? as run_id, prev.owner, prev.table_name, null as column_name,
                       'TABLE_DELETED' as change_type, prev.table_name as before_value, null as after_value
                from meta_table_info prev
                left join meta_table_info cur
                    on cur.run_id = ?
                   and cur.owner = prev.owner
                   and cur.table_name = prev.table_name
                where prev.run_id = ?
                  and cur.table_name is null
                """, this::pendingChange, currentRunId, currentRunId, previousRunId);
    }

    private List<PendingChange> findTableAttributeChanged(
            long currentRunId,
            long previousRunId,
            String columnName,
            String changeType
    ) {
        String castType = textCastType();
        return jdbcTemplate.query("""
                select ? as run_id, cur.owner, cur.table_name, null as column_name,
                       ? as change_type, cast(prev.%s as %s) as before_value, cast(cur.%s as %s) as after_value
                from meta_table_info cur
                join meta_table_info prev
                    on prev.run_id = ?
                   and prev.owner = cur.owner
                   and prev.table_name = cur.table_name
                where cur.run_id = ?
                  and coalesce(cast(prev.%s as %s), '#NULL#') <> coalesce(cast(cur.%s as %s), '#NULL#')
                """.formatted(
                        columnName, castType, columnName, castType,
                        columnName, castType, columnName, castType
                ),
                this::pendingChange, currentRunId, changeType, previousRunId, currentRunId);
    }

    private List<PendingChange> findColumnAdded(long currentRunId, long previousRunId) {
        return jdbcTemplate.query("""
                select ? as run_id, cur.owner, cur.table_name, cur.column_name,
                       'COLUMN_ADDED' as change_type, null as before_value, cur.column_name as after_value
                from meta_column_info cur
                left join meta_column_info prev
                    on prev.run_id = ?
                   and prev.owner = cur.owner
                   and prev.table_name = cur.table_name
                   and prev.column_name = cur.column_name
                where cur.run_id = ?
                  and prev.column_name is null
                """, this::pendingChange, currentRunId, previousRunId, currentRunId);
    }

    private List<PendingChange> findColumnDeleted(long currentRunId, long previousRunId) {
        return jdbcTemplate.query("""
                select ? as run_id, prev.owner, prev.table_name, prev.column_name,
                       'COLUMN_DELETED' as change_type, prev.column_name as before_value, null as after_value
                from meta_column_info prev
                left join meta_column_info cur
                    on cur.run_id = ?
                   and cur.owner = prev.owner
                   and cur.table_name = prev.table_name
                   and cur.column_name = prev.column_name
                where prev.run_id = ?
                  and cur.column_name is null
                """, this::pendingChange, currentRunId, currentRunId, previousRunId);
    }

    private List<PendingChange> findColumnAttributeChanged(
            long currentRunId,
            long previousRunId,
            String columnName,
            String changeType
    ) {
        String castType = textCastType();
        return jdbcTemplate.query("""
                select ? as run_id, cur.owner, cur.table_name, cur.column_name,
                       ? as change_type, cast(prev.%s as %s) as before_value, cast(cur.%s as %s) as after_value
                from meta_column_info cur
                join meta_column_info prev
                    on prev.run_id = ?
                   and prev.owner = cur.owner
                   and prev.table_name = cur.table_name
                   and prev.column_name = cur.column_name
                where cur.run_id = ?
                  and coalesce(cast(prev.%s as %s), '#NULL#') <> coalesce(cast(cur.%s as %s), '#NULL#')
                """.formatted(
                        columnName, castType, columnName, castType,
                        columnName, castType, columnName, castType
                ),
                this::pendingChange, currentRunId, changeType, previousRunId, currentRunId);
    }

    private PendingChange pendingChange(ResultSet rs, int rowNum) throws SQLException {
        return new PendingChange(
                rs.getLong("run_id"),
                rs.getString("owner"),
                rs.getString("table_name"),
                rs.getString("column_name"),
                rs.getString("change_type"),
                rs.getString("before_value"),
                rs.getString("after_value")
        );
    }

    private void insertChanges(List<PendingChange> changes) {
        for (PendingChange change : changes) {
            jdbcTemplate.update("""
                    insert into meta_change_history (
                        change_id, run_id, owner, table_name, column_name, change_type, before_value, after_value
                    ) values (?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    nextChangeId(),
                    change.runId(),
                    change.owner(),
                    change.tableName(),
                    change.columnName(),
                    change.changeType(),
                    change.beforeValue(),
                    change.afterValue());
        }
    }

    private long nextChangeId() {
        String sql = "oracle".equalsIgnoreCase(metadataProperties.sourceMode())
                ? "select meta_change_history_seq.nextval from dual"
                : "select next value for meta_change_history_seq";
        Number value = jdbcTemplate.queryForObject(sql, Number.class);
        return value.longValue();
    }

    private String textCastType() {
        return "oracle".equalsIgnoreCase(metadataProperties.sourceMode())
                ? "varchar2(4000)"
                : "varchar(4000)";
    }

    private static boolean hasText(String value) {
        return StringUtils.hasText(value);
    }

    private static String like(String value) {
        return "%" + value.trim().toUpperCase() + "%";
    }

    private static Long getNullableLong(ResultSet rs, int column) throws SQLException {
        long value = rs.getLong(column);
        return rs.wasNull() ? null : value;
    }

    private static LocalDateTime getNullableDateTime(ResultSet rs, String column) throws SQLException {
        Timestamp value = rs.getTimestamp(column);
        return value == null ? null : value.toLocalDateTime();
    }

    private record PendingChange(
            long runId,
            String owner,
            String tableName,
            String columnName,
            String changeType,
            String beforeValue,
            String afterValue
    ) {
    }

    private record TableSnapshot(
            String owner,
            String tableName,
            String tableComment
    ) {
        String key() {
            return owner + "." + tableName;
        }
    }

    private record ColumnSnapshot(
            String owner,
            String tableName,
            String columnName,
            String columnComment,
            String dataType,
            String dataLength,
            String dataPrecision,
            String dataScale,
            String nullable,
            String dataDefault,
            String primaryKey,
            String foreignKey
    ) {
        String key() {
            return owner + "." + tableName + "." + columnName;
        }
    }

    private record ConstraintRow(
            String owner,
            String tableName,
            String constraintName,
            String constraintType,
            String columnName,
            String referencedOwner,
            String referencedConstraintName,
            String referencedTableName,
            String referencedColumnName
    ) {
    }

    private record ConstraintSnapshot(
            String owner,
            String tableName,
            String constraintName,
            String constraintType,
            String columns,
            String reference
    ) {
        String key() {
            return owner + "." + tableName + "." + constraintName;
        }

        String summary() {
            String target = reference == null ? "" : " -> " + reference;
            return constraintName + " [" + constraintType + "] (" + columns + ")" + target;
        }

        String typeSummary() {
            return constraintName + " [" + constraintType + "]";
        }

        String columnSummary() {
            return constraintName + " (" + columns + ")";
        }

        String referenceSummary() {
            return constraintName + " -> " + (reference == null ? "-" : reference);
        }
    }

    private static final class ConstraintAccumulator {

        private final ConstraintRow first;
        private final List<String> columns = new ArrayList<>();
        private final List<String> referencedColumns = new ArrayList<>();

        private ConstraintAccumulator(ConstraintRow first) {
            this.first = first;
        }

        private void add(ConstraintRow row) {
            columns.add(row.columnName());
            if (row.referencedColumnName() != null) {
                referencedColumns.add(row.referencedColumnName());
            }
        }

        private ConstraintSnapshot snapshot() {
            String reference = first.referencedConstraintName() == null ? null
                    : first.referencedOwner() + "." + first.referencedTableName()
                    + "." + first.referencedConstraintName() + "("
                    + String.join(", ", referencedColumns) + ")";
            return new ConstraintSnapshot(
                    first.owner(),
                    first.tableName(),
                    first.constraintName(),
                    first.constraintType(),
                    String.join(", ", columns),
                    reference
            );
        }

    }

    private record IndexRow(
            String owner,
            String tableName,
            String indexName,
            String uniqueness,
            String columnName
    ) {
    }

    private record IndexSnapshot(
            String owner,
            String tableName,
            String indexName,
            String uniqueness,
            String columns
    ) {
        String key() {
            return owner + "." + tableName + "." + indexName;
        }

        String summary() {
            return indexName + " [" + uniqueness + "] (" + columns + ")";
        }

        String uniquenessSummary() {
            return indexName + " [" + uniqueness + "]";
        }

        String columnSummary() {
            return indexName + " (" + columns + ")";
        }
    }

    private static final class IndexAccumulator {

        private final IndexRow first;
        private final List<String> columns = new ArrayList<>();

        private IndexAccumulator(IndexRow first) {
            this.first = first;
        }

        private void add(IndexRow row) {
            columns.add(row.columnName());
        }

        private IndexSnapshot snapshot() {
            return new IndexSnapshot(
                    first.owner(),
                    first.tableName(),
                    first.indexName(),
                    first.uniqueness(),
                    String.join(", ", columns)
            );
        }
    }
}
