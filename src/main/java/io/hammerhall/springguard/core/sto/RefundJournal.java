package io.hammerhall.springguard.core.sto;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

/** Журнал возвратов магазина «Кременъ»: по нему бухгалтерия считает, кто и сколько вернул. */
public final class RefundJournal {

    /**
     * Строка журнала.
     *
     * @param receipt номер чека
     * @param buyer   логин покупателя; {@code null} — возврат по чеку, без покупателя
     */
    public record Line(String receipt, String buyer) {
    }

    private final List<Line> lines = new CopyOnWriteArrayList<>();

    /** Возврат покупателя, которого магазин знает. */
    public void byBuyer(String receipt, String buyer) {
        lines.add(new Line(receipt, Objects.requireNonNull(buyer, "buyer")));
    }

    /** Возврат по чеку: кто его принёс, магазин не знает. */
    public void byReceipt(String receipt) {
        lines.add(new Line(receipt, null));
    }

    /** Все строки, по порядку. */
    public List<Line> lines() {
        return List.copyOf(lines);
    }
}
