package com.jemari.wallet;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WalletTransactionRepository extends JpaRepository<WalletTransaction, Long> {
    boolean existsByEscrowId(Long escrowId);

    List<WalletTransaction> findByWalletIdOrderByCreatedAtDescIdDesc(Long walletId);

    List<WalletTransaction> findByWalletIdAndTypeOrderByCreatedAtDescIdDesc(
            Long walletId,
            WalletTransactionType type
    );

    List<WalletTransaction> findByWalletIdAndStatusOrderByCreatedAtDescIdDesc(
            Long walletId,
            WalletTransactionStatus status
    );

    List<WalletTransaction> findByWalletIdAndTypeAndStatusOrderByCreatedAtDescIdDesc(
            Long walletId,
            WalletTransactionType type,
            WalletTransactionStatus status
    );

    long countByWalletIdAndTypeAndStatus(
            Long walletId,
            WalletTransactionType type,
            WalletTransactionStatus status
    );
}
