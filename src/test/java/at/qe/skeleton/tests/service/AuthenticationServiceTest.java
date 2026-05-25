package at.qe.skeleton.tests.service;

import at.qe.skeleton.configs.JwtUtil;
import at.qe.skeleton.services.AuthenticationService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.Collection;
import java.util.List;

/**
 * Unit tests for {@link AuthenticationService}.
 */
@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {

    private AuthenticationManager authenticationManager;
    private JwtUtil jwtUtil;
    private AuthenticationService authenticationService;

    @BeforeEach
    void setUp() {
        authenticationManager = Mockito.mock(AuthenticationManager.class);
        jwtUtil = Mockito.mock(JwtUtil.class);
        authenticationService = new AuthenticationService(authenticationManager, jwtUtil);
    }

    @Test
    void authenticateLoginRequestDelegatesToAuthenticationManager() {
        Authentication authentication = Mockito.mock(Authentication.class);
        Mockito.when(authenticationManager.authenticate(Mockito.any(UsernamePasswordAuthenticationToken.class)))
            .thenReturn(authentication);

        Authentication result = authenticationService.authenticateLoginRequest("user", "pw");

        Assertions.assertSame(authentication, result);
    }

    @Test
    void generateTokenIncludesAuthorities() {
        List<GrantedAuthority> authorities = List.of(
            new SimpleGrantedAuthority("ROLE_USER"),
            new SimpleGrantedAuthority("ROLE_ADMIN")
        );
        Authentication authentication = new UsernamePasswordAuthenticationToken("user", null, authorities);

        Mockito.when(jwtUtil.generateToken(Mockito.eq("user"), Mockito.anyCollection())).thenReturn("token");

        String token = authenticationService.generateToken(authentication);

        Assertions.assertEquals("token", token);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Collection<String>> rolesCaptor = ArgumentCaptor.forClass(Collection.class);
        Mockito.verify(jwtUtil).generateToken(Mockito.eq("user"), rolesCaptor.capture());
        Assertions.assertEquals(List.of("ROLE_USER", "ROLE_ADMIN"), rolesCaptor.getValue());
    }
}
