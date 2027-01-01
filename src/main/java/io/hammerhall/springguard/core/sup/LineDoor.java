package io.hammerhall.springguard.core.sup;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

/** Дверь приложения поддержки «Фенсалир»: у каждого раздела — группа, которой он открыт. */
@Configuration(proxyBeanMethods = false)
public class LineDoor {

    @Bean
    public SecurityFilterChain lineRules(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(rules -> rules
                        .requestMatchers("/clients/**").hasRole("OPERATOR")
                        .requestMatchers("/calls/**").hasRole("CALLS")
                        .requestMatchers("/letters/**").hasRole("LETTERS")
                        .requestMatchers("/summary/**").hasRole("LEAD")
                        .anyRequest().authenticated())
                .httpBasic(Customizer.withDefaults())
                .build();
    }
}
