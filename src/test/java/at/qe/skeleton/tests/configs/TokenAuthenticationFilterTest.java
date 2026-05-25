package at.qe.skeleton.tests.configs;

import at.qe.skeleton.configs.JwtConfig;
import at.qe.skeleton.configs.JwtTokenProvider;
import at.qe.skeleton.configs.TokenAuthenticationFilter;
import at.qe.skeleton.model.Userx;
import at.qe.skeleton.model.UserxRole;
import at.qe.skeleton.services.UserxService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.MalformedJwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;
import java.util.Set;

/**
 * Unit tests for {@link TokenAuthenticationFilter}.
 */
@ExtendWith(MockitoExtension.class)
class TokenAuthenticationFilterTest {

    private static final String HEADER_NAME = "Authorization";
    private static final String PREFIX = "Bearer ";

    private JwtTokenProvider tokenProvider;
    private UserxService userService;
    private JwtConfig jwtConfig;
    private HttpServletRequest request;
    private HttpServletResponse response;
    private FilterChain filterChain;
    private TokenAuthenticationFilter filter;

    @BeforeEach
    void setUp() {
        tokenProvider = Mockito.mock(JwtTokenProvider.class);
        userService = Mockito.mock(UserxService.class);
        jwtConfig = Mockito.mock(JwtConfig.class);
        request = Mockito.mock(HttpServletRequest.class);
        response = Mockito.mock(HttpServletResponse.class);
        filterChain = Mockito.mock(FilterChain.class);

        Mockito.when(jwtConfig.getTokenHeader()).thenReturn(HEADER_NAME);
        Mockito.lenient().when(jwtConfig.getTokenPrefix()).thenReturn(PREFIX);

        filter = new TokenAuthenticationFilter(tokenProvider, userService, jwtConfig);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void doFilterInternalSetsAuthenticationForValidToken() throws Exception {
        String token = "valid-token";
        Mockito.when(request.getHeader(HEADER_NAME)).thenReturn(PREFIX + token);

        @SuppressWarnings("unchecked")
        Jws<Claims> jws = Mockito.mock(Jws.class);
        Claims claims = Mockito.mock(Claims.class);
        Mockito.when(jws.getPayload()).thenReturn(claims);
        Mockito.when(claims.getSubject()).thenReturn("user1");

        Userx user = new Userx();
        user.setUsername("user1");
        user.setRoles(Set.of(UserxRole.SYSTEM_ADMIN));

        Mockito.when(tokenProvider.validateTokenAndGetJws(token)).thenReturn(Optional.of(jws));
        Mockito.when(userService.getUserByUsername("user1")).thenReturn(user);

        filter.doFilterInternal(request, response, filterChain);

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        Assertions.assertNotNull(authentication);
        Assertions.assertEquals("user1", authentication.getName());
        Mockito.verify(filterChain).doFilter(request, response);
    }

    @Test
    void doFilterInternalHandlesExpiredToken() throws Exception {
        String token = "expired";
        Mockito.when(request.getHeader(HEADER_NAME)).thenReturn(PREFIX + token);
        Mockito.when(tokenProvider.validateTokenAndGetJws(token))
            .thenThrow(new ExpiredJwtException(null, null, "expired"));

        filter.doFilterInternal(request, response, filterChain);

        Mockito.verify(response).sendError(HttpServletResponse.SC_UNAUTHORIZED, "Token is expired");
        Mockito.verify(filterChain).doFilter(request, response);
    }

    @Test
    void doFilterInternalHandlesMalformedToken() throws Exception {
        String token = "bad-token";
        Mockito.when(request.getHeader(HEADER_NAME)).thenReturn(PREFIX + token);
        Mockito.when(tokenProvider.validateTokenAndGetJws(token))
            .thenThrow(new MalformedJwtException("malformed"));

        filter.doFilterInternal(request, response, filterChain);

        Mockito.verify(response).sendError(HttpServletResponse.SC_UNAUTHORIZED, "Token is invalid");
        Mockito.verify(filterChain).doFilter(request, response);
    }

    @Test
    void doFilterInternalHandlesGenericException() throws Exception {
        String token = "boom";
        Mockito.when(request.getHeader(HEADER_NAME)).thenReturn(PREFIX + token);
        Mockito.when(tokenProvider.validateTokenAndGetJws(token))
            .thenThrow(new RuntimeException("boom"));

        filter.doFilterInternal(request, response, filterChain);

        Mockito.verify(response).sendError(HttpServletResponse.SC_UNAUTHORIZED, "boom");
        Mockito.verify(filterChain).doFilter(request, response);
    }

    @Test
    void doFilterInternalSkipsWhenNoHeaderPresent() throws Exception {
        Mockito.when(request.getHeader(HEADER_NAME)).thenReturn(null);

        filter.doFilterInternal(request, response, filterChain);

        Mockito.verify(tokenProvider, Mockito.never()).validateTokenAndGetJws(Mockito.anyString());
        Mockito.verify(filterChain).doFilter(request, response);
    }
}
