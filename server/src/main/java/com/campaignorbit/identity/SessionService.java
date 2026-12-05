package com.campaignorbit.identity;

import com.campaignorbit.audit.AuditLog;
import com.campaignorbit.common.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class SessionService {
    private final AppUserRepository users;
    private final AccessTokenRepository tokens;
    private final PasswordResetTokenRepository resets;
    private final PasswordEncoder passwords;
    private final AuditLog audit;
    private final ObjectMapper json;
    private final String authBase;
    private final String audience;
    private final String publicBase;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build();
    private final SecureRandom random = new SecureRandom();
    private final ConcurrentHashMap<String, Cached> cache = new ConcurrentHashMap<>();

    public SessionService(
            AppUserRepository users,
            AccessTokenRepository tokens,
            PasswordResetTokenRepository resets,
            PasswordEncoder passwords,
            AuditLog audit,
            ObjectMapper json,
            @Value("${campaign.auth-base}") String authBase,
            @Value("${campaign.auth-audience}") String audience,
            @Value("${campaign.public-base-url}") String publicBase) {
        this.users = users;
        this.tokens = tokens;
        this.resets = resets;
        this.passwords = passwords;
        this.audit = audit;
        this.json = json;
        this.authBase = authBase.endsWith("/") ? authBase.substring(0, authBase.length() - 1) : authBase;
        this.audience = audience;
        this.publicBase = publicBase.endsWith("/") ? publicBase.substring(0, publicBase.length() - 1) : publicBase;
    }

    @Transactional
    public Map<String, Object> login(String email, String password) {
        AppUser user = users.findByEmailIgnoreCase(normalize(email)).orElse(null);
        if (user == null || user.getPasswordHash() == null || !user.isActive()
                || !passwords.matches(password == null ? "" : password, user.getPasswordHash())) {
            audit.record(user == null ? null : user.getId(), "SIGN_IN_FAILED", "USER",
                    user == null ? new UUID(0, 0) : user.getId(), Map.of("email", normalize(email)));
            throw new ApiException("UNAUTHENTICATED", org.springframework.http.HttpStatus.UNAUTHORIZED, "Email or password is wrong.");
        }
        String raw = newToken();
        saveLocal(user.getId(), raw, Duration.ofHours(12));
        audit.record(user.getId(), "SIGN_IN", "USER", user.getId(), Map.of());
        return sessionBody(raw, Instant.now().plus(Duration.ofHours(12)), user);
    }

    @Transactional
    public void logout(String raw) {
        if (raw == null || raw.indexOf('.') >= 0) {
            return;
        }
        tokens.deleteByTokenHash(sha(raw));
    }

    @Transactional
    public Actor authenticate(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        if (raw.chars().filter(ch -> ch == '.').count() == 2) {
            return actorFor(identity(raw));
        }
        AccessToken row = tokens.findByTokenHash(sha(raw)).orElse(null);
        if (row == null) {
            return null;
        }
        Instant now = Instant.now();
        if (row.getExpiresAt().isBefore(now) || row.getCreatedAt().plus(Duration.ofDays(7)).isBefore(now)) {
            tokens.delete(row);
            return null;
        }
        if (row.getLastUsedAt().plus(Duration.ofHours(12)).isBefore(now)) {
            tokens.delete(row);
            return null;
        }
        row.setLastUsedAt(now);
        row.setExpiresAt(now.plus(Duration.ofHours(12)));
        AppUser user = users.findById(row.getUserId()).orElse(null);
        if (user == null || !user.isActive()) {
            return null;
        }
        return toActor(user);
    }

    @Transactional
    public void revokeUser(UUID userId) {
        tokens.deleteByUserId(userId);
    }

    @Transactional
    public String resetLink(UUID userId) {
        byte[] bytes = new byte[24];
        random.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        PasswordResetToken token = new PasswordResetToken();
        token.setUserId(userId);
        token.setTokenHash(sha(raw));
        token.setExpiresAt(Instant.now().plus(Duration.ofHours(1)));
        resets.save(token);
        return publicBase + "/reset-password?token=" + raw;
    }

    @Transactional
    public void resetPassword(String raw, String password) {
        PasswordResetToken token = resets.findByTokenHash(sha(raw)).orElseThrow(ApiException::unauthenticated);
        if (token.getUsedAt() != null || token.getExpiresAt().isBefore(Instant.now())) {
            throw ApiException.unauthenticated();
        }
        AppUser user = users.findById(token.getUserId()).orElseThrow(ApiException::unauthenticated);
        applyPassword(user, password);
        token.setUsedAt(Instant.now());
        revokeUser(user.getId());
    }

    @Transactional
    public void changePassword(Actor actor, String password) {
        AppUser user = users.findById(actor.id()).orElseThrow(ApiException::notFound);
        applyPassword(user, password);
        revokeUser(user.getId());
    }

    public Map<String, Object> me(AppUser user) {
        return Map.of(
                "id", user.getId(),
                "name", user.getName(),
                "email", user.getEmail(),
                "role", user.getRole().name(),
                "teamId", user.getTeamId() == null ? "" : user.getTeamId(),
                "mustChangePassword", user.isMustChangePassword());
    }

    private void applyPassword(AppUser user, String password) {
        if (password == null || password.length() < 8) {
            throw ApiException.validation("Password must be at least 8 characters.");
        }
        user.setPasswordHash(passwords.encode(password));
        user.setMustChangePassword(false);
    }

    private void saveLocal(UUID userId, String raw, Duration idle) {
        AccessToken token = new AccessToken();
        token.setUserId(userId);
        token.setTokenHash(sha(raw));
        Instant now = Instant.now();
        token.setCreatedAt(now);
        token.setLastUsedAt(now);
        token.setExpiresAt(now.plus(idle));
        tokens.save(token);
    }

    private Map<String, Object> sessionBody(String raw, Instant expires, AppUser user) {
        return Map.of("token", raw, "expiresAt", expires.toString(), "user", me(user));
    }

    @Transactional
    public AppUser signup(String jwt) {
        IdentityProfile profile = identity(jwt);
        if (profile == null) {
            throw ApiException.unauthenticated();
        }
        AppUser existing = users.findByEmailIgnoreCase(profile.email()).orElse(null);
        if (existing != null) {
            if (!existing.isActive()) {
                throw ApiException.forbidden("This account is disabled.");
            }
            return existing;
        }
        AppUser user = new AppUser();
        user.setEmail(profile.email());
        user.setName(profile.name().isBlank() ? profile.email() : profile.name());
        user.setRole(Role.ADMIN);
        user.setStatus("ACTIVE");
        user.setMustChangePassword(false);
        users.save(user);
        audit.record(user.getId(), "USER_CREATED", "USER", user.getId(), Map.of("role", "ADMIN", "source", "signup"));
        return user;
    }

    private Actor actorFor(IdentityProfile profile) {
        if (profile == null) {
            return null;
        }
        AppUser user = users.findByEmailIgnoreCase(profile.email()).orElse(null);
        if (user == null || !user.isActive()) {
            return null;
        }
        return toActor(user);
    }

    private IdentityProfile identity(String jwt) {
        Cached cached = cache.get(jwt);
        if (cached != null && cached.until.isAfter(Instant.now())) {
            return new IdentityProfile(cached.actor().email(), cached.actor().name());
        }
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(authBase + "/v1/me"))
                    .timeout(Duration.ofSeconds(6))
                    .header("Authorization", "Bearer " + jwt)
                    .GET()
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                return null;
            }
            JsonNode body = json.readTree(response.body());
            if (!audience.equals(body.path("app").asText())) {
                return null;
            }
            String email = normalize(body.path("email").asText(""));
            if (email.isBlank()) {
                return null;
            }
            String name = body.path("display_name").asText("").trim();
            IdentityProfile profile = new IdentityProfile(email, name);
            AppUser user = users.findByEmailIgnoreCase(email).orElse(null);
            if (user != null && user.isActive()) {
                cache.put(jwt, new Cached(toActor(user), Instant.now().plusSeconds(60)));
            }
            return profile;
        } catch (Exception ex) {
            return null;
        }
    }

    private record IdentityProfile(String email, String name) {}

    private static Actor toActor(AppUser user) {
        return new Actor(user.getId(), user.getEmail(), user.getName(), user.getRole(), user.isMustChangePassword());
    }

    public static String normalize(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }

    private String newToken() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public static String sha(String raw) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(raw.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private record Cached(Actor actor, Instant until) {}
}
