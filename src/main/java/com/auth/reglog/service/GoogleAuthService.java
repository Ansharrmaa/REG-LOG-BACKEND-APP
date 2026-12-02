package com.auth.reglog.service;

import com.auth.reglog.entity.Role;
import com.auth.reglog.entity.User;
import com.auth.reglog.exception.AuthException;
import com.auth.reglog.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
public class GoogleAuthService {

    private static final String TOKEN_INFO_ENDPOINT = "https://oauth2.googleapis.com/tokeninfo";

    private final RestTemplate restTemplate;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.google.client-id:}")
    private String configuredClientId;

    public GoogleAuthService(
            @Qualifier("paymentRestTemplate") RestTemplate restTemplate,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.restTemplate = restTemplate;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public String getConfiguredClientId() {
        return configuredClientId != null ? configuredClientId.trim() : "";
    }

    @Transactional
    public User authenticateWithGoogleIdToken(String idToken) {
        if (idToken == null || idToken.isBlank()) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Google credential token is required");
        }

        JsonNode claims = fetchGoogleTokenClaims(idToken.trim());
        String email = claims.path("email").asText("").trim().toLowerCase(Locale.ROOT);
        String emailVerified = claims.path("email_verified").asText("false");
        String aud = claims.path("aud").asText("").trim();
        String name = claims.path("name").asText("").trim();

        if (email.isBlank() || !"true".equalsIgnoreCase(emailVerified)) {
            throw new AuthException(HttpStatus.UNAUTHORIZED, "Google account email could not be verified");
        }

        String expectedClientId = getConfiguredClientId();
        if (!expectedClientId.isEmpty() && !expectedClientId.equals(aud)) {
            throw new AuthException(HttpStatus.UNAUTHORIZED, "Google token audience mismatch");
        }

        Optional<User> existing = userRepository.findByEmail(email);
        if (existing.isPresent()) {
            User user = existing.get();
            if (!user.isActive()) {
                throw new AuthException(HttpStatus.FORBIDDEN, "Your account is currently disabled");
            }
            if ((user.getFullName() == null || user.getFullName().isBlank()) && !name.isBlank()) {
                user.setFullName(name);
                user = userRepository.save(user);
            }
            return user;
        }

        String baseUsername = sanitizeUsername(email.split("@")[0]);
        String uniqueUsername = generateUniqueUsername(baseUsername);

        User newUser = new User();
        newUser.setUsername(uniqueUsername);
        newUser.setEmail(email);
        newUser.setFullName(name.isBlank() ? uniqueUsername : name);
        newUser.setPassword(passwordEncoder.encode("GOOGLE_" + UUID.randomUUID()));
        newUser.setRole(Role.CUSTOMER);
        newUser.setActive(true);

        return userRepository.save(newUser);
    }

    public JsonNode fetchGoogleTokenClaims(String idToken) {
        String url = UriComponentsBuilder.fromUriString(TOKEN_INFO_ENDPOINT)
                .queryParam("id_token", idToken)
                .toUriString();
        try {
            JsonNode claims = restTemplate.getForObject(url, JsonNode.class);
            if (claims == null || claims.has("error_description") || claims.has("error")) {
                throw new AuthException(HttpStatus.UNAUTHORIZED, "Invalid or expired Google sign-in token");
            }
            return claims;
        } catch (RestClientException ex) {
            throw new AuthException(HttpStatus.UNAUTHORIZED, "Unable to verify Google sign-in token");
        }
    }

    private String sanitizeUsername(String raw) {
        String clean = raw.replaceAll("[^a-zA-Z0-9_.-]", "");
        if (clean.length() < 3) {
            clean = "patron_" + clean;
        }
        return clean.substring(0, Math.min(40, clean.length()));
    }

    private String generateUniqueUsername(String base) {
        if (!userRepository.existsByUsername(base)) {
            return base;
        }
        for (int i = 1; i <= 50; i++) {
            String candidate = base + "_" + i;
            if (!userRepository.existsByUsername(candidate)) {
                return candidate;
            }
        }
        return base + "_" + UUID.randomUUID().toString().substring(0, 5);
    }
}
