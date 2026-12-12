package com.sanele.bookings.service;

import com.sanele.bookings.dto.AuthResponse;
import com.sanele.bookings.dto.LoginRequest;
import com.sanele.bookings.dto.RegisterRequest;
import com.sanele.bookings.entity.Role;
import com.sanele.bookings.entity.User;
import com.sanele.bookings.exception.EmailAlreadyRegisteredException;
import com.sanele.bookings.repository.UserRepository;
import com.sanele.bookings.security.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Registration and login. Registration always creates a {@link Role#USER}; administrator accounts
 * are provisioned out-of-band (see {@code AdminSeeder}), never through the public API.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.email().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new EmailAlreadyRegisteredException(email);
        }

        User user = User.builder()
                .email(email)
                .password(passwordEncoder.encode(request.password()))
                .role(Role.USER)
                .build();
        userRepository.save(user);
        log.info("Registered new account: {}", email);

        return issueToken(email, List.of("ROLE_USER"));
    }

    public AuthResponse login(LoginRequest request) {
        String email = request.email().toLowerCase();
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, request.password()));

        List<String> roles = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();
        log.info("Login succeeded for {}", email);

        return issueToken(email, roles);
    }

    private AuthResponse issueToken(String email, List<String> roles) {
        String token = jwtService.generateToken(email, roles);
        String role = roles.stream().findFirst().orElse("ROLE_USER");
        return new AuthResponse(token, "Bearer", email, role, jwtService.getExpirationMinutes());
    }
}
