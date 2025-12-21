package com.student.travel_planner.config;

import com.student.travel_planner.model.Role;
import com.student.travel_planner.service.YandexCaptchaService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final UserDetailsService userDetailsService;
    private final YandexCaptchaService captchaService;

    public SecurityConfig(UserDetailsService userDetailsService, YandexCaptchaService captchaService) {
        this.userDetailsService = userDetailsService;
        this.captchaService = captchaService;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/register", "/login", "/css/**", "/js/**", "/images/**", "/error").permitAll()

                        // Ролевые разделы
                        .requestMatchers("/dashboard").authenticated()
                        .requestMatchers("/admin/**").hasRole(Role.ROLE_ADMIN.getRoleWithoutPrefix())
                        // Админ должен иметь доступ ко всем функциям
                        .requestMatchers("/planner/**").hasAnyRole(
                                Role.ROLE_PLANNER.getRoleWithoutPrefix(),
                                Role.ROLE_ADMIN.getRoleWithoutPrefix()
                        )
                        .requestMatchers("/traveler/**").hasAnyRole(
                                Role.ROLE_TRAVELER.getRoleWithoutPrefix(),
                                Role.ROLE_PLANNER.getRoleWithoutPrefix(),
                                Role.ROLE_ADMIN.getRoleWithoutPrefix()
                        )

                        .requestMatchers("/plans/**").hasAnyRole(
                                Role.ROLE_TRAVELER.getRoleWithoutPrefix(),
                                Role.ROLE_PLANNER.getRoleWithoutPrefix(),
                                Role.ROLE_ADMIN.getRoleWithoutPrefix()
                        )

                        // CRUD маршрутов
                        .requestMatchers("/routes/new", "/routes/*/edit").hasAnyRole(
                                Role.ROLE_PLANNER.getRoleWithoutPrefix(),
                                Role.ROLE_ADMIN.getRoleWithoutPrefix()
                        )
                        .requestMatchers(org.springframework.http.HttpMethod.POST, "/routes", "/routes/*", "/routes/*/delete")
                                .hasAnyRole(Role.ROLE_PLANNER.getRoleWithoutPrefix(), Role.ROLE_ADMIN.getRoleWithoutPrefix())

                        // Каталог и детали маршрутов доступны всем
                        .requestMatchers(org.springframework.http.HttpMethod.GET, "/routes", "/routes/", "/routes/**").permitAll()
                        // Избранное: только авторизованным
                        .requestMatchers(org.springframework.http.HttpMethod.POST, "/routes/*/favorite").authenticated()

                        // Profile: доступен всем авторизованным
                        .requestMatchers("/profile/**").authenticated()

                        // Бронирования:
                        // Traveler: свои бронирования
                        // Planner: просмотр бронирований по своим маршрутам
                        .requestMatchers("/bookings/**").hasAnyRole(
                                Role.ROLE_TRAVELER.getRoleWithoutPrefix(),
                                Role.ROLE_PLANNER.getRoleWithoutPrefix(),
                                Role.ROLE_ADMIN.getRoleWithoutPrefix()
                        )

                        // Reviews: смотреть могут все авторизованные; оставлять/удалять — любой авторизованный, модерация — только Admin
                        .requestMatchers("/reviews/route/**").authenticated()
                        .requestMatchers("/reviews/**").hasAnyRole(
                                Role.ROLE_TRAVELER.getRoleWithoutPrefix(),
                                Role.ROLE_PLANNER.getRoleWithoutPrefix(),
                                Role.ROLE_ADMIN.getRoleWithoutPrefix()
                        )

                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .defaultSuccessUrl("/dashboard", true)
                        .permitAll()
                )
                .addFilterBefore(new CaptchaAuthenticationFilter(captchaService, "/login"), UsernamePasswordAuthenticationFilter.class)
                .exceptionHandling(ex -> ex
                        .accessDeniedPage("/access-denied")
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/")
                        .permitAll()
                );

        return http.build();
    }

}
