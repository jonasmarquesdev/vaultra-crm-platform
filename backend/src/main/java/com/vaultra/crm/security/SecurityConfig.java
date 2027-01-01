package com.vaultra.crm.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.vaultra.crm.config.AppProperties;
import jakarta.servlet.DispatcherType;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;
import java.util.List;
import java.util.Set;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    /** Abrem, renovam, trocam ou encerram a sessão a partir do corpo da requisição. */
    private static final String[] SESSION_ENDPOINTS = {
            "/api/auth/register",
            "/api/auth/login",
            "/api/auth/refresh",
            "/api/auth/switch-tenant",
            "/api/auth/create-tenant",
            "/api/auth/leave-team",
            "/api/auth/logout"
    };

    /** Envios do formulário que cada empresa cola no próprio site. */
    private static final String SITE_FORM_PREFIX = "/api/site/";

    private static final String[] PUBLIC_ENDPOINTS = {
            "/api/auth/catalog-presets",
            "/api/webhooks/**",
            SITE_FORM_PREFIX + "**",
            "/actuator/health"
    };

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http,
                                            SubscriptionAccessFilter subscriptionAccessFilter) throws Exception {
        http
                .csrf(csrf -> csrf.disable()) // API stateless com Bearer token: sem cookies de sessão
                .cors(cors -> {
                })
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // Despachos assíncronos (SSE) e de erro herdam a autorização da requisição original.
                        .dispatcherTypeMatchers(DispatcherType.ASYNC, DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(SESSION_ENDPOINTS).permitAll()
                        .requestMatchers(PUBLIC_ENDPOINTS).permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2
                        .bearerTokenResolver(bearerTokenResolver())
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())))
                .addFilterAfter(subscriptionAccessFilter, BearerTokenAuthenticationFilter.class);
        return http.build();
    }

    /**
     * Nos endpoints de sessão o access token é ignorado. Ele é da empresa atual e prenderia a transação a ela
     * ({@link TenantScope}), mas o login, a troca, a criação e a saída de empresa gravam em outra. O mesmo vale para o
     * formulário do site, em que a empresa vem da chave.
     */
    private static BearerTokenResolver bearerTokenResolver() {
        DefaultBearerTokenResolver resolver = new DefaultBearerTokenResolver();
        Set<String> sessionEndpoints = Set.of(SESSION_ENDPOINTS);
        return request -> {
            String path = request.getRequestURI();
            boolean ignored = sessionEndpoints.contains(path) || path.startsWith(SITE_FORM_PREFIX);
            return ignored ? null : resolver.resolve(request);
        };
    }

    /** O filtro roda só dentro da cadeia do Spring Security; evita que o Boot o registre de novo no servlet. */
    @Bean
    FilterRegistrationBean<SubscriptionAccessFilter> subscriptionAccessFilterRegistration(SubscriptionAccessFilter filter) {
        FilterRegistrationBean<SubscriptionAccessFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    /** Converte o claim {@code role} em autoridade {@code ROLE_<ROLE>} para uso em {@code hasRole(...)}. */
    private JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt ->
                List.of(new SimpleGrantedAuthority("ROLE_" + jwt.getClaimAsString(JwtClaims.ROLE))));
        return converter;
    }

    @Bean
    SecretKey jwtSigningKey(AppProperties properties) {
        byte[] keyBytes = Base64.getDecoder().decode(properties.jwt().secret());
        if (keyBytes.length < 32) {
            throw new IllegalStateException("app.jwt.secret precisa ter pelo menos 256 bits (32 bytes em Base64)");
        }
        return new SecretKeySpec(keyBytes, "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey jwtSigningKey) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(jwtSigningKey));
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKey jwtSigningKey, AppProperties properties) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(jwtSigningKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(properties.jwt().issuer()));
        return decoder;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(AppProperties properties) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(properties.cors().allowedOrigins());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        config.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration(SITE_FORM_PREFIX + "**", anySite());
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }

    /**
     * O formulário é enviado dos sites das empresas. Quem confere o domínio é o {@code SiteFormSubmissionService}, com a
     * lista de cada uma: recusar aqui esconderia do navegador o motivo da recusa.
     */
    private static CorsConfiguration anySite() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of(CorsConfiguration.ALL));
        config.setAllowedMethods(List.of("POST"));
        config.setAllowedHeaders(List.of("Content-Type"));
        config.setMaxAge(3600L);
        return config;
    }
}
