package com.parcelflow.identity.security;

import java.util.Locale;

import com.parcelflow.identity.repository.IdentityUserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class IdentityUserDetailsService implements UserDetailsService {

    private final IdentityUserRepository userRepository;

    public IdentityUserDetailsService(IdentityUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        return userRepository.findByEmail(normalizedEmail)
                .map(IdentityUserDetails::from)
                .orElseThrow(() -> new UsernameNotFoundException("Invalid email or password"));
    }
}
