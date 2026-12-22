package com.daybasket.security;

import com.daybasket.entity.User;
import com.daybasket.repository.UserRepository;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email)
            throws UsernameNotFoundException {

        User user = userRepository.findByEmail(
                email.toLowerCase(Locale.ROOT).trim()
        ).orElseThrow(() ->
                new UsernameNotFoundException("User not found")
        );

        String roleName = user.getRole().getName()
                .trim()
                .toUpperCase(Locale.ROOT);

        // Remove ROLE_ if it is already stored in the database.
        if (roleName.startsWith("ROLE_")) {
            roleName = roleName.substring(5);
        }

        return org.springframework.security.core.userdetails.User
                .withUsername(user.getEmail())
                .password(user.getPasswordHash())
                .roles(roleName)
                .disabled(!Boolean.TRUE.equals(user.getIsActive()))
                .build();
    }
}