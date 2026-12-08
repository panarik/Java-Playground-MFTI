package mfti.lessons.springPatterns.beans.controller;

import mfti.lessons.springPatterns.beans.service.OrderService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Слой представления. Тот же POST /order, что у голого сервера на порту 8080. Этот слушает 8081.
 *
 * Контроллер занимается только HTTP: принять запрос, отдать строку ответа.
 * Бизнес-логики здесь нет: заказ передаётся в {@link OrderService},
 * а уже сервис обходит отделы. Цепочка слоёв:
 * контроллер → сервис → отделы → нотификация.
 */
@RestController
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    // Tomcat принял POST /order и отдал его Spring.
    // @PostMapping говорит: тело запроса положи в аргумент body, строку return отдай клиенту как текст.
    @PostMapping(value = "/order", consumes = "text/plain", produces = "text/plain;charset=UTF-8")
    public String order(@RequestBody String body) {

        // @RequestBody уже вытащил байты тела из HTTP и сделал из них String.
        String text = body.strip();

        // Вся работа с заказом — в сервисном слое. Контроллер только передаёт текст и возвращает ответ.
        return orderService.place(text);
    }
}
