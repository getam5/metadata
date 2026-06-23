package com.company.metadata.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.company.metadata.config.MetadataProperties;
import com.company.metadata.domain.StandardTerm;
import com.company.metadata.domain.StandardTermAudit;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class StandardTermRepository {

    private final JdbcTemplate jdbcTemplate;
    private final MetadataProperties metadataProperties;

    public StandardTermRepository(JdbcTemplate jdbcTemplate, MetadataProperties metadataProperties) {
        this.jdbcTemplate = jdbcTemplate;
        this.metadataProperties = metadataProperties;
    }

    public List<StandardTerm> findAll() {
        List<StandardTermRow> rows = jdbcTemplate.query("""
                select term_name, abbreviation, description, enabled, created_dtm, updated_dtm
                from meta_standard_term
                order by term_name
                """, this::termRow);
        List<String> columnNames = jdbcTemplate.queryForList("""
                select c.column_name
                from meta_column_info c
                join (
                    select max(run_id) as run_id
                    from meta_batch_run
                    where status = 'SUCCESS'
                ) latest
                    on latest.run_id = c.run_id
                """, String.class);
        Map<String, Long> enabledAbbreviationCounts = rows.stream()
                .filter(row -> row.enabled() && hasText(row.abbreviation()))
                .collect(Collectors.groupingBy(StandardTermRow::abbreviation, Collectors.counting()));

        return rows.stream()
                .map(row -> new StandardTerm(
                        row.termName(),
                        row.abbreviation(),
                        row.description(),
                        row.enabled(),
                        usageCount(row, columnNames),
                        hasText(row.abbreviation()) ? enabledAbbreviationCounts.getOrDefault(row.abbreviation(), 0L) : 0,
                        row.createdDtm(),
                        row.updatedDtm()
                ))
                .toList();
    }

    public boolean exists(String termName) {
        Integer count = jdbcTemplate.queryForObject("""
                select count(*)
                from meta_standard_term
                where term_name = ?
                """, Integer.class, termName);
        return count != null && count > 0;
    }

    public void insert(String termName, String abbreviation, String description, boolean enabled) {
        jdbcTemplate.update("""
                insert into meta_standard_term (term_name, abbreviation, description, enabled)
                values (?, ?, ?, ?)
                """, termName, abbreviation, description, enabled ? "Y" : "N");
    }

    public void update(String termName, String abbreviation, String description, boolean enabled) {
        jdbcTemplate.update("""
                update meta_standard_term
                set abbreviation = ?,
                    description = ?,
                    enabled = ?,
                    updated_dtm = current_timestamp
                where term_name = ?
                """, abbreviation, description, enabled ? "Y" : "N", termName);
    }

    public void setEnabled(String termName, boolean enabled) {
        jdbcTemplate.update("""
                update meta_standard_term
                set enabled = ?,
                    updated_dtm = current_timestamp
                where term_name = ?
                """, enabled ? "Y" : "N", termName);
    }

    public void delete(String termName) {
        jdbcTemplate.update("""
                delete from meta_standard_term
                where term_name = ?
                """, termName);
    }

    public void insertAudit(
            String actionType,
            String termName,
            String beforeAbbreviation,
            String afterAbbreviation,
            String beforeDescription,
            String afterDescription,
            String beforeEnabled,
            String afterEnabled,
            String updatedBy
    ) {
        jdbcTemplate.update("""
                insert into meta_standard_term_audit (
                    audit_id, action_type, term_name,
                    before_abbreviation, after_abbreviation,
                    before_description, after_description,
                    before_enabled, after_enabled,
                    updated_by
                ) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                nextAuditId(),
                actionType,
                termName,
                beforeAbbreviation,
                afterAbbreviation,
                beforeDescription,
                afterDescription,
                beforeEnabled,
                afterEnabled,
                updatedBy);
    }

    public List<StandardTermAudit> findAudits() {
        return jdbcTemplate.query("""
                select audit_id, action_type, term_name,
                       before_abbreviation, after_abbreviation,
                       before_description, after_description,
                       before_enabled, after_enabled,
                       updated_by, updated_dtm
                from meta_standard_term_audit
                order by audit_id desc
                fetch first 300 rows only
                """, (rs, rowNum) -> new StandardTermAudit(
                rs.getLong("audit_id"),
                rs.getString("action_type"),
                rs.getString("term_name"),
                rs.getString("before_abbreviation"),
                rs.getString("after_abbreviation"),
                rs.getString("before_description"),
                rs.getString("after_description"),
                rs.getString("before_enabled"),
                rs.getString("after_enabled"),
                rs.getString("updated_by"),
                getNullableDateTime(rs, "updated_dtm")
        ));
    }

    private StandardTermRow termRow(ResultSet rs, int rowNum) throws SQLException {
        return new StandardTermRow(
                rs.getString("term_name"),
                rs.getString("abbreviation"),
                rs.getString("description"),
                "Y".equals(rs.getString("enabled")),
                getNullableDateTime(rs, "created_dtm"),
                getNullableDateTime(rs, "updated_dtm")
        );
    }

    private static LocalDateTime getNullableDateTime(ResultSet rs, String column) throws SQLException {
        Timestamp value = rs.getTimestamp(column);
        return value == null ? null : value.toLocalDateTime();
    }

    private static long usageCount(StandardTermRow row, List<String> columnNames) {
        return columnNames.stream()
                .filter(columnName -> usesTerm(columnName, row.termName(), row.abbreviation()))
                .count();
    }

    private static boolean usesTerm(String columnName, String termName, String abbreviation) {
        if (!hasText(columnName)) {
            return false;
        }
        for (String token : columnName.split("_")) {
            if (token.equals(termName) || (hasText(abbreviation) && token.equals(abbreviation))) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private long nextAuditId() {
        String sql = "oracle".equalsIgnoreCase(metadataProperties.sourceMode())
                ? "select meta_standard_term_audit_seq.nextval from dual"
                : "select next value for meta_standard_term_audit_seq";
        Number value = jdbcTemplate.queryForObject(sql, Number.class);
        return value.longValue();
    }

    private record StandardTermRow(
            String termName,
            String abbreviation,
            String description,
            boolean enabled,
            LocalDateTime createdDtm,
            LocalDateTime updatedDtm
    ) {
    }
}
