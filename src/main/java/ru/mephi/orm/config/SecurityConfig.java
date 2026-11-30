package ru.mephi.orm.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Locale;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import ru.mephi.orm.repository.UserRepository;

@Configuration
public class SecurityConfig {
    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    UserDetailsService userDetailsService(UserRepository users) {
        return email -> users.findByEmail(email.strip().toLowerCase(Locale.ROOT))
                .map(AccountPrincipal::new)
                .orElseThrow(() -> new UsernameNotFoundException("Invalid credentials"));
    }

    @Bean
    SecurityFilterChain security(HttpSecurity http, ObjectMapper mapper, UserRepository users) throws Exception {
        return http.authorizeHttpRequests(registry -> registry
                        .requestMatchers(HttpMethod.GET, "/api/csrf", "/actuator/health").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/users", "/api/session").permitAll()
                        .anyRequest().authenticated())
                .addFilterAfter(new AccountSessionFilter(users), SecurityContextHolderFilter.class)
                .requestCache(cache -> cache.disable())
                .formLogin(form -> form.loginPage("/api/session").loginProcessingUrl("/api/session")
                        .usernameParameter("email")
                        .successHandler((request, response, auth) -> response.setStatus(204))
                        .failureHandler((request, response, error) ->
                                problem(mapper, response, HttpStatus.UNAUTHORIZED, "Invalid credentials")))
                .logout(logout -> logout.logoutUrl("/api/session/logout")
                        .deleteCookies("JSESSIONID")
                        .logoutSuccessHandler((request, response, auth) -> response.setStatus(204)))
                .exceptionHandling(handlers -> handlers
                        .authenticationEntryPoint((request, response, error) ->
                                problem(mapper, response, HttpStatus.UNAUTHORIZED, "Sign in to access this resource"))
                        .accessDeniedHandler((request, response, error) ->
                                problem(mapper, response, HttpStatus.FORBIDDEN, "Access denied or invalid CSRF token")))
                .build();
    }

    private static void problem(ObjectMapper mapper, HttpServletResponse response, HttpStatus status, String message)
            throws IOException {
        response.setStatus(status.value());
        response.setContentType("application/problem+json");
        mapper.writeValue(response.getOutputStream(), ProblemDetail.forStatusAndDetail(status, message));
    }
}
