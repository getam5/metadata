package com.company.metadata.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import com.company.metadata.domain.ColumnStandardIssue;
import com.company.metadata.domain.ColumnStandardSearchCriteria;
import com.company.metadata.domain.ColumnMetadata;
import com.company.metadata.domain.ColumnSearchCriteria;
import com.company.metadata.domain.ConstraintMetadata;
import com.company.metadata.domain.ConstraintSearchCriteria;
import com.company.metadata.domain.DashboardSummary;
import com.company.metadata.domain.IndexMetadata;
import com.company.metadata.domain.IndexSearchCriteria;
import com.company.metadata.domain.MissingCommentSearchCriteria;
import com.company.metadata.domain.TableMetadata;
import com.company.metadata.domain.TableSearchCriteria;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

@Repository
public class MetadataRepository {

    private static final Pattern STANDARD_COLUMN_NAME = Pattern.compile("[A-Z][A-Z0-9_]*");

    private final JdbcTemplate jdbcTemplate;

    public MetadataRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public DashboardSummary dashboardSummary() {
        String sql = """
                select
                    count(*) as table_count,
                    coalesce(sum(column_count), 0) as column_count,
                    coalesce(sum(case when table_comment is null or trim(table_comment) = '' then 1 else 0 end), 0) as missing_table_comment_count,
                    coalesce(sum(missing_column_comment_count), 0) as missing_column_comment_count,
                    coalesce(sum(case when has_primary_key = 'Y' then 1 else 0 end), 0) as primary_key_table_count
                from meta_table_summary
                """;
        DashboardSummary baseSummary = jdbcTemplate.queryForObject(sql, (rs, rowNum) -> new DashboardSummary(
                rs.getLong("table_count"),
                rs.getLong("column_count"),
                rs.getLong("missing_table_comment_count"),
                rs.getLong("missing_column_comment_count"),
                rs.getLong("primary_key_table_count"),
                0,
                0,
                0,
                0,
                0,
                0,
                0
        ));
        List<ColumnStandardIssue> standardIssues = findColumnStandardIssues(
                new ColumnStandardSearchCriteria(null, null, null, null)
        );
        long abbreviationRecommendedCount = standardIssues.stream()
                .filter(issue -> "ABBREVIATION_RECOMMENDED".equals(issue.issueType()))
                .count();
        long unknownTermCount = standardIssues.stream()
                .filter(issue -> "UNKNOWN_TERM".equals(issue.issueType()))
                .count();
        return new DashboardSummary(
                baseSummary.tableCount(),
                baseSummary.columnCount(),
                baseSummary.missingTableCommentCount(),
                baseSummary.missingColumnCommentCount(),
                baseSummary.primaryKeyTableCount(),
                abbreviationRecommendedCount,
                unknownTermCount,
                migrationStatusCount("PENDING"),
                migrationStatusCount("APPROVED"),
                migrationConflictCount(),
                migrationExecutionCount("SUCCESS"),
                migrationExecutionCount("FAILED")
        );
    }

    private long migrationStatusCount(String migrationStatus) {
        Long value = jdbcTemplate.queryForObject("""
                select count(*)
                from meta_column_comment_override
                where migration_status = ?
                """, Long.class, migrationStatus);
        return value == null ? 0 : value;
    }

    private long migrationConflictCount() {
        Long value = jdbcTemplate.queryForObject("""
                select coalesce(sum(conflict_count), 0)
                from (
                    select count(*) as conflict_count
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
                    group by c.owner, c.table_name, coalesce(nullif(trim(o.display_column_name), ''), c.column_name)
                    having count(*) > 1
                ) conflicts
                """, Long.class);
        return value == null ? 0 : value;
    }

    private long migrationExecutionCount(String executionResult) {
        Long value = jdbcTemplate.queryForObject("""
                select count(*)
                from meta_migration_execution_log
                where execution_result = ?
                """, Long.class, executionResult);
        return value == null ? 0 : value;
    }

    public List<TableMetadata> findTables(TableSearchCriteria criteria) {
        StringBuilder sql = new StringBuilder("""
                select owner, table_name, table_comment, column_count, has_primary_key,
                       tablespace_name, num_rows, last_analyzed
                from meta_table_summary
                where 1 = 1
                """);
        List<Object> params = new ArrayList<>();

        if (hasText(criteria.owner())) {
            sql.append(" and upper(owner) like ? ");
            params.add(like(criteria.owner()));
        }
        if (hasText(criteria.tableName())) {
            sql.append(" and upper(table_name) like ? ");
            params.add(like(criteria.tableName()));
        }
        if (hasText(criteria.tableComment())) {
            sql.append(" and upper(table_comment) like ? ");
            params.add(like(criteria.tableComment()));
        }
        if (Boolean.TRUE.equals(criteria.missingComment())) {
            sql.append(" and (table_comment is null or trim(table_comment) = '') ");
        }

        sql.append(" order by owner, table_name ");
        return jdbcTemplate.query(sql.toString(), tableRowMapper(), params.toArray());
    }

    public List<TableMetadata> findMissingTableComments(MissingCommentSearchCriteria criteria) {
        return findTables(new TableSearchCriteria(
                criteria.owner(),
                criteria.tableName(),
                null,
                true
        ));
    }

    public TableMetadata findTable(String owner, String tableName) {
        String sql = """
                select owner, table_name, table_comment, column_count, has_primary_key,
                       tablespace_name, num_rows, last_analyzed
                from meta_table_summary
                where owner = ? and table_name = ?
                """;
        return jdbcTemplate.queryForObject(sql, tableRowMapper(), owner, tableName);
    }

    public List<ColumnMetadata> findColumns(ColumnSearchCriteria criteria) {
        StringBuilder sql = new StringBuilder("""
                select owner, table_name, table_comment, column_id, physical_column_name, column_name,
                       column_comment, source_column_comment, override_yn,
                       data_type, data_length, data_precision, data_scale, nullable, data_default,
                       primary_key, foreign_key
                from meta_column_dictionary
                where 1 = 1
                """);
        List<Object> params = new ArrayList<>();

        if (hasText(criteria.tableName())) {
            sql.append(" and upper(table_name) like ? ");
            params.add(like(criteria.tableName()));
        }
        if (hasText(criteria.columnName())) {
            sql.append(" and upper(column_name) like ? ");
            params.add(like(criteria.columnName()));
        }
        if (hasText(criteria.columnComment())) {
            sql.append(" and upper(column_comment) like ? ");
            params.add(like(criteria.columnComment()));
        }
        if (hasText(criteria.dataType())) {
            sql.append(" and upper(data_type) like ? ");
            params.add(like(criteria.dataType()));
        }
        if (hasText(criteria.nullable())) {
            sql.append(" and nullable = ? ");
            params.add(criteria.nullable());
        }
        if (Boolean.TRUE.equals(criteria.primaryKey())) {
            sql.append(" and primary_key = 'Y' ");
        }

        sql.append(" order by owner, table_name, column_id ");
        return jdbcTemplate.query(sql.toString(), columnRowMapper(), params.toArray());
    }

    public List<ColumnMetadata> findMissingColumnComments(MissingCommentSearchCriteria criteria) {
        StringBuilder sql = new StringBuilder("""
                select owner, table_name, table_comment, column_id, physical_column_name, column_name,
                       column_comment, source_column_comment, override_yn,
                       data_type, data_length, data_precision, data_scale, nullable, data_default,
                       primary_key, foreign_key
                from meta_column_dictionary
                where (column_comment is null or trim(column_comment) = '')
                """);
        List<Object> params = new ArrayList<>();

        if (hasText(criteria.owner())) {
            sql.append(" and upper(owner) like ? ");
            params.add(like(criteria.owner()));
        }
        if (hasText(criteria.tableName())) {
            sql.append(" and upper(table_name) like ? ");
            params.add(like(criteria.tableName()));
        }

        sql.append(" order by owner, table_name, column_id ");
        return jdbcTemplate.query(sql.toString(), columnRowMapper(), params.toArray());
    }

    public List<ColumnStandardIssue> findColumnStandardIssues(ColumnStandardSearchCriteria criteria) {
        StringBuilder sql = new StringBuilder("""
                select owner, table_name, table_comment, column_id, physical_column_name, column_name,
                       column_comment, source_column_comment, override_yn,
                       data_type, data_length, data_precision, data_scale, nullable, data_default,
                       primary_key, foreign_key
                from meta_column_dictionary
                where 1 = 1
                """);
        List<Object> params = new ArrayList<>();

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

        sql.append(" order by owner, table_name, column_id ");
        List<ColumnMetadata> columns = jdbcTemplate.query(sql.toString(), columnRowMapper(), params.toArray());
        StandardTermRule standardTermRule = standardTermRule();
        return columns.stream()
                .flatMap(column -> columnStandardIssues(column, standardTermRule).stream())
                .filter(issue -> !hasText(criteria.issueType()) || criteria.issueType().equals(issue.issueType()))
                .toList();
    }

    private List<ColumnStandardIssue> columnStandardIssues(ColumnMetadata column, StandardTermRule standardTermRule) {
        List<ColumnStandardIssue> issues = new ArrayList<>();
        String name = column.physicalColumnName();
        String abbreviationSuggestion = abbreviationSuggestion(name, standardTermRule);
        if (!STANDARD_COLUMN_NAME.matcher(name).matches()) {
            issues.add(columnIssue(column, "INVALID_CHARACTERS",
                    "Use uppercase letters, numbers, and underscores only. Start with a letter.",
                    standardSuggestion(name)));
        }
        if (name.startsWith("_") || name.endsWith("_")) {
            issues.add(columnIssue(column, "EDGE_UNDERSCORE",
                    "Do not start or end a column name with an underscore.",
                    trimEdgeUnderscores(name)));
        }
        if (name.contains("__")) {
            issues.add(columnIssue(column, "CONSECUTIVE_UNDERSCORE",
                    "Do not use consecutive underscores.",
                    name.replaceAll("_+", "_")));
        }
        if (!name.isEmpty() && Character.isDigit(name.charAt(0))) {
            issues.add(columnIssue(column, "STARTS_WITH_NUMBER",
                    "Do not start a column name with a number.",
                    standardSuggestion(name)));
        }
        for (String token : name.split("_")) {
            if (!hasText(token)) {
                continue;
            }
            if (!standardTermRule.validTokens().contains(token)) {
                issues.add(columnIssue(column, "UNKNOWN_TERM",
                        "표준 용어 사전에 등록되지 않은 단어입니다: " + token,
                        name));
                continue;
            }
            String abbreviation = standardTermRule.abbreviationByTerm().get(token);
            if (hasText(abbreviation)) {
                issues.add(columnIssue(column, "ABBREVIATION_RECOMMENDED",
                        "표준 약어 사용을 권장합니다: " + token + " -> " + abbreviation,
                        abbreviationSuggestion));
            }
        }
        return issues;
    }

    private StandardTermRule standardTermRule() {
        Set<String> validTokens = new HashSet<>();
        Map<String, String> abbreviationByTerm = new HashMap<>();
        jdbcTemplate.query("""
                select term_name, abbreviation
                from meta_standard_term
                where enabled = 'Y'
                """, rs -> {
            String termName = upper(rs.getString("term_name"));
            String abbreviation = upper(rs.getString("abbreviation"));
            if (!hasText(termName)) {
                return;
            }
            validTokens.add(termName);
            if (hasText(abbreviation)) {
                validTokens.add(abbreviation);
                if (!termName.equals(abbreviation)) {
                    abbreviationByTerm.put(termName, abbreviation);
                }
            }
        });
        return new StandardTermRule(validTokens, abbreviationByTerm);
    }

    private static ColumnStandardIssue columnIssue(
            ColumnMetadata column,
            String issueType,
            String message,
            String suggestion
    ) {
        return new ColumnStandardIssue(
                column.owner(),
                column.tableName(),
                column.physicalColumnName(),
                issueType,
                message,
                suggestion
        );
    }

    private static String standardSuggestion(String value) {
        String suggestion = value.trim()
                .replaceAll("[^A-Za-z0-9_]+", "_")
                .replaceAll("_+", "_")
                .toUpperCase(Locale.ROOT);
        suggestion = trimEdgeUnderscores(suggestion);
        if (!suggestion.isEmpty() && Character.isDigit(suggestion.charAt(0))) {
            suggestion = "COL_" + suggestion;
        }
        return suggestion;
    }

    private static String trimEdgeUnderscores(String value) {
        return value.replaceAll("^_+", "").replaceAll("_+$", "");
    }

    private static String abbreviationSuggestion(String value, StandardTermRule standardTermRule) {
        List<String> tokens = new ArrayList<>();
        for (String token : value.split("_")) {
            tokens.add(standardTermRule.abbreviationByTerm().getOrDefault(token, token));
        }
        return String.join("_", tokens);
    }

    private static String upper(String value) {
        if (!hasText(value)) {
            return null;
        }
        return value.trim().toUpperCase(Locale.ROOT);
    }

    private record StandardTermRule(Set<String> validTokens, Map<String, String> abbreviationByTerm) {
    }

    public List<ColumnMetadata> findColumnsByTable(String owner, String tableName) {
        String sql = """
                select owner, table_name, table_comment, column_id, physical_column_name, column_name,
                       column_comment, source_column_comment, override_yn,
                       data_type, data_length, data_precision, data_scale, nullable, data_default,
                       primary_key, foreign_key
                from meta_column_dictionary
                where owner = ? and table_name = ?
                order by column_id
                """;
        return jdbcTemplate.query(sql, columnRowMapper(), owner, tableName);
    }

    public List<ConstraintMetadata> findConstraints(ConstraintSearchCriteria criteria) {
        StringBuilder sql = new StringBuilder("""
                select owner, table_name, constraint_name, constraint_type, column_name, position,
                       referenced_owner, referenced_constraint_name, referenced_table_name, referenced_column_name
                from meta_constraint_dictionary
                where 1 = 1
                """);
        List<Object> params = new ArrayList<>();

        if (hasText(criteria.owner())) {
            sql.append(" and upper(owner) like ? ");
            params.add(like(criteria.owner()));
        }
        if (hasText(criteria.tableName())) {
            sql.append(" and upper(table_name) like ? ");
            params.add(like(criteria.tableName()));
        }
        if (hasText(criteria.constraintName())) {
            sql.append(" and upper(constraint_name) like ? ");
            params.add(like(criteria.constraintName()));
        }
        if (hasText(criteria.constraintType())) {
            sql.append(" and constraint_type = ? ");
            params.add(criteria.constraintType());
        }

        sql.append(" order by owner, table_name, constraint_name, position ");
        return jdbcTemplate.query(sql.toString(), constraintRowMapper(), params.toArray());
    }

    public List<ConstraintMetadata> findConstraintsByTable(String owner, String tableName) {
        String sql = """
                select owner, table_name, constraint_name, constraint_type, column_name, position,
                       referenced_owner, referenced_constraint_name, referenced_table_name, referenced_column_name
                from meta_constraint_dictionary
                where owner = ? and table_name = ?
                order by constraint_name, position
                """;
        return jdbcTemplate.query(sql, constraintRowMapper(), owner, tableName);
    }

    public List<IndexMetadata> findIndexes(IndexSearchCriteria criteria) {
        StringBuilder sql = new StringBuilder("""
                select owner, table_name, index_name, uniqueness, column_name, column_position
                from meta_index_dictionary
                where 1 = 1
                """);
        List<Object> params = new ArrayList<>();

        if (hasText(criteria.owner())) {
            sql.append(" and upper(owner) like ? ");
            params.add(like(criteria.owner()));
        }
        if (hasText(criteria.tableName())) {
            sql.append(" and upper(table_name) like ? ");
            params.add(like(criteria.tableName()));
        }
        if (hasText(criteria.indexName())) {
            sql.append(" and upper(index_name) like ? ");
            params.add(like(criteria.indexName()));
        }
        if (Boolean.TRUE.equals(criteria.uniqueOnly())) {
            sql.append(" and uniqueness = 'UNIQUE' ");
        }

        sql.append(" order by owner, table_name, index_name, column_position ");
        return jdbcTemplate.query(sql.toString(), indexRowMapper(), params.toArray());
    }

    public List<IndexMetadata> findIndexesByTable(String owner, String tableName) {
        String sql = """
                select owner, table_name, index_name, uniqueness, column_name, column_position
                from meta_index_dictionary
                where owner = ? and table_name = ?
                order by index_name, column_position
                """;
        return jdbcTemplate.query(sql, indexRowMapper(), owner, tableName);
    }

    private static boolean hasText(String value) {
        return StringUtils.hasText(value);
    }

    private static String like(String value) {
        return "%" + value.trim().toUpperCase() + "%";
    }

    private static RowMapper<TableMetadata> tableRowMapper() {
        return (rs, rowNum) -> new TableMetadata(
                rs.getString("owner"),
                rs.getString("table_name"),
                rs.getString("table_comment"),
                rs.getLong("column_count"),
                "Y".equals(rs.getString("has_primary_key")),
                rs.getString("tablespace_name"),
                getNullableLong(rs, "num_rows"),
                getNullableDateTime(rs, "last_analyzed")
        );
    }

    private static RowMapper<ColumnMetadata> columnRowMapper() {
        return (rs, rowNum) -> new ColumnMetadata(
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

    private static RowMapper<ConstraintMetadata> constraintRowMapper() {
        return (rs, rowNum) -> new ConstraintMetadata(
                rs.getString("owner"),
                rs.getString("table_name"),
                rs.getString("constraint_name"),
                rs.getString("constraint_type"),
                rs.getString("column_name"),
                getNullableInteger(rs, "position"),
                rs.getString("referenced_owner"),
                rs.getString("referenced_constraint_name"),
                rs.getString("referenced_table_name"),
                rs.getString("referenced_column_name")
        );
    }

    private static RowMapper<IndexMetadata> indexRowMapper() {
        return (rs, rowNum) -> new IndexMetadata(
                rs.getString("owner"),
                rs.getString("table_name"),
                rs.getString("index_name"),
                rs.getString("uniqueness"),
                rs.getString("column_name"),
                getNullableInteger(rs, "column_position")
        );
    }

    private static Integer getNullableInteger(ResultSet rs, String column) throws SQLException {
        int value = rs.getInt(column);
        return rs.wasNull() ? null : value;
    }

    private static Long getNullableLong(ResultSet rs, String column) throws SQLException {
        long value = rs.getLong(column);
        return rs.wasNull() ? null : value;
    }

    private static LocalDateTime getNullableDateTime(ResultSet rs, String column) throws SQLException {
        Timestamp value = rs.getTimestamp(column);
        return value == null ? null : value.toLocalDateTime();
    }
}
