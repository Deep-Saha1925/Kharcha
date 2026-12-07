package com.kharcha.kharcha.auth;

import com.kharcha.kharcha.auth.dto.*;
import com.kharcha.kharcha.user.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder encoder;

    public AuthService(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @Transactional
    public UserResponse register(RegisterRequest req) {
        String email = req.email().trim().toLowerCase();
        if (users.existsByEmail(email)) {
            throw new EmailAlreadyExistsException(email);
        }
        User saved = users.save(new User(email, encoder.encode(req.password())));
        return new UserResponse(saved.getId(), saved.getEmail(), saved.getCreatedAt());
    }
}