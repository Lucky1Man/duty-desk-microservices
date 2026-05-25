package com.dutydesk.auth.service;

import com.dutydesk.auth.client.ParticipantServiceClient;
import com.dutydesk.auth.client.dto.ParticipantDTO;
import com.dutydesk.auth.dto.AuthRequestDTO;
import com.dutydesk.auth.dto.AuthResponseDTO;
import com.dutydesk.auth.entity.Role;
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
    private final ParticipantServiceClient participantServiceClient;

    public AuthResponseDTO authenticate(AuthRequestDTO request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );
        UserDetails userDetails = userDetailsService.loadUserByUsername(request.getEmail());
        String token = jwtService.generateToken(userDetails);
        Role role = credentialRepository.findByEmail(request.getEmail())
                .map(c -> c.getRole())
                .orElse(Role.PARTICIPANT);

        ParticipantDTO participant = participantServiceClient.getParticipantByEmail(
                request.getEmail(), "Bearer " + token);

        return AuthResponseDTO.builder()
                .withId(participant.getId())
                .withFullName(participant.getFullName())
                .withEmail(request.getEmail())
                .withRole(role)
                .withJwt(token)
                .build();
    }
}
