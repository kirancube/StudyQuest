package com.studyquest.auth.api;

import com.studyquest.auth.model.UserAccount;
import com.studyquest.auth.repository.UserAccountRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    private final UserAccountRepository users;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(12);
    private final JwtEncoder jwtEncoder;
    private final long accessTokenMinutes;

    public AuthService(
        UserAccountRepository users,
        JwtEncoder jwtEncoder,
        @Value("${studyquest.jwt.access-token-minutes}") long accessTokenMinutes
    ) {
        this.users = users;
        this.jwtEncoder = jwtEncoder;
        this.accessTokenMinutes = accessTokenMinutes;
    }

    public AuthResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with that email already exists.");
        }

        String displayName = request.displayName().trim();
        if (displayName.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Display name is required.");
        }

        UserAccount account = users.save(new UserAccount(
            email,
            displayName,
            passwordEncoder.encode(request.password())
        ));
        return issueToken(account);
    }

    public AuthResponse login(LoginRequest request) {
        UserAccount account = users.findByEmailIgnoreCase(normalizeEmail(request.email()))
            .filter(candidate -> passwordEncoder.matches(request.password(), candidate.getPasswordHash()))
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Email or password is incorrect."
            ));
        return issueToken(account);
    }

    private AuthResponse issueToken(UserAccount account) {
        Instant issuedAt = Instant.now();
        Instant expiresAt = issuedAt.plus(accessTokenMinutes, ChronoUnit.MINUTES);
        JwtClaimsSet claims = JwtClaimsSet.builder()
            .subject(account.getId().toString())
            .issuedAt(issuedAt)
            .expiresAt(expiresAt)
            .claim("name", account.getDisplayName())
            .build();

        String token = jwtEncoder.encode(JwtEncoderParameters.from(
            JwsHeader.with(MacAlgorithm.HS256).build(),
            claims
        )).getTokenValue();
        return new AuthResponse(token, accessTokenMinutes * 60, account.getDisplayName());
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
