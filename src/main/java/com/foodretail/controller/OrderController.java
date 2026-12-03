package com.foodretail.controller;

import com.foodretail.dto.OrderDtos.*;
import com.foodretail.security.AuthenticatedUser;
import com.foodretail.service.OrderEventService;
import com.foodretail.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
@Tag(name = "Orders", description = "Customer order placement, history, and real-time SSE updates")
public class OrderController {

    private final OrderService orderService;
    private final OrderEventService orderEventService;

    public OrderController(OrderService orderService, OrderEventService orderEventService) {
        this.orderService = orderService;
        this.orderEventService = orderEventService;
    }

    @PostMapping
    @Operation(summary = "Place an order", description = "Places a new food order, deducts wallet balance, and decrements item stock")
    public ResponseEntity<OrderResponse> placeOrder(@AuthenticationPrincipal AuthenticatedUser user,
                                                    @Valid @RequestBody PlaceOrderRequest req) {
        return ResponseEntity.ok(orderService.placeOrder(user.userId(), req));
    }

    @GetMapping("/my")
    @Operation(summary = "Get my orders", description = "Returns all orders placed by the authenticated customer")
    public ResponseEntity<List<OrderResponse>> myOrders(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(orderService.getCustomerOrders(user.userId()));
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "Subscribe to order events (SSE)", description = "Opens a Server-Sent Events stream for real-time order status updates")
    public SseEmitter stream(@AuthenticationPrincipal AuthenticatedUser user) {
        boolean isAdmin = "ADMIN".equals(user.role());
        return orderEventService.subscribe(user.userId(), isAdmin);
    }
}
