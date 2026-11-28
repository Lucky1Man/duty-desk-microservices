package com.dutydesk.identity.account;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

/**
 * Creates the configured admin (and, in the test stack only, guest) account on startup. Credentials come from
 * environment variables; nothing is hard-coded. Existing accounts are left alone.
 */
@Component
public class AccountSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AccountSeeder.class);

    private final AccountService accounts;
    private final AccountRepository repository;
    private final String adminEmail;
    private final String adminPassword;
    private final String adminFullName;
    private final String guestEmail;
    private final String guestPassword;
    private final String guestFullName;

    public AccountSeeder(AccountService accounts, AccountRepository repository,
                         @Value("${seed.admin.email}") String adminEmail,
                         @Value("${seed.admin.password}") String adminPassword,
                         @Value("${seed.admin.full-name}") String adminFullName,
                         @Value("${seed.guest.email}") String guestEmail,
                         @Value("${seed.guest.password}") String guestPassword,
                         @Value("${seed.guest.full-name}") String guestFullName) {
        this.accounts = accounts;
        this.repository = repository;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
        this.adminFullName = adminFullName;
        this.guestEmail = guestEmail;
        this.guestPassword = guestPassword;
        this.guestFullName = guestFullName;
    }

    @Override
    public void run(ApplicationArguments args) {
        seed(adminEmail, adminPassword, adminFullName, Role.ADMIN);
        seed(guestEmail, guestPassword, guestFullName, Role.GUEST);
    }

    private void seed(String email, String password, String fullName, Role role) {
        if (email.isBlank() || password.isBlank()) {
            log.info("No {} account configured, skipping seed", role);
            return;
        }
        if (repository.existsByEmail(email)) {
            return;
        }
        try {
            accounts.register(fullName, email, password, role);
            log.info("Seeded {} account {}", role, email);
        } catch (DataIntegrityViolationException e) {
            log.info("{} account {} was seeded by another replica", role, email);
        }
    }
}
