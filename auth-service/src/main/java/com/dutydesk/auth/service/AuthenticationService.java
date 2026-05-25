package com.dutydesk.auth.service;

import com.dutydesk.auth.dto.AuthRequestDTO;
import com.dutydesk.auth.dto.AuthResponseDTO;
import com.dutydesk.auth.repository.CredentialRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthenticationService {

    private final AuthenticationManager authenticationManager;
    private final CredentialUserDetailsService userDetailsService;
    private final JwtService jwtService;
    private final CredentialRepository credentialRepository;

    public AuthResponseDTO authenticate(AuthRequestDTO request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );
        UserDetails userDetails = userDetailsService.loadUserByUsername(request.getEmail());
        String token = jwtService.generateToken(userDetails);
        String role = credentialRepository.findByEmail(request.getEmail())
                .map(c -> c.getRole())
                .orElse("PARTICIPANT");
        return AuthResponseDTO.builder()
                .withToken(token)
                .withEmail(request.getEmail())
                .withRole(role)
                .build();
    }
}
