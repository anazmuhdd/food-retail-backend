package com.foodretail.controller;

import com.foodretail.dto.WalletDtos.*;
import com.foodretail.security.AuthenticatedUser;
import com.foodretail.service.WalletService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/wallet")
public class WalletController {

    private final WalletService walletService;

    public WalletController(WalletService walletService) {
        this.walletService = walletService;
    }

    @GetMapping
    public ResponseEntity<WalletResponse> getWallet(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(walletService.getWallet(user.userId()));
    }

    @PostMapping("/topup")
    public ResponseEntity<WalletResponse> topUp(@AuthenticationPrincipal AuthenticatedUser user,
                                                @Valid @RequestBody TopUpRequest req) {
        return ResponseEntity.ok(walletService.topUp(user.userId(), req));
    }
}
