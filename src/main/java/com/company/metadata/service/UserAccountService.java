package com.company.metadata.service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.company.metadata.domain.UserAccountForm;
import com.company.metadata.repository.UserAccountRepository;
import com.company.metadata.repository.UserAccountRepository.RoleSummary;
import com.company.metadata.repository.UserAccountRepository.UserAccount;
import com.company.metadata.repository.UserAccountRepository.UserAccountSummary;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class UserAccountService {

    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;

    public UserAccountService(UserAccountRepository userAccountRepository, PasswordEncoder passwordEncoder) {
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<UserAccountSummary> findAllUsers() {
        return userAccountRepository.findAllUsers();
    }

    public List<RoleSummary> findAllRoles() {
        return userAccountRepository.findAllRoles();
    }

    public UserAccountForm newForm() {
        UserAccountForm form = new UserAccountForm();
        form.setRoleIds(List.of("USER"));
        return form;
    }

    public UserAccountForm findForm(String userId) {
        UserAccount user = userAccountRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));
        UserAccountForm form = new UserAccountForm();
        form.setUserId(user.userId());
        form.setUserName(user.userName());
        form.setEmail(user.email());
        form.setDeptName(user.deptName());
        form.setEnabled(user.enabled());
        form.setRoleIds(userAccountRepository.findRoleIds(user.userId()));
        return form;
    }

    @Transactional
    public void createUser(UserAccountForm form) {
        String userId = normalizeRequired(form.getUserId(), "User ID");
        if (userAccountRepository.findByUserId(userId).isPresent()) {
            throw new IllegalArgumentException("User ID already exists: " + userId);
        }
        String password = normalizeRequired(form.getPassword(), "Password");
        validateRoles(form.getRoleIds());
        userAccountRepository.insertUser(
                userId,
                normalizeRequired(form.getUserName(), "User name"),
                passwordEncoder.encode(password),
                normalizeOptional(form.getEmail()),
                normalizeOptional(form.getDeptName())
        );
        replaceRoles(userId, form.getRoleIds());
        userAccountRepository.updateEnabled(userId, form.isEnabled());
    }

    @Transactional
    public void updateUser(String userId, UserAccountForm form) {
        userAccountRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));
        validateRoles(form.getRoleIds());
        userAccountRepository.updateUser(
                userId,
                normalizeRequired(form.getUserName(), "User name"),
                normalizeOptional(form.getEmail()),
                normalizeOptional(form.getDeptName()),
                form.isEnabled()
        );
        if (StringUtils.hasText(form.getPassword())) {
            userAccountRepository.updatePassword(userId, passwordEncoder.encode(form.getPassword().trim()));
        }
        replaceRoles(userId, form.getRoleIds());
    }

    public void updateEnabled(String userId, boolean enabled) {
        userAccountRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));
        userAccountRepository.updateEnabled(userId, enabled);
    }

    private void replaceRoles(String userId, List<String> roleIds) {
        userAccountRepository.deleteUserRoles(userId);
        new LinkedHashSet<>(roleIds).forEach(roleId -> userAccountRepository.insertUserRole(userId, roleId));
    }

    private void validateRoles(List<String> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            throw new IllegalArgumentException("Select at least one role.");
        }
        Set<String> validRoleIds = new LinkedHashSet<>();
        userAccountRepository.findAllRoles().forEach(role -> validRoleIds.add(role.roleId()));
        List<String> invalidRoleIds = new ArrayList<>(roleIds);
        invalidRoleIds.removeAll(validRoleIds);
        if (!invalidRoleIds.isEmpty()) {
            throw new IllegalArgumentException("Unknown role: " + String.join(",", invalidRoleIds));
        }
    }

    private String normalizeRequired(String value, String label) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(label + " is required.");
        }
        return value.trim();
    }

    private String normalizeOptional(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
