package com.foodretail.controller;

import com.foodretail.dto.OrderDtos.*;
import com.foodretail.security.AuthenticatedUser;
import com.foodretail.service.OrderEventService;
import com.foodretail.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;
    private final OrderEventService orderEventService;

    public OrderController(OrderService orderService, OrderEventService orderEventService) {
        this.orderService = orderService;
        this.orderEventService = orderEventService;
    }

    @PostMapping
    public ResponseEntity<OrderResponse> placeOrder(@AuthenticationPrincipal AuthenticatedUser user,
                                                    @Valid @RequestBody PlaceOrderRequest req) {
        return ResponseEntity.ok(orderService.placeOrder(user.userId(), req));
    }

    @GetMapping("/my")
    public ResponseEntity<List<OrderResponse>> myOrders(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(orderService.getCustomerOrders(user.userId()));
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@AuthenticationPrincipal AuthenticatedUser user) {
        boolean isAdmin = "ADMIN".equals(user.role());
        return orderEventService.subscribe(user.userId(), isAdmin);
    }
}
