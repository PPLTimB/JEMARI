
package com.jemari.common.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/**", "/v3/api-docs/**", "/swagger-ui/**").permitAll()
                .requestMatchers("/uploads/**").permitAll()
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login").permitAll()
                .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/service-packages/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/requests", "/api/requests/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/portfolios/freelancer/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/portfolios/{id:[0-9]+}").permitAll()

                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers("/api/freelancer/**").hasRole("FREELANCER")
                .requestMatchers("/api/freelancer-profiles/me/**").hasRole("FREELANCER")
                .requestMatchers("/api/wallet/**").hasRole("FREELANCER")

                // PBI-20: Pengelolaan berkas hasil pekerjaan
                .requestMatchers(HttpMethod.POST, "/api/projects/*/work-results")
                    .hasRole("FREELANCER")
                .requestMatchers(HttpMethod.GET, "/api/projects/*/work-results")
                    .hasAnyRole("FREELANCER", "UMKM")
                .requestMatchers(HttpMethod.GET, "/api/work-results/*/download")
                    .hasAnyRole("FREELANCER", "UMKM")
                .requestMatchers(HttpMethod.PUT, "/api/work-results/*")
                    .hasRole("FREELANCER")
                .requestMatchers(HttpMethod.DELETE, "/api/work-results/*")
                    .hasRole("FREELANCER")

                .requestMatchers("/api/paket/**").hasRole("UMKM")
                .requestMatchers("/api/katalog/**").hasRole("UMKM")
                // PBI-20: Daftar proyek milik Freelancer
                .requestMatchers(HttpMethod.GET, "/api/projects/freelancer/me")
                    .hasRole("FREELANCER")

                // Endpoint proyek lainnya khusus UMKM
                .requestMatchers(HttpMethod.GET, "/api/projects/*/progress", "/api/projects/*/progress/**").hasAnyRole("UMKM", "FREELANCER")
                .requestMatchers("/api/projects/*/progress", "/api/projects/*/progress/**").hasRole("FREELANCER")
                .requestMatchers("/api/projects/**").hasRole("UMKM")
                .requestMatchers(HttpMethod.GET, "/api/kategori/**").authenticated()
                .requestMatchers("/api/auth/me", "/api/umkm/**").authenticated()

                //Escrows
                .requestMatchers("/api/escrows/**").hasRole("UMKM")
                // PBI-25: Pemantauan status request & proyek untuk UMKM
                .requestMatchers("/api/monitoring/**").hasRole("UMKM")
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of("*"));
        configuration.setAllowedMethods(List.of(
                "GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"
        ));
        configuration.setAllowedHeaders(List.of("*"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);

        return source;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration authenticationConfiguration
    ) throws Exception {
        return authenticationConfiguration.getAuthenticationManager();
    }
}
