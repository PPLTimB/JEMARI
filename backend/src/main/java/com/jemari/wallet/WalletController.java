package com.jemari.wallet;

import com.jemari.common.dto.ApiResponse;
import com.jemari.common.exception.ResourceNotFoundException;
import com.jemari.user.UserRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/wallet")
public class WalletController {

    private final WalletService walletService;
    private final UserRepository userRepository;

    public WalletController(WalletService walletService, UserRepository userRepository) {
        this.walletService = walletService;
        this.userRepository = userRepository;
    }

    @GetMapping("/me")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<WalletSummaryResponse>> getMyWallet(Authentication authentication) {
        Long userId = extractUserId(authentication);
        return ResponseEntity.ok(
                ApiResponse.ok("Ringkasan dompet berhasil diambil", walletService.getMyWalletSummary(userId))
        );
    }

    @GetMapping("/transactions")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<WalletTransactionResponse>>> getMyTransactions(
            Authentication authentication,
            @RequestParam(required = false) WalletTransactionType type,
            @RequestParam(required = false) WalletTransactionStatus status
    ) {
        Long userId = extractUserId(authentication);
        return ResponseEntity.ok(
                ApiResponse.ok(
                        "Riwayat transaksi dompet berhasil diambil",
                        walletService.getMyTransactions(userId, type, status)
                )
        );
    }

    @GetMapping("/transactions/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<WalletTransactionResponse>> getTransactionById(
            Authentication authentication,
            @PathVariable Long id
    ) {
        Long userId = extractUserId(authentication);
        return ResponseEntity.ok(
                ApiResponse.ok(
                        "Detail transaksi dompet berhasil diambil",
                        walletService.getTransactionById(userId, id)
                )
        );
    }

    @PostMapping("/withdrawals")
    @Transactional
    public ResponseEntity<ApiResponse<WithdrawalResponse>> createWithdrawal(
            Authentication authentication,
            @Valid @RequestBody WithdrawalRequest request
    ) {
        Long userId = extractUserId(authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(
                ApiResponse.ok("Pengajuan penarikan berhasil dibuat", walletService.createWithdrawal(userId, request))
        );
    }

    @GetMapping("/withdrawals")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<WithdrawalResponse>>> getMyWithdrawals(
            Authentication authentication,
            @RequestParam(required = false) WithdrawalStatus status
    ) {
        Long userId = extractUserId(authentication);
        return ResponseEntity.ok(
                ApiResponse.ok(
                        "Daftar pengajuan penarikan berhasil diambil",
                        walletService.getMyWithdrawals(userId, status)
                )
        );
    }

    @GetMapping("/withdrawals/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<WithdrawalResponse>> getWithdrawalById(
            Authentication authentication,
            @PathVariable Long id
    ) {
        Long userId = extractUserId(authentication);
        return ResponseEntity.ok(
                ApiResponse.ok(
                        "Detail pengajuan penarikan berhasil diambil",
                        walletService.getWithdrawalById(userId, id)
                )
        );
    }

    @PutMapping("/withdrawals/{id}")
    @Transactional
    public ResponseEntity<ApiResponse<WithdrawalResponse>> updateWithdrawal(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody WithdrawalRequest request
    ) {
        Long userId = extractUserId(authentication);
        return ResponseEntity.ok(
                ApiResponse.ok(
                        "Pengajuan penarikan berhasil diperbarui",
                        walletService.updateWithdrawal(userId, id, request)
                )
        );
    }

    @PatchMapping("/withdrawals/{id}/cancel")
    @Transactional
    public ResponseEntity<ApiResponse<WithdrawalResponse>> cancelWithdrawal(
            Authentication authentication,
            @PathVariable Long id
    ) {
        Long userId = extractUserId(authentication);
        return ResponseEntity.ok(
                ApiResponse.ok(
                        "Pengajuan penarikan berhasil dibatalkan",
                        walletService.cancelWithdrawal(userId, id)
                )
        );
    }

    private Long extractUserId(Authentication authentication) {
        String email = authentication.getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User tidak ditemukan"))
                .getId();
    }
}
