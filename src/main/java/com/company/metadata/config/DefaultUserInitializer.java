package com.company.metadata.config;

import com.company.metadata.repository.UserAccountRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DefaultUserInitializer implements ApplicationRunner {

    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminPassword;
    private final String userPassword;

    public DefaultUserInitializer(
            UserAccountRepository userAccountRepository,
            PasswordEncoder passwordEncoder,
            @Value("${metadata.default-admin-password:admin123}") String adminPassword,
            @Value("${metadata.default-user-password:user123}") String userPassword
    ) {
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminPassword = adminPassword;
        this.userPassword = userPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (userAccountRepository.countUsers() > 0) {
            return;
        }
        userAccountRepository.insertUser(
                "admin",
                "관리자",
                passwordEncoder.encode(adminPassword),
                "admin@example.local",
                "시스템"
        );
        userAccountRepository.insertUserRole("admin", "ADMIN");
        userAccountRepository.insertUserRole("admin", "USER");

        userAccountRepository.insertUser(
                "user",
                "일반 사용자",
                passwordEncoder.encode(userPassword),
                "user@example.local",
                "업무"
        );
        userAccountRepository.insertUserRole("user", "USER");
    }
}
