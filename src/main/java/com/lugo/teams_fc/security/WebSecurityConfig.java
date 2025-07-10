package com.lugo.teams_fc.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class WebSecurityConfig {

    private final UserDetailsServiceImpl userDetailsService;

    private final CustomLoginSuccessHandler successHandler;

    public WebSecurityConfig(UserDetailsServiceImpl userDetailsService,
                             CustomLoginSuccessHandler successHandler) {
        this.userDetailsService = userDetailsService;
        this.successHandler = successHandler;
    }


    @Bean
    @Order(2)
    public SecurityFilterChain webSecurityFilterChain(HttpSecurity http) throws Exception {
        return http
                .securityMatcher("/web/**", "/login", "/registro", "/logout", "/") // HTML only
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/web/public/**").permitAll()
                        .requestMatchers(
                                "/", "/web/**", "/web/auth/**", "/auth/**",
                                "/css/**", "/js/**", "/images/**", "/web/public/**"
                        ).permitAll()

                        .requestMatchers("/web/admin/**").hasRole("ADMIN")
                        .requestMatchers("/web/player/**").hasAnyRole("USER")
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/web/login")                      // Vista de login
                        .loginProcessingUrl("/auth/login")                 // Procesamiento por Spring
                        .failureUrl("/web/login?error")               // Redirección si falla
                        .successHandler(successHandler)// A dónde va si sale bien
                        .failureUrl("/web/login?error")
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/web/login?logout")       // Logout limpio
                )
                .authenticationProvider(daoAuthenticationProvider())
                .csrf(AbstractHttpConfigurer::disable)
                .build();
    }

    @Bean
    public DaoAuthenticationProvider daoAuthenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(new BCryptPasswordEncoder());
        return provider;
    }

}