package com.dutydesk.auth.service;

import com.dutydesk.auth.entity.Credential;
import com.dutydesk.auth.entity.Role;
import com.dutydesk.auth.repository.CredentialRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AdminSeeder implements ApplicationRunner {

    private final CredentialRepository credentialRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.email}")
    private String adminEmail;

    @Value("${app.admin.password}")
    private String adminPassword;

    @Override
    public void run(ApplicationArguments args) {
        if (credentialRepository.findByEmail(adminEmail).isEmpty()) {
            credentialRepository.save(Credential.builder()
                    .withEmail(adminEmail)
                    .withPasswordHash(passwordEncoder.encode(adminPassword))
                    .withRole(Role.ADMIN)
                    .build());
        }
    }
}
