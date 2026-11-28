package manga.app.comics.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {
    private final JwtServiceFilter jwtServiceFilter;
    public SecurityConfig(JwtServiceFilter jwtServiceFilter) {
        this.jwtServiceFilter = jwtServiceFilter;
    }
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity httpSecurity) throws Exception {
        httpSecurity
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/**", "/api/v1/auth/**", "/error").permitAll()
                        // Public Read & Payment Status endpoints (Chapter access guard handled in ChapterService)
                        .requestMatchers(HttpMethod.GET, "/api/v1/manga", "/api/v1/manga/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/payments/status/**").permitAll()
                        .requestMatchers("/api/v1/payments/**").authenticated()
                        //  Manga & Chapter Upload/Modify -> Sirf CREATOR aur ADMIN
                        .requestMatchers(HttpMethod.POST, "/api/v1/manga", "/api/v1/manga/**").hasAnyRole("CREATOR", "ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/v1/manga/**").hasAnyRole("CREATOR", "ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/manga/**").hasAnyRole("CREATOR", "ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/manga/**").hasAnyRole("CREATOR", "ADMIN")
                        // Role
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/creator/**").hasAnyRole("CREATOR", "ADMIN")
                        .requestMatchers("/api/user/**", "/api/v1/users/**").hasAnyRole("USER", "CREATOR", "ADMIN")
                        // Baaki sab authenticated
                        .anyRequest().authenticated()
                )
                .addFilterBefore(jwtServiceFilter, UsernamePasswordAuthenticationFilter.class);
        return httpSecurity.build();
    }
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }
}