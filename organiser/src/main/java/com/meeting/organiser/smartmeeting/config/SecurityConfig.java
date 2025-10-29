package com.meeting.organiser.smartmeeting.config;

import com.meeting.organiser.smartmeeting.model.User;
import com.meeting.organiser.smartmeeting.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Autowired
    private UserRepository userRepository;

    @Bean
    public UserDetailsService userDetailsService() {
        return username -> {
            User user = userRepository.findByUsername(username)
                    .orElseThrow(() -> new UsernameNotFoundException("User not found"));

            // Convert DB role to uppercase to ensure consistency
            String role = user.getRole().toUpperCase();

            return org.springframework.security.core.userdetails.User.builder()
                    .username(user.getUsername())
                    .password(user.getPassword())
                    .roles(role) // e.g., "HOD" or "FACULTY"
                    .build();
        };
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                // Public pages
                .requestMatchers("/", "/login", "/register", "/css/**", "/js/**", "/images/**").permitAll()

                // Meeting access rules
                .requestMatchers("/meetings/schedule").hasRole("HOD") // only HOD can schedule
                .requestMatchers("/meetings/save").hasRole("HOD")     // only HOD can save
                .requestMatchers("/meetings/delete/**").hasRole("HOD") // only HOD can delete
                .requestMatchers("/meetings/all").hasAnyRole("HOD", "FACULTY") // both can view
                .anyRequest().authenticated()
            )

            // Custom login page + role-based redirect
            .formLogin(form -> form
                .loginPage("/login")
                .permitAll()
                .successHandler((request, response, authentication) -> {
                    var authorities = authentication.getAuthorities();

                    if (authorities.stream().anyMatch(a -> a.getAuthority().equals("ROLE_HOD"))) {
                        response.sendRedirect("/menu"); // HOD dashboard
                    } else {
                        response.sendRedirect("/meetings/all"); // Faculty view page
                    }
                })
            )

            // Logout setup
            .logout(logout -> logout
                .logoutSuccessUrl("/login?logout")
                .permitAll()
            );

        return http.build();
    }
}
