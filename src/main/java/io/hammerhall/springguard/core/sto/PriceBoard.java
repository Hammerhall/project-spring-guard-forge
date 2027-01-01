package io.hammerhall.springguard.core.sto;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Доска цен магазина «Кременъ»: показывает цены, принимает новые и снимает старые. Каждое изменение доска записывает в журнал —
 * {@link #changes()}.
 */
@RestController
@RequestMapping(path = "/prices", produces = "text/plain;charset=UTF-8")
public class PriceBoard {

    private final Map<String, Integer> prices = new ConcurrentSkipListMap<>();
    private final List<String> changes = new CopyOnWriteArrayList<>();

    public PriceBoard(Map<String, Integer> prices) {
        this.prices.putAll(prices);
    }

    @GetMapping
    public String all() {
        return prices.entrySet().stream().map(line -> line.getKey() + ": " + line.getValue())
                .collect(Collectors.joining("\n"));
    }

    @GetMapping("/{article}")
    public ResponseEntity<String> one(@PathVariable String article) {
        Integer price = prices.get(article);
        return price == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(article + ": " + price);
    }

    @RequestMapping(path = "/{article}", method = {RequestMethod.PUT, RequestMethod.POST, RequestMethod.PATCH})
    public String change(@PathVariable String article, @RequestParam int price, HttpServletRequest request) {
        prices.put(article, price);
        changes.add(request.getRemoteUser() + " ставит " + article + ": " + price);
        return article + ": " + price;
    }

    @DeleteMapping("/{article}")
    public String remove(@PathVariable String article, HttpServletRequest request) {
        prices.remove(article);
        changes.add(request.getRemoteUser() + " снимает " + article);
        return "";
    }

    /** Кто, что и на что поменял, по порядку. */
    public List<String> changes() {
        return List.copyOf(changes);
    }

    /** Цена товара; {@code null} — на доске его нет. */
    public Integer priceOf(String article) {
        return prices.get(article);
    }
}
