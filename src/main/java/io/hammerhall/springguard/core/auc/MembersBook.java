package io.hammerhall.springguard.core.auc;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Книга участников «Дома Одина»: у каждого логина одна запись пароля, такая, какой её внесли. Сама книга в записях ничего не
 * понимает и не меняет. Каждую перемену она отмечает в журнале.
 */
public final class MembersBook {

    private final Map<String, String> records = new ConcurrentHashMap<>();
    private final List<String> journal = new CopyOnWriteArrayList<>();

    /** Внести участника. */
    public MembersBook enrol(String login, String record) {
        if (records.putIfAbsent(login, record) != null) {
            throw new IllegalArgumentException("Такой участник уже есть: " + login);
        }
        journal.add("внесли " + login);
        return this;
    }

    /** Запись участника; {@code null} — такого логина в книге нет. */
    public String record(String login) {
        return records.get(login);
    }

    /** Заменить запись участника новой: прежней в книге больше нет. */
    public void replace(String login, String record) {
        if (records.replace(login, record) == null) {
            throw new IllegalArgumentException("Такого участника нет: " + login);
        }
        journal.add("заменили " + login);
    }

    /** Что с книгой делали, по порядку: «внесли freya», «заменили freya». */
    public List<String> journal() {
        return List.copyOf(journal);
    }
}
