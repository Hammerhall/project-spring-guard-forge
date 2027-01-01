package io.hammerhall.springguard.support;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.mock.web.MockServletContext;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextHolderStrategy;
import org.springframework.stereotype.Component;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.filter.DelegatingFilterProxy;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.util.UrlPathHelper;

/**
 * Приложение с дверью: Spring MVC и Spring Security из вложенных классов задачи ({@code @Configuration},
 * {@code @Component}, {@code @RestController}) и готовых объектов, которые кладёт проверка. Сервера и сети нет: запрос
 * проходит те же фильтры и обработчики в памяти.
 *
 * <p>Цепочка Spring Security стоит фильтром — как на сервере. Посетителя ({@link Visitor}) дверь узнаёт сама, по тому, что он
 * прислал: вошедшего ему никто не подставляет.
 */
public final class GuardTask implements AutoCloseable {

    @Configuration(proxyBeanMethods = false)
    @EnableWebMvc
    @EnableWebSecurity
    static class House {
    }

    /** Типы, в которые контейнер не превращает строки: файлы, потоки, адреса, ресурсы, классы. */
    private static final List<Class<?>> REJECTED_CONVERSIONS = List.of(
            java.io.InputStream.class, java.io.Reader.class, java.io.File.class, java.nio.file.Path.class,
            java.net.URL.class, java.net.URI.class, org.springframework.core.io.Resource.class,
            org.springframework.core.io.Resource[].class, org.xml.sax.InputSource.class, Class.class, Class[].class);

    /** Редактор-отказ: превращение строки в такой тип в задаче не нужно. */
    public static final class RejectingEditor extends java.beans.PropertyEditorSupport {
        @Override
        public void setAsText(String text) {
            throw new IllegalArgumentException("Превращать строку в этот тип в задачах нельзя: " + text);
        }
    }

    private final AnnotationConfigWebApplicationContext context;
    private final MockMvcTester mvc;
    private final ClassLoader solution;
    private final SecurityContextHolderStrategy before;

    private GuardTask(AnnotationConfigWebApplicationContext context, ClassLoader solution,
            SecurityContextHolderStrategy before) {
        this.context = context;
        this.solution = solution;
        this.before = before;
        this.mvc = MockMvcTester.from(context, builder -> builder
                .addFilters(serverPaths())
                .addFilters(new SolutionLoaderFilter(solution))
                .addFilters(new DelegatingFilterProxy("springSecurityFilterChain", context))
                .build());
    }

    /**
     * Поднять приложение: все вложенные классы задачи со стереотипом Spring и готовые объекты проверки — страницы
     * ({@link Pages}), люди ({@link People}), службы ядра. Вместо объекта можно дать класс ядра: тогда его создаст само
     * приложение, со всеми обёртками.
     */
    public static GuardTask start(Class<?> task, Object... beans) {
        SecurityContextHolderStrategy before = SecurityContextHolder.getContextHolderStrategy();
        var context = new AnnotationConfigWebApplicationContext();
        context.setServletContext(new MockServletContext());
        context.setClassLoader(task.getClassLoader());
        context.register(House.class);
        Arrays.stream(task.getDeclaredClasses())
                .filter(c -> AnnotatedElementUtils.hasAnnotation(c, Component.class))
                .forEach(context::register);
        Arrays.stream(beans).filter(Class.class::isInstance).forEach(type -> context.register((Class<?>) type));
        context.addBeanFactoryPostProcessor(factory -> {
            // Выражения в аннотациях (@Value("#{…}")) не вычисляются, строки в файлы и классы не превращаются.
            factory.setBeanExpressionResolver(null);
            for (Class<?> type : REJECTED_CONVERSIONS) {
                factory.registerCustomEditor(type, RejectingEditor.class);
            }
            for (int i = 0; i < beans.length; i++) {
                if (beans[i] instanceof Class<?>) {
                    continue;
                }
                factory.registerSingleton("given" + i + beans[i].getClass().getSimpleName(), beans[i]);
            }
        });
        ClassLoader solution = task.getClassLoader();
        inLoader(solution, () -> {
            context.refresh();
            return null;
        });
        return new GuardTask(context, solution, before);
    }

    /** Посетитель, которого никто не знает: ничего при нём нет. Имя — для сообщений проверки. */
    public Visitor visitor(String name) {
        return new Visitor(name, mvc);
    }

    /** Посетитель, который шлёт логин и пароль в каждом запросе (HTTP Basic). */
    public Visitor visitor(String name, String login, String password) {
        return visitor(name).basic(login, password);
    }

    /** Ответы приложения напрямую — когда посетителя мало. */
    public MockMvcTester mvc() {
        return mvc;
    }

    /** Бин приложения. */
    public <T> T bean(Class<T> type) {
        return inLoader(solution, () -> context.getBean(type));
    }

    @Override
    public void close() {
        inLoader(solution, () -> {
            context.close();
            return null;
        });
        // Способ хранить вошедшего — один на всё приложение: решение могло его сменить.
        SecurityContextHolder.setContextHolderStrategy(before);
        SecurityContextHolder.clearContext();
    }

    /**
     * Путь запроса — как у сервера, где обработчик стоит на «/»: {@code getServletPath()} — путь целиком,
     * {@code getPathInfo()} — {@code null}. {@code MockMvc} кладёт их наоборот.
     */
    private static Filter serverPaths() {
        return (request, response, chain) -> chain.doFilter(new HttpServletRequestWrapper((HttpServletRequest) request) {
            @Override
            public String getServletPath() {
                return UrlPathHelper.defaultInstance.getPathWithinApplication((HttpServletRequest) getRequest());
            }

            @Override
            public String getPathInfo() {
                return null;
            }
        }, response);
    }

    /** Загрузчик потока = загрузчик решения на время одного запроса. */
    private record SolutionLoaderFilter(ClassLoader solution) implements Filter {
        @Override
        public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
                throws IOException, ServletException {
            Thread thread = Thread.currentThread();
            ClassLoader previous = thread.getContextClassLoader();
            thread.setContextClassLoader(solution);
            try {
                chain.doFilter(request, response);
            } finally {
                thread.setContextClassLoader(previous);
            }
        }
    }

    private static <T> T inLoader(ClassLoader loader, Supplier<T> action) {
        Thread thread = Thread.currentThread();
        ClassLoader previous = thread.getContextClassLoader();
        thread.setContextClassLoader(loader);
        try {
            return action.get();
        } finally {
            thread.setContextClassLoader(previous);
        }
    }
}
