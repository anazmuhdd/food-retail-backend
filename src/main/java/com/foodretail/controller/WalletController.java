package com.foodretail.controller;

import com.foodretail.dto.WalletDtos.*;
import com.foodretail.security.AuthenticatedUser;
import com.foodretail.service.WalletService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/wallet")
@Tag(name = "Wallet", description = "Customer wallet balance and top-ups")
public class WalletController {

    private final WalletService walletService;

    public WalletController(WalletService walletService) {
        this.walletService = walletService;
    }

    @GetMapping
    @Operation(summary = "Get wallet", description = "Returns the authenticated user's wallet balance and transaction history")
    public ResponseEntity<WalletResponse> getWallet(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(walletService.getWallet(user.userId()));
    }

    @PostMapping("/topup")
    @Operation(summary = "Top up wallet", description = "Adds funds to the authenticated user's wallet (min 1.00, max configured by app.wallet.max-topup)")
    public ResponseEntity<WalletResponse> topUp(@AuthenticationPrincipal AuthenticatedUser user,
                                                @Valid @RequestBody TopUpRequest req) {
        return ResponseEntity.ok(walletService.topUp(user.userId(), req));
    }
}
