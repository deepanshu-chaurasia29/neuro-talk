package com.neurotalk.backend.auth;

import com.neurotalk.backend.common.DomainException;
import com.neurotalk.backend.config.JwtService;
import com.neurotalk.backend.user.AppUser;
import com.neurotalk.backend.user.AppUserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(AppUserRepository users, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthDtos.AuthResponse register(AuthDtos.RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) {
            throw DomainException.conflict("EMAIL_ALREADY_REGISTERED", "An account with this email already exists.");
        }
        AppUser user = users.save(new AppUser(request.name().trim(), email, passwordEncoder.encode(request.password())));
        return response(user);
    }

    @Transactional(readOnly = true)
    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request) {
        AppUser user = users.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> DomainException.unauthorized("INVALID_CREDENTIALS", "Email or password is incorrect."));
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw DomainException.unauthorized("INVALID_CREDENTIALS", "Email or password is incorrect.");
        }
        return response(user);
    }

    public AuthDtos.UserResponse toUserResponse(AppUser user) {
        return new AuthDtos.UserResponse(user.getId(), user.getName(), user.getEmail());
    }

    private AuthDtos.AuthResponse response(AppUser user) {
        return new AuthDtos.AuthResponse(jwtService.createToken(user), toUserResponse(user));
    }
}
