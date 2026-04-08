package at.qe.skeleton.configs;

import at.qe.skeleton.services.CustomUserDetailsService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

/**
 * Request filter that authenticates incoming requests using a JWT bearer token.
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final JwtConfig jwtConfig;
    private final CustomUserDetailsService customUserDetailsService;

    /**
     * Creates a filter instance with required JWT and user loading services.
     *
     * @param jwtUtil utility for token operations.
     * @param jwtConfig JWT configuration properties.
     * @param customUserDetailsService user loading service.
     */
    public JwtAuthenticationFilter(JwtUtil jwtUtil, JwtConfig jwtConfig, CustomUserDetailsService customUserDetailsService) {
        this.jwtUtil = jwtUtil;
        this.jwtConfig = jwtConfig;
        this.customUserDetailsService = customUserDetailsService;
    }

    /**
     * Resolves the JWT token from the request, validates it, and initializes the security context.
     *
     * @param request current HTTP request.
     * @param response current HTTP response.
     * @param filterChain remaining filter chain.
     * @throws ServletException if filtering fails.
     * @throws IOException if I/O fails.
     */
    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {

        Optional<String> tokenOpt = resolveToken(request);

        if (tokenOpt.isPresent() && SecurityContextHolder.getContext().getAuthentication() == null) {
            String token = tokenOpt.get();
            if (jwtUtil.validateToken(token)) {
                String username = jwtUtil.extractUsername(token);
                UserDetails userDetails = customUserDetailsService.loadUserByUsername(username);

                UsernamePasswordAuthenticationToken authenticationToken =
                    new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
                authenticationToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authenticationToken);
            }
        }

        filterChain.doFilter(request, response);
    }

    private Optional<String> resolveToken(HttpServletRequest request) {
        String authHeader = request.getHeader(jwtConfig.getTokenHeader());
        if (authHeader == null || authHeader.isBlank()) {
            return Optional.empty();
        }
        if (!authHeader.startsWith(jwtConfig.getTokenPrefix())) {
            return Optional.empty();
        }
        return Optional.of(authHeader.substring(jwtConfig.getTokenPrefix().length()).trim());
    }
}

