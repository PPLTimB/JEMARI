package com.jemari.wallet;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WalletWithdrawalRepository extends JpaRepository<WalletWithdrawal, Long> {
    List<WalletWithdrawal> findByWalletIdOrderByCreatedAtDescIdDesc(Long walletId);

    List<WalletWithdrawal> findByWalletIdAndStatusOrderByCreatedAtDescIdDesc(
            Long walletId,
            WithdrawalStatus status
    );
}
