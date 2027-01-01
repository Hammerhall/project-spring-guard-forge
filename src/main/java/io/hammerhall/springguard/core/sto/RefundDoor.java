package io.hammerhall.springguard.core.sto;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Дверь магазина «Кременъ» с окном возвратов: окно открыто всем, остальной сайт — тем, кто вошёл. Сайт открывают программы:
 * логин они шлют сами, cookie здесь нет, поэтому метка от чужих страниц не нужна.
 */
@Configuration(proxyBeanMethods = false)
public class RefundDoor {

    @Bean
    public SecurityFilterChain refundRules(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(rules -> rules
                        .requestMatchers("/refunds/**").permitAll()
                        .anyRequest().authenticated())
                .httpBasic(Customizer.withDefaults())
                .build();
    }
}
