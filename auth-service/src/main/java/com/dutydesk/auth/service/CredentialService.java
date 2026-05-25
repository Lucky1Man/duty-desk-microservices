package com.dutydesk.auth.service;

import com.dutydesk.auth.dto.ChangePasswordDTO;
import com.dutydesk.auth.dto.CreateCredentialDTO;
import com.dutydesk.auth.entity.Credential;
import com.dutydesk.auth.entity.Role;
import com.dutydesk.auth.exception.ServiceException;
import com.dutydesk.auth.repository.CredentialRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@Transactional
@RequiredArgsConstructor
public class CredentialService {

    private final CredentialRepository credentialRepository;
    private final PasswordEncoder passwordEncoder;

    public UUID createCredential(CreateCredentialDTO dto) {
        if (credentialRepository.findByEmail(dto.getEmail()).isPresent()) {
            throw new ServiceException("Email is already taken");
        }
        Credential credential = Credential.builder()
                .withEmail(dto.getEmail())
                .withPasswordHash(passwordEncoder.encode(dto.getPassword()))
                .withRole(dto.getRole() != null ? Role.valueOf(dto.getRole()) : Role.PARTICIPANT)
                .build();
        return credentialRepository.save(credential).getId();
    }

    public void changePassword(String email, ChangePasswordDTO dto) {
        Credential credential = credentialRepository.findByEmail(email)
                .orElseThrow(() -> new ServiceException("Credential not found", HttpStatus.NOT_FOUND));
        if (!passwordEncoder.matches(dto.getOldPassword(), credential.getPasswordHash())) {
            throw new ServiceException("Old password incorrect.", HttpStatus.BAD_REQUEST);
        }
        credential.setPasswordHash(passwordEncoder.encode(dto.getNewPassword()));
    }
}
