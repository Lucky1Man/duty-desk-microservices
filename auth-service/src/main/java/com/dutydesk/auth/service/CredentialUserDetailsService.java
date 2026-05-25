package com.dutydesk.auth.service;

import com.dutydesk.auth.repository.CredentialRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CredentialUserDetailsService implements UserDetailsService {

    private final CredentialRepository credentialRepository;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        return credentialRepository.findByEmail(email)
                .map(c -> new User(
                        c.getEmail(),
                        c.getPasswordHash(),
                        List.of(new SimpleGrantedAuthority(c.getRole().getAuthority()))
                ))
                .orElseThrow(() -> new UsernameNotFoundException("Email or password are not correct"));
    }
}
