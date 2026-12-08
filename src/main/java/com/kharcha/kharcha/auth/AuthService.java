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
    private final JwtService jwt;
    private final RefreshTokenService refreshTokens;

    public AuthService(UserRepository users, PasswordEncoder encoder,
                       JwtService jwt, RefreshTokenService refreshTokens) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
        this.refreshTokens = refreshTokens;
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

    @Transactional
    public TokenResponse login(LoginRequest req) {
        String email = req.email().trim().toLowerCase();
        User user = users.findByEmail(email)
                .filter(u -> encoder.matches(req.password(), u.getPasswordHash()))
                .orElseThrow(InvalidCredentialsException::new);
        String refresh = refreshTokens.issueNewFamily(user.getId());
        return tokens(user, refresh);
    }

    // Deliberately NOT @Transactional: an outer transaction would be marked
    // rollback-only when rotate() throws, undoing the family revocation.
    public TokenResponse refresh(RefreshRequest req) {
        RefreshTokenService.Rotated rotated = refreshTokens.rotate(req.refreshToken());
        User user = users.findById(rotated.userId())
                .orElseThrow(InvalidRefreshTokenException::new);
        return tokens(user, rotated.refreshToken());
    }

    public void logout(RefreshRequest req) {
        refreshTokens.revoke(req.refreshToken());
    }

    private TokenResponse tokens(User user, String refreshToken) {
        return new TokenResponse(jwt.generateAccessToken(user), refreshToken,
                "Bearer", jwt.getAccessTtlSeconds());
    }
}