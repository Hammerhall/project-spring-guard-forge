package io.hammerhall.springguard.support;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.http.MediaType;
import org.springframework.web.servlet.function.HandlerFunction;
import org.springframework.web.servlet.function.RequestPredicates;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.RouterFunctions;
import org.springframework.web.servlet.function.ServerRequest;
import org.springframework.web.servlet.function.ServerResponse;

/**
 * Страницы приложения, перед которыми стоит дверь. Каждая отвечает {@code 200} и строкой «метод адрес» на любой метод и
 * запоминает, что до неё дошло: {@link #visits()}. Если дверь запрос не пустила, страница о нём не узнает.
 *
 * <p>Адреса — образцами Spring MVC: {@code /catalog}, {@code /catalog/{number}}, {@code /cabinet/**}.
 */
public final class Pages implements RouterFunction<ServerResponse> {

    private final List<String> visits = new CopyOnWriteArrayList<>();
    private final RouterFunction<ServerResponse> routes;

    private Pages(String... patterns) {
        HandlerFunction<ServerResponse> page = this::answer;
        RouterFunction<ServerResponse> all = null;
        for (String pattern : patterns) {
            RouterFunction<ServerResponse> one = RouterFunctions.route(
                    RequestPredicates.path(pattern), page);
            all = all == null ? one : all.and(one);
        }
        if (all == null) {
            throw new IllegalArgumentException("Нужен хотя бы один адрес");
        }
        this.routes = all;
    }

    /** Страницы по этим адресам. */
    public static Pages at(String... patterns) {
        return new Pages(patterns);
    }

    private ServerResponse answer(ServerRequest request) {
        String visit = request.method() + " " + request.path();
        visits.add(visit);
        return ServerResponse.ok().contentType(MediaType.parseMediaType("text/plain;charset=UTF-8")).body(visit);
    }

    /** Что дошло до страниц: «GET /catalog», по порядку. */
    public List<String> visits() {
        return List.copyOf(visits);
    }

    @Override
    public Optional<HandlerFunction<ServerResponse>> route(ServerRequest request) {
        return routes.route(request);
    }
}
