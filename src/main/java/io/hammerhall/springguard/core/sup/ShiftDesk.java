package io.hammerhall.springguard.core.sup;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Экран смены в службе поддержки «Фенсалир»: кто за ним и показывать ли кнопку «Закрыть смену». Кнопку экран показывает
 * старшему: спрашивает у приложения, есть ли у вошедшего роль {@code LEAD}.
 */
@RestController
public class ShiftDesk {

    @GetMapping(path = "/desk", produces = "text/plain;charset=UTF-8")
    public String desk(HttpServletRequest request) {
        return "За экраном: " + request.getRemoteUser()
                + ". Кнопка «Закрыть смену»: " + (request.isUserInRole("LEAD") ? "есть" : "нет");
    }
}
