package com.foodretail.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public class MenuDtos {

    public record FoodItemRequest(
            @NotBlank @Size(max = 120) String name,
            @Size(max = 500) String description,
            @NotBlank @Size(max = 60) String category,
            @NotNull @DecimalMin("0.01") BigDecimal price,
            @NotNull @Min(0) Integer stockQuantity,
            @NotNull @Min(1) Integer prepTimeMinutes,
            @Size(max = 500) String imageUrl,
            Boolean active
    ) {}

    public record StockAdjustRequest(
            @NotNull @Min(0) Integer stockQuantity,
            Boolean active
    ) {}

    public record FoodItemResponse(
            Long id,
            String name,
            String description,
            String category,
            BigDecimal price,
            Integer stockQuantity,
            Integer prepTimeMinutes,
            String imageUrl,
            boolean active,
            String availabilityBadge
    ) {}
}
