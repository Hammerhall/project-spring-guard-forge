package io.hammerhall.springguard.core.sup;

import org.springframework.security.core.userdetails.UserDetailsService;

/**
 * Две книги людей службы поддержки «Фенсалир». Ведут их разные отделы, и один и тот же логин бывает в обеих: это два разных
 * человека с разными паролями.
 *
 * @param clients   клиенты
 * @param operators операторы
 */
public record SupportBooks(UserDetailsService clients, UserDetailsService operators) {
}
