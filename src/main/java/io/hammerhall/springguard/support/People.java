package io.hammerhall.springguard.support;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.stream.Stream;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * Люди, которые уже заведены в приложении: логин, пароль, роли. Пароль хранится отпечатком с пометкой вида, поэтому своего
 * кодировщика приложению не нужно. Сила отпечатка малая — чтобы проверка не ждала.
 *
 * <pre>{@code
 * GuardTask.start(StoCode0001.class, pages, People.with("olga", "utro-tuman", "SELLER").and("petr", "den-dozhd").book());
 * }</pre>
 */
public final class People {

    private static final BCryptPasswordEncoder QUICK = new BCryptPasswordEncoder(4);

    private final List<UserDetails> people = new ArrayList<>();

    private People() {
    }

    /** Пустая книга: людей добавляют {@link #and} и {@link #card}. */
    public static People none() {
        return new People();
    }

    public static People with(String login, String password, String... roles) {
        return new People().and(login, password, roles);
    }

    public People and(String login, String password, String... roles) {
        return card(login, password, Stream.of(roles).map(role -> "ROLE_" + role).toArray(String[]::new));
    }

    /** Человек с готовым списком прав. */
    public People card(String login, String password, String... words) {
        people.add(new Card(login, "{bcrypt}" + QUICK.encode(password),
                Stream.of(words).<GrantedAuthority>map(SimpleGrantedAuthority::new).toList()));
        return this;
    }

    /** Все эти люди — бином, у которого вход их и спросит. Карточки не меняются: сколько ни входи, запись та же. */
    public UserDetailsService book() {
        List<UserDetails> book = List.copyOf(people);
        return login -> book.stream().filter(person -> person.getUsername().equals(login)).findFirst()
                .orElseThrow(() -> new UsernameNotFoundException("Нет такого логина: " + login));
    }

    private record Card(String getUsername, String getPassword, Collection<GrantedAuthority> getAuthorities)
            implements UserDetails {
    }
}
