package com.company.metadata.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import com.company.metadata.config.MetadataProperties;
import com.company.metadata.domain.CollectedColumn;
import com.company.metadata.domain.CollectedConstraint;
import com.company.metadata.domain.CollectedIndex;
import com.company.metadata.domain.CollectedTable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class SourceMetadataRepository {

    private final JdbcTemplate jdbcTemplate;
    private final MetadataProperties metadataProperties;

    public SourceMetadataRepository(JdbcTemplate jdbcTemplate, MetadataProperties metadataProperties) {
        this.jdbcTemplate = jdbcTemplate;
        this.metadataProperties = metadataProperties;
    }

    public List<CollectedTable> collectTables(List<String> owners) {
        String prefix = sourcePrefix();
        String ownerFilter = ownerFilter(owners);
        String sql = """
                select
                    t.owner,
                    t.table_name,
                    tc.comments as table_comment,
                    t.tablespace_name,
                    t.num_rows,
                    t.last_analyzed
                from %sall_tables t
                left join %sall_tab_comments tc
                    on tc.owner = t.owner
                   and tc.table_name = t.table_name
                where t.owner in (%s)
                order by t.owner, t.table_name
                """.formatted(prefix, prefix, ownerFilter);
        return jdbcTemplate.query(sql, (rs, rowNum) -> new CollectedTable(
                rs.getString("owner"),
                rs.getString("table_name"),
                rs.getString("table_comment"),
                rs.getString("tablespace_name"),
                getNullableLong(rs, "num_rows"),
                getNullableDateTime(rs, "last_analyzed")
        ));
    }

    public List<CollectedColumn> collectColumns(List<String> owners) {
        String prefix = sourcePrefix();
        String ownerFilter = ownerFilter(owners);
        String sql = """
                select
                    c.owner,
                    c.table_name,
                    tc.comments as table_comment,
                    c.column_id,
                    c.column_name,
                    cc.comments as column_comment,
                    c.data_type,
                    c.data_length,
                    c.data_precision,
                    c.data_scale,
                    c.nullable,
                    c.data_default,
                    case when pk.column_name is not null then 'Y' else 'N' end as primary_key,
                    case when fk.column_name is not null then 'Y' else 'N' end as foreign_key
                from %sall_tab_columns c
                left join %sall_tab_comments tc
                    on tc.owner = c.owner
                   and tc.table_name = c.table_name
                left join %sall_col_comments cc
                    on cc.owner = c.owner
                   and cc.table_name = c.table_name
                   and cc.column_name = c.column_name
                left join (
                    select acc.owner, acc.table_name, acc.column_name
                    from %sall_cons_columns acc
                    join %sall_constraints ac
                        on ac.owner = acc.owner
                       and ac.constraint_name = acc.constraint_name
                    where ac.constraint_type = 'P'
                ) pk
                    on pk.owner = c.owner
                   and pk.table_name = c.table_name
                   and pk.column_name = c.column_name
                left join (
                    select acc.owner, acc.table_name, acc.column_name
                    from %sall_cons_columns acc
                    join %sall_constraints ac
                        on ac.owner = acc.owner
                       and ac.constraint_name = acc.constraint_name
                    where ac.constraint_type = 'R'
                ) fk
                    on fk.owner = c.owner
                   and fk.table_name = c.table_name
                   and fk.column_name = c.column_name
                where c.owner in (%s)
                order by c.owner, c.table_name, c.column_id
                """.formatted(prefix, prefix, prefix, prefix, prefix, prefix, prefix, ownerFilter);
        return jdbcTemplate.query(sql, (rs, rowNum) -> new CollectedColumn(
                rs.getString("owner"),
                rs.getString("table_name"),
                rs.getString("table_comment"),
                getNullableInteger(rs, "column_id"),
                rs.getString("column_name"),
                rs.getString("column_comment"),
                rs.getString("data_type"),
                getNullableInteger(rs, "data_length"),
                getNullableInteger(rs, "data_precision"),
                getNullableInteger(rs, "data_scale"),
                rs.getString("nullable"),
                rs.getString("data_default"),
                rs.getString("primary_key"),
                rs.getString("foreign_key")
        ));
    }

    public List<CollectedConstraint> collectConstraints(List<String> owners) {
        String prefix = sourcePrefix();
        String ownerFilter = ownerFilter(owners);
        String sql = """
                select
                    ac.owner,
                    ac.table_name,
                    ac.constraint_name,
                    ac.constraint_type,
                    acc.column_name,
                    acc.position,
                    ac.r_owner,
                    ac.r_constraint_name,
                    rc.table_name as referenced_table_name,
                    racc.column_name as referenced_column_name
                from %sall_constraints ac
                join %sall_cons_columns acc
                    on acc.owner = ac.owner
                   and acc.constraint_name = ac.constraint_name
                   and acc.table_name = ac.table_name
                left join %sall_constraints rc
                    on rc.owner = ac.r_owner
                   and rc.constraint_name = ac.r_constraint_name
                left join %sall_cons_columns racc
                    on racc.owner = rc.owner
                   and racc.constraint_name = rc.constraint_name
                   and racc.position = acc.position
                where ac.owner in (%s)
                order by ac.owner, ac.table_name, ac.constraint_name, acc.position
                """.formatted(prefix, prefix, prefix, prefix, ownerFilter);
        return jdbcTemplate.query(sql, (rs, rowNum) -> new CollectedConstraint(
                rs.getString("owner"),
                rs.getString("table_name"),
                rs.getString("constraint_name"),
                rs.getString("constraint_type"),
                rs.getString("column_name"),
                getNullableInteger(rs, "position"),
                rs.getString("r_owner"),
                rs.getString("r_constraint_name"),
                rs.getString("referenced_table_name"),
                rs.getString("referenced_column_name")
        ));
    }

    public List<CollectedIndex> collectIndexes(List<String> owners) {
        String prefix = sourcePrefix();
        String ownerFilter = ownerFilter(owners);
        String sql = """
                select
                    ai.owner,
                    ai.table_name,
                    ai.index_name,
                    ai.uniqueness,
                    aic.column_name,
                    aic.column_position
                from %sall_indexes ai
                join %sall_ind_columns aic
                    on aic.index_owner = ai.owner
                   and aic.index_name = ai.index_name
                   and aic.table_name = ai.table_name
                where ai.owner in (%s)
                order by ai.owner, ai.table_name, ai.index_name, aic.column_position
                """.formatted(prefix, prefix, ownerFilter);
        return jdbcTemplate.query(sql, (rs, rowNum) -> new CollectedIndex(
                rs.getString("owner"),
                rs.getString("table_name"),
                rs.getString("index_name"),
                rs.getString("uniqueness"),
                rs.getString("column_name"),
                getNullableInteger(rs, "column_position")
        ));
    }

    private String sourcePrefix() {
        return "sample".equalsIgnoreCase(metadataProperties.sourceMode()) ? "sample_" : "";
    }

    private static String ownerFilter(List<String> owners) {
        return owners.stream()
                .map(SourceMetadataRepository::sqlLiteral)
                .collect(Collectors.joining(", "));
    }

    private static String sqlLiteral(String value) {
        return "'" + value.replace("'", "''").toUpperCase() + "'";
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
