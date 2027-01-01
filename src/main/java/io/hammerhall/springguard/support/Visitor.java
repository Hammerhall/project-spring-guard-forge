package io.hammerhall.springguard.support;

import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/**
 * Посетитель. Помнит cookie и сеанс, как настоящий клиент, и шлёт номер сеанса в каждом запросе. Метку от чужих страниц
 * (CSRF) берёт из последнего ответа — как её прочла бы страница с формой.
 *
 * <p>Сам по себе посетитель — программа: принимает любой ответ. {@link #browser()} делает из него браузер. Имя посетителя
 * стоит в сообщении, если ответ не тот.
 */
public final class Visitor {

    private static final String BROWSER_ACCEPTS = "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8";

    private final String name;
    private final MockMvcTester mvc;
    private final Map<String, Cookie> cookies = new LinkedHashMap<>();
    private final Map<String, String> headers = new LinkedHashMap<>();
    private MockHttpSession session;
    private CsrfToken mark;

    Visitor(String name, MockMvcTester mvc) {
        this.name = name;
        this.mvc = mvc;
    }

    /** Логин и пароль — в каждом следующем запросе (HTTP Basic). */
    public Visitor basic(String login, String password) {
        return header(HttpHeaders.AUTHORIZATION, "Basic "
                + Base64.getEncoder().encodeToString((login + ":" + password).getBytes(StandardCharsets.UTF_8)));
    }

    /** Браузер: в первую очередь ждёт страницу. */
    public Visitor browser() {
        return header(HttpHeaders.ACCEPT, BROWSER_ACCEPTS);
    }

    /** Программа, которая ждёт JSON. */
    public Visitor program() {
        return header(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE);
    }

    /** Заголовок в каждом следующем запросе. */
    public Visitor header(String name, String value) {
        headers.put(name, value);
        return this;
    }

    public Reply get(String uri) {
        return send(HttpMethod.GET, uri);
    }

    public Reply head(String uri) {
        return send(HttpMethod.HEAD, uri);
    }

    /** Отправить форму: поля парами «имя, значение», метка — сама, если страница её уже дала. */
    public Reply post(String uri, String... form) {
        return send(HttpMethod.POST, uri, request -> {
            for (int i = 0; i < form.length; i += 2) {
                request.param(form[i], form[i + 1]);
            }
            if (mark != null) {
                request.param(mark.getParameterName(), mark.getToken());
            }
        });
    }

    /** Запрос без тела и без метки. */
    public Reply send(HttpMethod method, String uri) {
        return send(method, uri, request -> {
        });
    }

    public Reply send(HttpMethod method, String uri, Consumer<MockMvcTester.MockMvcRequestBuilder> more) {
        var request = mvc.method(method).uri(uri);
        headers.forEach((header, value) -> request.header(header, value));
        more.accept(request);
        if (session != null && !session.isInvalid()) {
            request.session(session);
        }
        if (!cookies.isEmpty()) {
            request.cookie(cookies.values().toArray(Cookie[]::new));
        }
        String id = session == null ? null : session.getId();
        request.with(sent -> {
            if (id != null) {
                sent.setRequestedSessionId(id);
            }
            return sent;
        });
        MvcTestResult result = request.exchange();
        remember(result);
        return new Reply(name + ", " + method + " " + uri, result);
    }

    private void remember(MvcTestResult result) {
        if (result.getUnresolvedException() != null) {
            return; // ответа нет: об этом скажет Reply, вместе с именем посетителя
        }
        // Метку спрашивает страница с формой, когда рисует её: до первого вопроса метки нет ни в сеансе, ни в cookie.
        if (result.getRequest().getAttribute(CsrfToken.class.getName()) instanceof CsrfToken token
                && headers.getOrDefault(HttpHeaders.ACCEPT, "").startsWith("text/html")) {
            token.getToken();
            mark = token;
        }
        var used = (MockHttpSession) result.getRequest().getSession(false);
        session = used == null || used.isInvalid() ? null : used;
        for (Cookie cookie : result.getResponse().getCookies()) {
            if (cookie.getMaxAge() == 0) {
                cookies.remove(cookie.getName());
            } else {
                cookies.put(cookie.getName(), cookie);
            }
        }
    }

    /** Номер сеанса; {@code null} — сеанса нет. */
    public String sessionId() {
        return session == null ? null : session.getId();
    }

    /** Закрыл браузер: сеанс пропал, долгие cookie остались. */
    public void closeBrowser() {
        session = null;
        mark = null;
        cookies.values().removeIf(cookie -> cookie.getMaxAge() < 0);
    }

    public Cookie cookie(String name) {
        return cookies.get(name);
    }
}
