package com.parcelflow.identity.service;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

import com.parcelflow.identity.config.JwtProperties;
import com.parcelflow.identity.dto.LoginRequest;
import com.parcelflow.identity.dto.RegisterRequest;
import com.parcelflow.identity.dto.TokenResponse;
import com.parcelflow.identity.dto.UserProfileResponse;
import com.parcelflow.identity.entity.IdentityRole;
import com.parcelflow.identity.entity.IdentityUser;
import com.parcelflow.identity.exception.DuplicateEmailException;
import com.parcelflow.identity.exception.IdentityUserNotFoundException;
import com.parcelflow.identity.exception.InvalidCredentialsException;
import com.parcelflow.identity.exception.PasswordTooLongException;
import com.parcelflow.identity.repository.IdentityUserRepository;
import com.parcelflow.identity.security.IdentityUserDetails;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final IdentityUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenService jwtTokenService;
    private final JwtProperties jwtProperties;

    public AuthService(
            IdentityUserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtTokenService jwtTokenService,
            JwtProperties jwtProperties) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtTokenService = jwtTokenService;
        this.jwtProperties = jwtProperties;
    }

    @Transactional
    public UserProfileResponse registerCustomer(RegisterRequest request) {
        validateBcryptPasswordLength(request.password());
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateEmailException();
        }

        IdentityUser user = new IdentityUser(
                request.fullName().trim(),
                email,
                passwordEncoder.encode(request.password()),
                IdentityRole.CUSTOMER);
        try {
            return toProfile(userRepository.saveAndFlush(user));
        } catch (DataIntegrityViolationException exception) {
            throw new DuplicateEmailException();
        }
    }

    @Transactional(readOnly = true)
    public TokenResponse login(LoginRequest request) {
        validateBcryptPasswordLength(request.password());
        String email = normalizeEmail(request.email());
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(email, request.password()));
        } catch (AuthenticationException exception) {
            throw new InvalidCredentialsException();
        }

        if (!(authentication.getPrincipal() instanceof IdentityUserDetails user)) {
            throw new IllegalStateException("Authentication provider returned an unsupported principal");
        }
        String accessToken = jwtTokenService.createAccessToken(user);
        return new TokenResponse(accessToken, "Bearer", jwtProperties.accessTokenTtl().toSeconds());
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(String email) {
        return userRepository.findByEmail(normalizeEmail(email))
                .map(AuthService::toProfile)
                .orElseThrow(IdentityUserNotFoundException::new);
    }

    private static void validateBcryptPasswordLength(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new PasswordTooLongException();
        }
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static UserProfileResponse toProfile(IdentityUser user) {
        return new UserProfileResponse(user.getId(), user.getFullName(), user.getEmail(), user.getRole());
    }
}
