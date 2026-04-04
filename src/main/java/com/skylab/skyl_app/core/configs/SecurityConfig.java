package com.skylab.skyl_app.core.configs;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

import java.util.Collection;
import java.util.Map;
import java.util.stream.Collectors;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity httpSecurity) throws Exception {
        return httpSecurity
                .csrf(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/urls/getOriginalUrl/**").permitAll()


                        .requestMatchers("/shorten").hasAnyAuthority("skylapp:access", "skylapp:url:create")
                        .requestMatchers("/urls/getUserUrls").hasAnyAuthority("skylapp:access", "skylapp:url:get")
                        .requestMatchers("/urls/deleteUrl/**").hasAnyAuthority("skylapp:url:delete", "skylapp:moderator")
                        .requestMatchers("/urls/updateUrl/**").hasAnyAuthority("skylapp:url:update", "skylapp:moderator")

                        .requestMatchers("/urls/**").hasAuthority("skylapp:moderator")

                        .requestMatchers("/users/changePassword").hasAnyAuthority("skylapp:access", "skylapp:moderator")
                        .requestMatchers("/users/**").hasAuthority("skylapp:moderator")

                        .requestMatchers("/api/qrCodes/**").hasAnyAuthority("skylapp:access", "skylapp:qr:create")

                        .requestMatchers("/*").permitAll()

                        .anyRequest().authenticated()
                )
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
                )
                .build();
    }


    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(new KeycloakRoleConverter());
        return converter;
    }

}