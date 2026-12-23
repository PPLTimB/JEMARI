package com.jemari.wallet;

import com.jemari.escrow.EscrowTransaction;

import java.util.List;

public interface WalletService {
    WalletSummaryResponse getMyWalletSummary(Long userId);

    List<WalletTransactionResponse> getMyTransactions(
            Long userId,
            WalletTransactionType type,
            WalletTransactionStatus status
    );

    WalletTransactionResponse getTransactionById(Long userId, Long transactionId);

    WithdrawalResponse createWithdrawal(Long userId, WithdrawalRequest request);

    List<WithdrawalResponse> getMyWithdrawals(Long userId, WithdrawalStatus status);

    WithdrawalResponse getWithdrawalById(Long userId, Long withdrawalId);

    WithdrawalResponse updateWithdrawal(Long userId, Long withdrawalId, WithdrawalRequest request);

    WithdrawalResponse cancelWithdrawal(Long userId, Long withdrawalId);

    void creditFromReleasedEscrow(EscrowTransaction escrow);
}
