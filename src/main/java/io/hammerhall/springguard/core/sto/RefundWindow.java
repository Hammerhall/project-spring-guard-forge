package io.hammerhall.springguard.core.sto;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/** Окно возвратов на сайте магазина «Кременъ»: принимает чек и передаёт его службе возвратов. */
@RestController
public class RefundWindow {

    private final Refunds refunds;

    public RefundWindow(Refunds refunds) {
        this.refunds = refunds;
    }

    @PostMapping(path = "/refunds/{receipt}", produces = "text/plain;charset=UTF-8")
    public String refund(@PathVariable String receipt) {
        refunds.refund(receipt);
        return "Возврат по чеку " + receipt + " принят";
    }
}
