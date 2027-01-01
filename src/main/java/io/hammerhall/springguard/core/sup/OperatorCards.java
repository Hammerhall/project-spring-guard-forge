package io.hammerhall.springguard.core.sup;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Картотека операторов службы поддержки «Фенсалир». Логины в ней записаны строчными буквами, каждый — один раз. */
public final class OperatorCards {

    /**
     * Карточка оператора.
     *
     * @param login       логин, строчными буквами
     * @param passwordTag отпечаток пароля с пометкой вида — такой, какой Spring Security сверяет без настройки
     * @param department  отдел: {@code phone}, {@code mail} или другой
     * @param senior      старший ли он в своём отделе
     */
    public record Card(String login, String passwordTag, String department, boolean senior) {
    }

    private final Map<String, Card> cards = new ConcurrentHashMap<>();

    /** Положить карточку в картотеку. */
    public OperatorCards add(Card card) {
        cards.put(card.login(), card);
        return this;
    }

    /** Карточка, на которой стоит ровно такой логин. */
    public Optional<Card> byLogin(String login) {
        return Optional.ofNullable(cards.get(login));
    }
}
