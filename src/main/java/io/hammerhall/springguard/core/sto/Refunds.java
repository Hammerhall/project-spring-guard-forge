package io.hammerhall.springguard.core.sto;

/** Возвраты магазина «Кременъ»: их зовут окно возвратов на сайте и ночная программа. */
public interface Refunds {

    /** Оформить возврат по номеру чека. */
    void refund(String receipt);
}
