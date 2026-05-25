package com.dutydesk.participant.service;

import com.dutydesk.participant.repository.ParticipantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ParticipantUserDetailsService implements UserDetailsService {

    private final ParticipantRepository participantRepository;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        return participantRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("Participant not found: " + email));
    }
}
