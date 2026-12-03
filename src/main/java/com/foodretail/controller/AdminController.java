package com.foodretail.controller;

import com.foodretail.dto.AuthDtos.UserSummary;
import com.foodretail.dto.MenuDtos.*;
import com.foodretail.dto.OrderDtos.*;
import com.foodretail.entity.OrderStatus;
import com.foodretail.service.AuthService;
import com.foodretail.service.MenuService;
import com.foodretail.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@Tag(name = "Admin", description = "Admin-only endpoints for menu, inventory, orders, metrics, and customers (requires ADMIN role)")
public class AdminController {

    private final MenuService menuService;
    private final OrderService orderService;
    private final AuthService authService;

    public AdminController(MenuService menuService, OrderService orderService, AuthService authService) {
        this.menuService = menuService;
        this.orderService = orderService;
        this.authService = authService;
    }

    // --- Menu & Inventory CRUD ---
    @GetMapping("/menu")
    public ResponseEntity<List<FoodItemResponse>> listAllMenu() {
        return ResponseEntity.ok(menuService.getAllForAdmin());
    }

    @PostMapping("/menu")
    public ResponseEntity<FoodItemResponse> createMenuItem(@Valid @RequestBody FoodItemRequest req) {
        return ResponseEntity.ok(menuService.createItem(req));
    }

    @PutMapping("/menu/{id}")
    public ResponseEntity<FoodItemResponse> updateMenuItem(@PathVariable Long id,
                                                           @Valid @RequestBody FoodItemRequest req) {
        return ResponseEntity.ok(menuService.updateItem(id, req));
    }

    @PatchMapping("/menu/{id}/stock")
    public ResponseEntity<FoodItemResponse> adjustStock(@PathVariable Long id,
                                                        @Valid @RequestBody StockAdjustRequest req) {
        return ResponseEntity.ok(menuService.adjustStock(id, req));
    }

    @DeleteMapping("/menu/{id}")
    public ResponseEntity<Void> deleteMenuItem(@PathVariable Long id) {
        menuService.deleteItem(id);
        return ResponseEntity.noContent().build();
    }

    // --- Orders & Metrics ---
    @GetMapping("/orders")
    public ResponseEntity<List<OrderResponse>> listOrders(
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) Long customerId) {
        return ResponseEntity.ok(orderService.getAllOrders(status, customerId));
    }

    @PostMapping("/orders")
    public ResponseEntity<OrderResponse> createManualOrder(@Valid @RequestBody AdminCreateOrderRequest req) {
        return ResponseEntity.ok(orderService.adminCreateOrder(req));
    }

    @PutMapping("/orders/{id}")
    public ResponseEntity<OrderResponse> editOrder(@PathVariable Long id,
                                                   @Valid @RequestBody AdminEditOrderRequest req) {
        return ResponseEntity.ok(orderService.adminEditOrder(id, req));
    }

    @PatchMapping("/orders/{id}/status")
    public ResponseEntity<OrderResponse> updateStatus(@PathVariable Long id,
                                                      @Valid @RequestBody UpdateOrderStatusRequest req) {
        return ResponseEntity.ok(orderService.updateOrderStatus(id, req.status()));
    }

    @GetMapping("/metrics")
    public ResponseEntity<AdminMetricsResponse> getMetrics() {
        return ResponseEntity.ok(orderService.getAdminMetrics());
    }

    @GetMapping("/customers")
    public ResponseEntity<List<UserSummary>> listCustomers() {
        return ResponseEntity.ok(authService.listCustomers());
    }
}
