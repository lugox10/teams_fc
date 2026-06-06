package com.lugo.teams_fc.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.StaticHeadersWriter;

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
    @Order(2)//esta opcion es para asegurar que esta configuración se evalúe después de otras configuraciones de seguridad, como la de API. Si no tienes otras configuraciones, puedes omitir el @Order.
    public SecurityFilterChain webSecurityFilterChain(HttpSecurity http) throws Exception {
        return http
                .securityMatcher("/web/**", "/login", "/registro", "/logout", "/", "/player-market/**", "/convocatoria/**")
                .authorizeHttpRequests(auth -> auth
                        // Rutas públicas
                        .requestMatchers("/", "/health").permitAll()
                        .requestMatchers(
                                "/",
                                "/web/public/**",
                                "/web/auth/**",
                                "/web/home",
                                "/web/login",
                                "/web/league/registro-league",
                                "/web/leagues/public/**",
                                "/web/registro",
                                "/web/registro/**",
                                "/auth/**",
                                "/css/**",
                                "/js/**",
                                "/images/**",
                                "/uploads/**"
                        ).permitAll()

                        // Convocatorias públicas desde el correo
                        .requestMatchers(
                                "/convocatoria/respuesta",
                                "/convocatoria/respuesta-exito",
                                "/convocatoria/respuesta-error",
                                "/convocatoria/accion-invitado",
                                "/convocatoria/accion-miembro",
                                "/convocatoria/accion-cancelar",
                                "/convocatoria/responder",
                                "/convocatoria/invitacion-publica",           // ← NUEVO: página pública de invitación
                                "/convocatoria/confirmar-invitado-publico",
                                "/convocatoria/exito-invitado"
                        ).permitAll()

                        .requestMatchers("/convocatoria/admin/**").authenticated()
                        .requestMatchers("/convocatoria/**").authenticated()

                        .requestMatchers("/player-market/market").permitAll()
                        .requestMatchers("/player-market/apply").authenticated()

                        .requestMatchers("/web/league/api/**").permitAll()
                        .requestMatchers("/web/payments/**").authenticated()

                        .requestMatchers("/web/admin/**").hasRole("ADMIN")
                        .requestMatchers("/web/player/**").hasAnyRole("USER")

                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/")
                        .loginProcessingUrl("/login")
                        .failureUrl("/web/login?error")
                        .successHandler(successHandler)
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/") // Redirige al home de ligas
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                )
                .authenticationProvider(daoAuthenticationProvider())
                .csrf(AbstractHttpConfigurer::disable)
                // Cabeceras para evitar caché de páginas privadas
                .headers(headers -> headers
                        .cacheControl(cache -> cache.disable()) // Desactiva el control por defecto
                        .addHeaderWriter(new StaticHeadersWriter(
                                "Cache-Control", "no-cache, no-store, max-age=0, must-revalidate"))
                        .addHeaderWriter(new StaticHeadersWriter("Pragma", "no-cache"))
                        .addHeaderWriter(new StaticHeadersWriter("Expires", "0"))
                )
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