package com.foodretail.dto;

import com.foodretail.entity.TransactionReason;
import com.foodretail.entity.TransactionType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public class WalletDtos {

    public record TopUpRequest(
            @NotNull @DecimalMin(value = "1.00", message = "Top-up amount must be at least ₹1.00")
            BigDecimal amount
    ) {}

    public record TransactionDto(
            Long id,
            TransactionType type,
            TransactionReason reason,
            BigDecimal amount,
            Long referenceOrderId,
            String description,
            Instant createdAt
    ) {}

    public record WalletResponse(
            Long walletId,
            BigDecimal balance,
            List<TransactionDto> transactions
    ) {}
}
