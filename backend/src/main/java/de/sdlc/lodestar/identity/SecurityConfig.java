package de.sdlc.lodestar.identity;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoders;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;

import java.util.ArrayList;
import java.util.List;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    @Profile("!dev & !test")
    org.springframework.security.oauth2.jwt.JwtDecoder jwtDecoder(
            @Value("${LODESTAR_OIDC_ISSUER_URI}") String issuerUri) {
        return JwtDecoders.fromIssuerLocation(issuerUri);
    }

    @Bean
    @Profile("!dev & !test")
    SecurityFilterChain oidcSecurity(HttpSecurity http) throws Exception {
        http.csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/actuator/health", "/actuator/health/**", "/actuator/info").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(resourceServer -> resourceServer.jwt(jwt ->
                        jwt.jwtAuthenticationConverter(this::toAuthentication)));
        return http.build();
    }

    @Bean
    @Profile({"dev", "test"})
    SecurityFilterChain localSecurity(HttpSecurity http) throws Exception {
        http.csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/actuator/health", "/actuator/health/**", "/actuator/info").permitAll()
                        .anyRequest().authenticated())
                .httpBasic(Customizer.withDefaults());
        return http.build();
    }

    @Bean
    @Profile("dev")
    UserDetailsService devUsers(
            PasswordEncoder encoder,
            @Value("${LODESTAR_DEV_USERNAME:local}") String username,
            @Value("${LODESTAR_DEV_PASSWORD:}") String password) {
        if (password.isBlank()) {
            throw new IllegalStateException("LODESTAR_DEV_PASSWORD must be set for the dev profile");
        }
        return user -> {
            if (!username.equals(user)) {
                throw new org.springframework.security.core.userdetails.UsernameNotFoundException("Unknown user");
            }
            return User.withUsername(username)
                    .password(encoder.encode(password))
                    .authorities("idea.submit", "ROLE_PO", "ROLE_PORTFOLIO", "ROLE_AUDITOR")
                    .build();
        };
    }

    @Bean
    @Profile("test")
    UserDetailsService testUsers(PasswordEncoder encoder) {
        return user -> {
            if (!List.of("lodestar-test", "owner", "other", "lodestar-po", "lodestar-portfolio").contains(user)) {
                throw new org.springframework.security.core.userdetails.UsernameNotFoundException("Unknown user");
            }
            String[] authorities = "lodestar-po".equals(user)
                    ? new String[]{"ROLE_PO"}
                    : "lodestar-portfolio".equals(user)
                    ? new String[]{"ROLE_PORTFOLIO"}
                    : "owner".equals(user)
                    ? new String[]{"idea.submit", "ROLE_PO", "ROLE_PORTFOLIO", "ROLE_AUDITOR"}
                    : new String[]{"idea.submit"};
            return User.withUsername(user).password(encoder.encode("test-only-password"))
                    .authorities(authorities).build();
        };
    }

    private JwtAuthenticationToken toAuthentication(Jwt jwt) {
        List<SimpleGrantedAuthority> authorities = new ArrayList<>();
        Object rolesClaim = jwt.getClaims().get("roles");
        if (rolesClaim instanceof List<?> roles) {
            for (Object role : roles) {
                if (role instanceof String value && !value.isBlank()) {
                    authorities.add(new SimpleGrantedAuthority(value));
                }
            }
        }
        return new JwtAuthenticationToken(jwt, authorities, jwt.getSubject());
    }
}
