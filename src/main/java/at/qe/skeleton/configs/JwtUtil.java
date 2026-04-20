package at.qe.skeleton.configs;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Utility component for creating and validating JWT tokens.
 *
 * This utility encapsulates the low-level token operations used by authentication
 * and request filtering.
 */
@Component
public class JwtUtil {

    private final JwtConfig jwtConfig;

    /**
     * Creates a new utility bound to the configured JWT settings.
     *
     * @param jwtConfig JWT-related application configuration.
     */
    public JwtUtil(JwtConfig jwtConfig) {
        this.jwtConfig = jwtConfig;
    }

    /**
     * Generates a signed JWT token for the supplied user and roles.
     *
     * @param username authenticated username.
     * @param roles role names granted to the authenticated user.
     * @return signed JWT token string.
     */
    public String generateToken(String username, Collection<String> roles) {
        Instant now = Instant.now();
        return Jwts.builder()
            .header().add("type", jwtConfig.getTokenType()).and()
            .signWith(getSigningKey(), Jwts.SIG.HS512)
            .issuedAt(Date.from(now))
            .expiration(Date.from(now.plusMillis(jwtConfig.getJwtExpirationMs())))
            .id(UUID.randomUUID().toString())
            .issuer(jwtConfig.getTokenIssuer())
            .audience().add(jwtConfig.getTokenAudience()).and()
            .subject(username)
            .claim("roles", roles)
            .compact();
    }

    /**
     * Validates the token signature and expiration timestamp.
     *
     * @param token JWT token to validate.
     * @return {@code true} if token is syntactically valid and not expired; otherwise {@code false}.
     */
    public boolean validateToken(String token) {
        try {
            parseClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }

    /**
     * Extracts the username from the token subject claim.
     *
     * @param token JWT token.
     * @return username stored in the token subject claim.
     */
    public String extractUsername(String token) {
        return parseClaims(token).getSubject();
    }

    /**
     * Extracts role names from the token payload.
     *
     * @param token JWT token.
     * @return immutable list of role names contained in the token.
     */
    public List<String> extractRoles(String token) {
        Claims claims = parseClaims(token);
        Object roleClaim = claims.get("roles");
        if (roleClaim instanceof Collection<?> collection) {
            return collection.stream().filter(Objects::nonNull).map(Object::toString).toList();
        }
        return List.of();
    }

    private Claims parseClaims(String token) {
        return Jwts.parser()
            .verifyWith(getSigningKey())
            .build()
            .parseSignedClaims(token)
            .getPayload();
    }

    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtConfig.getJwtSecret()));
    }
}

