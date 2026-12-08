package com.kharcha.kharcha.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class RefreshTokenService {

    public record Rotated(Long userId, String refreshToken) {}

    private static final SecureRandom RANDOM = new SecureRandom();

    private final RefreshTokenRepository repo;
    private final Duration ttl;

    public RefreshTokenService(RefreshTokenRepository repo,
                               @Value("${kharcha.jwt.refresh-ttl-days}") long ttlDays) {
        this.repo = repo;
        this.ttl = Duration.ofDays(ttlDays);
    }

    /** Starts a new token family (called at login). Returns the raw token to send to the client. */
    @Transactional
    public String issueNewFamily(Long userId) {
        return issue(userId, UUID.randomUUID());
    }

    /**
     * Validates the presented token, revokes it, and issues a replacement in the same family.
     * noRollbackFor matters: on reuse detection we revoke the family and then throw, and
     * without it Spring would roll the revocation back.
     */
    @Transactional(noRollbackFor = InvalidRefreshTokenException.class)
    public Rotated rotate(String rawToken) {
        RefreshToken token = repo.findByTokenHash(hash(rawToken))
                .orElseThrow(InvalidRefreshTokenException::new);
        Instant now = Instant.now();

        if (token.isRevoked()) {
            repo.revokeFamily(token.getFamilyId(), now); // reuse detected: kill the whole family
            throw new InvalidRefreshTokenException();
        }
        if (token.getExpiresAt().isBefore(now)) {
            throw new InvalidRefreshTokenException();
        }

        token.revoke(now);
        String next = issue(token.getUserId(), token.getFamilyId());
        return new Rotated(token.getUserId(), next);
    }

    /** Idempotent: unknown tokens are silently ignored. */
    @Transactional
    public void revoke(String rawToken) {
        repo.findByTokenHash(hash(rawToken))
                .ifPresent(t -> repo.revokeFamily(t.getFamilyId(), Instant.now()));
    }

    private String issue(Long userId, UUID familyId) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        repo.save(new RefreshToken(userId, hash(raw), familyId, Instant.now().plus(ttl)));
        return raw;
    }

    private static String hash(String raw) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(raw.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}