package com.payflow.controller;

import com.payflow.dto.WalletResponse;
import com.payflow.service.WalletService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/wallet")
@RequiredArgsConstructor
public class WalletController {
    
    private final WalletService walletService;
    
    @GetMapping
    public ResponseEntity<WalletResponse> getWallet(Authentication authentication) {
        log.info("Wallet information request received");
        WalletResponse response = walletService.getWallet(authentication);
        return ResponseEntity.ok(response);
    }
}
