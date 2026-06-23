package com.company.metadata.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class UserAccountRepository {

    private final JdbcTemplate jdbcTemplate;

    public UserAccountRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<UserAccount> findByUserId(String userId) {
        List<UserAccount> users = jdbcTemplate.query("""
                select user_id, user_name, password, email, dept_name, enabled
                from meta_user
                where user_id = ?
                """, (rs, rowNum) -> new UserAccount(
                rs.getString("user_id"),
                rs.getString("user_name"),
                rs.getString("password"),
                rs.getString("email"),
                rs.getString("dept_name"),
                "Y".equals(rs.getString("enabled"))
        ), userId);
        return users.stream().findFirst();
    }

    public List<String> findRoleIds(String userId) {
        return jdbcTemplate.queryForList("""
                select role_id
                from meta_user_role
                where user_id = ?
                order by role_id
                """, String.class, userId);
    }

    public List<UserAccountSummary> findAllUsers() {
        return jdbcTemplate.query("""
                select user_id, user_name, email, dept_name, enabled
                from meta_user
                order by user_id
                """, (rs, rowNum) -> new UserAccountSummary(
                rs.getString("user_id"),
                rs.getString("user_name"),
                rs.getString("email"),
                rs.getString("dept_name"),
                "Y".equals(rs.getString("enabled")),
                String.join(",", findRoleIds(rs.getString("user_id")))
        ));
    }

    public List<RoleSummary> findAllRoles() {
        return jdbcTemplate.query("""
                select role_id, role_name, description
                from meta_role
                order by role_id
                """, (rs, rowNum) -> new RoleSummary(
                rs.getString("role_id"),
                rs.getString("role_name"),
                rs.getString("description")
        ));
    }

    public int countUsers() {
        Integer count = jdbcTemplate.queryForObject("select count(*) from meta_user", Integer.class);
        return count == null ? 0 : count;
    }

    public void insertUser(String userId, String userName, String encodedPassword, String email, String deptName) {
        jdbcTemplate.update("""
                insert into meta_user (user_id, user_name, password, email, dept_name, enabled)
                values (?, ?, ?, ?, ?, 'Y')
                """, userId, userName, encodedPassword, email, deptName);
    }

    public void updateUser(String userId, String userName, String email, String deptName, boolean enabled) {
        jdbcTemplate.update("""
                update meta_user
                set user_name = ?,
                    email = ?,
                    dept_name = ?,
                    enabled = ?,
                    updated_dtm = current_timestamp
                where user_id = ?
                """, userName, email, deptName, enabled ? "Y" : "N", userId);
    }

    public void updatePassword(String userId, String encodedPassword) {
        jdbcTemplate.update("""
                update meta_user
                set password = ?,
                    updated_dtm = current_timestamp
                where user_id = ?
                """, encodedPassword, userId);
    }

    public void updateEnabled(String userId, boolean enabled) {
        jdbcTemplate.update("""
                update meta_user
                set enabled = ?,
                    updated_dtm = current_timestamp
                where user_id = ?
                """, enabled ? "Y" : "N", userId);
    }

    public void insertUserRole(String userId, String roleId) {
        jdbcTemplate.update("""
                insert into meta_user_role (user_id, role_id)
                values (?, ?)
                """, userId, roleId);
    }

    public void deleteUserRoles(String userId) {
        jdbcTemplate.update("delete from meta_user_role where user_id = ?", userId);
    }

    public record UserAccount(
            String userId,
            String userName,
            String password,
            String email,
            String deptName,
            boolean enabled
    ) {
    }

    public record UserAccountSummary(
            String userId,
            String userName,
            String email,
            String deptName,
            boolean enabled,
            String roles
    ) {
    }

    public record RoleSummary(
            String roleId,
            String roleName,
            String description
    ) {
    }
}
