package io.hammerhall.springguard.support;

import java.io.UnsupportedEncodingException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Что приложение ответило посетителю. Проверки возвращают тот же ответ: их пишут цепочкой, от статуса к телу. */
public final class Reply {

    private final String asked;
    private final MvcTestResult result;

    Reply(String asked, MvcTestResult result) {
        this.asked = asked;
        this.result = result;
    }

    /** Статус ответа. */
    public Reply expect(int status) {
        return same("статус", status, status());
    }

    /** Тело — ровно такой текст. */
    public Reply text(String body) {
        return same("тело", body, body());
    }

    /** Адрес, на который перевели: без имени сервера. */
    public Reply location(String path) {
        return same("перевод на", path, location());
    }

    /** Значение заголовка; {@code null} — заголовка быть не должно. */
    public Reply header(String name, String value) {
        return same("заголовок " + name, value, header(name));
    }

    /** Любая другая проверка; слова — что не так, если она не прошла. */
    public Reply check(boolean holds, String otherwise) {
        if (!holds) {
            throw new AssertionError(asked + " — " + otherwise);
        }
        return this;
    }

    private Reply same(String what, Object wanted, Object got) {
        return check(Objects.equals(wanted, got), what + ": ждали " + show(wanted) + ", пришло " + show(got));
    }

    private static String show(Object value) {
        return value == null ? "ничего" : value instanceof String text ? "«" + text + "»" : value.toString();
    }

    public int status() {
        if (result.getUnresolvedException() != null) {
            throw new AssertionError(asked + " — запрос не дошёл до ответа: " + result.getUnresolvedException(),
                    result.getUnresolvedException());
        }
        return result.getResponse().getStatus();
    }

    public String body() {
        try {
            return result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }

    public String header(String name) {
        return result.getResponse().getHeader(name);
    }

    public String location() {
        String where = header(HttpHeaders.LOCATION);
        if (where == null || where.startsWith("/")) {
            return where;
        }
        URI uri = URI.create(where);
        return uri.getRawPath() + (uri.getRawQuery() == null ? "" : "?" + uri.getRawQuery());
    }

    /** Ответ целиком — когда проверок здесь мало. */
    public MvcTestResult result() {
        return result;
    }
}
