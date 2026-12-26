package com.beautystudio.service;

import com.beautystudio.config.JwtService;
import com.beautystudio.dto.Dtos.*;
import com.beautystudio.dto.Mappers;
import com.beautystudio.exception.ApiException;
import com.beautystudio.model.Role;
import com.beautystudio.model.User;
import com.beautystudio.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    /** Public registration always creates a CLIENT; an admin promotes staff members. */
    public UserResponse register(RegisterRequest r) {
        String email = r.email().trim().toLowerCase();
        if (users.existsByEmail(email)) throw ApiException.conflict("Email already registered");
        User u = new User();
        u.setEmail(email);
        u.setPassword(encoder.encode(r.password()));
        u.setFirstName(r.firstName().trim());
        u.setLastName(r.lastName().trim());
        u.setPhone(r.phone());
        u.setRole(Role.CLIENT);
        return Mappers.user(users.save(u));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest r) {
        User u = users.findByEmail(r.email().trim().toLowerCase()).orElse(null);
        if (u == null || !encoder.matches(r.password(), u.getPassword()))
            throw ApiException.unauthorized("Invalid email or password");
        return new AuthResponse(jwt.generate(u), "Bearer", jwt.getExpirationMs(), Mappers.user(u));
    }
}
