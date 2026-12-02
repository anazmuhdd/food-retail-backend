package com.foodretail.dto;

import com.foodretail.entity.OrderStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public class OrderDtos {

    public record OrderItemInput(
            @NotNull Long foodItemId,
            @NotNull @Min(1) Integer quantity
    ) {}

    public record PlaceOrderRequest(
            @NotEmpty @Valid List<OrderItemInput> items,
            String notes
    ) {}

    public record AdminCreateOrderRequest(
            @NotNull Long customerId,
            @NotEmpty @Valid List<OrderItemInput> items,
            String notes
    ) {}

    public record AdminEditOrderItemInput(
            @NotNull Long foodItemId,
            @NotNull @Min(1) Integer quantity,
            @DecimalMin("0.00") BigDecimal customUnitPrice
    ) {}

    public record AdminEditOrderRequest(
            @NotEmpty @Valid List<AdminEditOrderItemInput> items,
            @DecimalMin("0.00") BigDecimal overrideTotalAmount,
            String notes
    ) {}

    public record UpdateOrderStatusRequest(
            @NotNull OrderStatus status
    ) {}

    public record OrderItemResponse(
            Long id,
            Long foodItemId,
            String itemName,
            BigDecimal unitPrice,
            Integer quantity,
            BigDecimal subtotal
    ) {}

    public record OrderResponse(
            Long id,
            String orderNumber,
            Long customerId,
            String customerName,
            String customerEmail,
            OrderStatus status,
            BigDecimal totalAmount,
            String notes,
            List<OrderItemResponse> items,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record AdminMetricsResponse(
            BigDecimal totalRevenue,
            long activeOrdersCount,
            long lowStockCount,
            List<TopSellingItem> topSellingItems
    ) {}

    public record TopSellingItem(
            Long foodItemId,
            String itemName,
            long totalQuantitySold,
            BigDecimal totalRevenue
    ) {}
}
