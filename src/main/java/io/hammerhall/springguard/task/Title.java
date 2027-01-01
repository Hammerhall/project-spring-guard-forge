package io.hammerhall.springguard.task;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Название задачи — то, что видит пользователь в каталоге и над классом.
 *
 * <p>Название — сцена, а не условие: что сделать, сказано внутри задачи.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface Title {

    /** Название задачи. */
    String value();
}
