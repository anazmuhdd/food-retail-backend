package com.foodretail.service;

import com.foodretail.dto.WalletDtos.*;
import com.foodretail.entity.*;
import com.foodretail.exception.ApiException;
import com.foodretail.repository.WalletRepository;
import com.foodretail.repository.WalletTransactionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class WalletService {

    private static final Logger log = LoggerFactory.getLogger(WalletService.class);

    private final WalletRepository walletRepository;
    private final WalletTransactionRepository transactionRepository;
    private final BigDecimal maxTopUp;

    public WalletService(WalletRepository walletRepository,
                         WalletTransactionRepository transactionRepository,
                         @Value("${app.wallet.max-topup:10000.00}") BigDecimal maxTopUp) {
        this.walletRepository = walletRepository;
        this.transactionRepository = transactionRepository;
        this.maxTopUp = maxTopUp;
    }

    public WalletResponse getWallet(Long userId) {
        Wallet wallet = walletRepository.findByUserId(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Wallet not found"));
        List<TransactionDto> txs = transactionRepository.findByWalletIdOrderByCreatedAtDesc(wallet.getId())
                .stream()
                .map(tx -> new TransactionDto(
                        tx.getId(),
                        tx.getType(),
                        tx.getReason(),
                        tx.getAmount(),
                        tx.getReferenceOrderId(),
                        tx.getDescription(),
                        tx.getCreatedAt()
                ))
                .toList();
        return new WalletResponse(wallet.getId(), wallet.getBalance(), txs);
    }

    @Transactional
    public WalletResponse topUp(Long userId, TopUpRequest req) {
        BigDecimal amount = req.amount();
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Top-up amount must be positive");
        }
        if (amount.compareTo(maxTopUp) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Maximum single top-up limit is ₹" + maxTopUp);
        }

        Wallet wallet = walletRepository.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Wallet not found"));

        BigDecimal previousBalance = wallet.getBalance();
        wallet.setBalance(previousBalance.add(amount));
        walletRepository.save(wallet);
        log.info("[Wallet] Top-up userId={} walletId={} amount={} balance: {} -> {}",
                userId, wallet.getId(), amount, previousBalance, wallet.getBalance());

        WalletTransaction tx = new WalletTransaction(
                wallet,
                TransactionType.CREDIT,
                TransactionReason.SELF_TOPUP,
                amount,
                null,
                "Self-service wallet top-up"
        );
        transactionRepository.save(tx);

        return getWallet(userId);
    }
}
