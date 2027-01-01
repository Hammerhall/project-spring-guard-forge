package io.hammerhall.springguard.core.sto;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Книга покупателей магазина «Кременъ»: против логина — запись, с которой вход сверяет пароль. Книга хранит запись такой,
 * какой её дали, и сама ничего в ней не меняет.
 */
public final class BuyersBook {

    private final Map<String, String> records = new ConcurrentHashMap<>();

    /** Новая строка в книге. Логин, который в ней уже есть, второй раз не записывают. */
    public void write(String login, String record) {
        if (records.putIfAbsent(login, record) != null) {
            throw new IllegalStateException("Такой покупатель в книге уже есть: " + login);
        }
    }

    /** Запись против логина; {@code null} — такого покупателя в книге нет. */
    public String recordOf(String login) {
        return records.get(login);
    }
}
