package io.hammerhall.springguard.core.sto;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

/** Дверь внутреннего сайта магазина «Кременъ»: у каждого раздела торгового зала — одна должность, которой он открыт. */
@Configuration(proxyBeanMethods = false)
public class HallDoor {

    @Bean
    public SecurityFilterChain hallRules(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(rules -> rules
                        .requestMatchers("/cashdesk/**").hasRole("SELLER")
                        .requestMatchers("/returns/**").hasRole("SENIOR")
                        .requestMatchers("/salaries/**").hasRole("DIRECTOR")
                        .anyRequest().authenticated())
                .httpBasic(Customizer.withDefaults())
                .build();
    }
}
