package com.foodretail.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "wallet_transactions")
public class WalletTransaction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "wallet_id", nullable = false)
    private Wallet wallet;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private TransactionType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private TransactionReason reason;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(name = "reference_order_id")
    private Long referenceOrderId;

    @Column(length = 255)
    private String description;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public WalletTransaction() {}

    public WalletTransaction(Wallet wallet, TransactionType type, TransactionReason reason,
                             BigDecimal amount, Long referenceOrderId, String description) {
        this.wallet = wallet;
        this.type = type;
        this.reason = reason;
        this.amount = amount;
        this.referenceOrderId = referenceOrderId;
        this.description = description;
    }

    public Long getId() { return id; }
    public Wallet getWallet() { return wallet; }
    public TransactionType getType() { return type; }
    public TransactionReason getReason() { return reason; }
    public BigDecimal getAmount() { return amount; }
    public Long getReferenceOrderId() { return referenceOrderId; }
    public String getDescription() { return description; }
    public Instant getCreatedAt() { return createdAt; }
}
