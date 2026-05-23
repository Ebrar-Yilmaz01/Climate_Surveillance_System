package at.qe.skeleton.configs;

import at.qe.skeleton.services.CustomUserDetailsService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

/**
 * Main Spring Security configuration for JWT-based authentication and endpoint authorization.
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private static final String ROLE_MANAGEMENT = "MANAGEMENT";
    private static final String ROLE_BUILDING_ADMIN = "BUILDING_ADMIN";
    private static final String ROLE_SYSTEM_ADMIN = "SYSTEM_ADMIN";

    @Value("${cors.allowed-origins}")
    private String allowedOrigins;
    @Value("${cors.allowed-methods}")
    private String allowedMethods;
    @Value("${cors.allowed-headers}")
    private String allowedHeaders;
    @Value("${cors.allow-credentials}")
    private boolean allowCredentials;
    @Value("${cors.max-age}")
    private long maxAge;

    /**
     * Exposes Spring's authentication manager.
     *
     * @param authenticationConfiguration authentication configuration.
     * @return configured authentication manager.
     * @throws Exception if manager initialization fails.
     */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authenticationConfiguration) throws Exception {
        return authenticationConfiguration.getAuthenticationManager();
    }

    /**
     * Configures the password encoder used by the authentication provider.
     *
     * @return delegating password encoder.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    /**
     * Configures a DAO authentication provider backed by the custom user details service.
     *
     * @param customUserDetailsService service for loading users from the database.
     * @param passwordEncoder encoder for comparing passwords.
     * @return configured DAO authentication provider.
     */
    @Bean
    public DaoAuthenticationProvider daoAuthenticationProvider(CustomUserDetailsService customUserDetailsService,
                                                               PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(customUserDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return provider;
    }

    /**
     * Configures HTTP endpoint protection and JWT filter integration.
     *
     * @param http Spring Security HTTP builder.
     * @param jwtAuthenticationFilter JWT filter applied before username-password authentication.
     * @return configured security filter chain.
     * @throws Exception if configuration fails.
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtAuthenticationFilter jwtAuthenticationFilter)
        throws Exception {

        http.cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/**").permitAll()
                .requestMatchers("/authentication/**").permitAll()
                .requestMatchers("/raspberry/api/**").permitAll()
                .requestMatchers("/api/raspberry/**").permitAll()
                .requestMatchers("/api/health", "/api-docs/**", "/swagger-ui/**", "/h2-console/**").permitAll()
                .requestMatchers("/api/user/**", "/api/users/**").hasAnyAuthority(
                    "EMPLOYEE", "DEPARTMENT_HEAD", ROLE_MANAGEMENT, ROLE_BUILDING_ADMIN, ROLE_SYSTEM_ADMIN
                )
                .requestMatchers("/api/department/**").hasAnyAuthority(
                    "DEPARTMENT_HEAD", ROLE_MANAGEMENT, ROLE_BUILDING_ADMIN, ROLE_SYSTEM_ADMIN
                )
                .requestMatchers("/api/management/**").hasAnyAuthority(
                    ROLE_MANAGEMENT, ROLE_BUILDING_ADMIN, ROLE_SYSTEM_ADMIN
                )
                .requestMatchers("/api/building/**").hasAuthority(ROLE_BUILDING_ADMIN)
                .requestMatchers("/api/admin/**").hasAuthority(ROLE_SYSTEM_ADMIN)
                .requestMatchers("/api/**").authenticated()
                .anyRequest().permitAll())
            .exceptionHandling(exception -> exception
                .accessDeniedHandler((request, response, ex) -> response.setStatus(HttpStatus.FORBIDDEN.value()))
                .authenticationEntryPoint((request, response, ex) -> response.setStatus(HttpStatus.UNAUTHORIZED.value())))
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
            .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()));

        return http.build();
    }

    /**
     * Builds the CORS configuration from application properties.
     *
     * @return CORS configuration source.
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        List<String> originsList = Arrays.stream(allowedOrigins.split(","))
            .map(String::trim)
            .filter(s -> !s.isBlank())
            .toList();
        List<String> methodsList = Arrays.stream(allowedMethods.split(",")).map(String::trim).toList();
        List<String> headersList = Arrays.stream(allowedHeaders.split(",")).map(String::trim).toList();

        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(originsList);
        config.setAllowedMethods(methodsList);
        config.setAllowedHeaders(headersList);
        config.setAllowCredentials(allowCredentials);
        config.setMaxAge(maxAge);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}

