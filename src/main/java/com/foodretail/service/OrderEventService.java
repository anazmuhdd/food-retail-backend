package com.foodretail.service;

import com.foodretail.dto.OrderDtos.OrderResponse;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class OrderEventService {

    private record Subscriber(Long userId, boolean isAdmin, SseEmitter emitter) {}

    private final List<Subscriber> subscribers = new CopyOnWriteArrayList<>();

    public SseEmitter subscribe(Long userId, boolean isAdmin) {
        SseEmitter emitter = new SseEmitter(0L);
        Subscriber sub = new Subscriber(userId, isAdmin, emitter);
        subscribers.add(sub);

        emitter.onCompletion(() -> subscribers.remove(sub));
        emitter.onTimeout(() -> subscribers.remove(sub));
        emitter.onError(e -> subscribers.remove(sub));

        try {
            emitter.send(SseEmitter.event().name("connected").data("ok"));
        } catch (IOException e) {
            subscribers.remove(sub);
        }
        return emitter;
    }

    public void broadcastOrderUpdate(OrderResponse order) {
        for (Subscriber sub : subscribers) {
            if (sub.isAdmin() || sub.userId().equals(order.customerId())) {
                try {
                    sub.emitter().send(SseEmitter.event().name("order-update").data(order));
                } catch (IOException e) {
                    subscribers.remove(sub);
                }
            }
        }
    }
}
