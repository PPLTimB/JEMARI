package com.jemari.wallet;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class WalletSummaryResponse {
    private Long walletId;
    private Long freelancerProfileId;
    private BigDecimal availableBalance;
    private BigDecimal totalEarned;
    private BigDecimal pendingEscrowAmount;
    private long completedIncomeCount;
    private LocalDateTime updatedAt;

    public WalletSummaryResponse(
            Long walletId,
            Long freelancerProfileId,
            BigDecimal availableBalance,
            BigDecimal totalEarned,
            BigDecimal pendingEscrowAmount,
            long completedIncomeCount,
            LocalDateTime updatedAt
    ) {
        this.walletId = walletId;
        this.freelancerProfileId = freelancerProfileId;
        this.availableBalance = availableBalance;
        this.totalEarned = totalEarned;
        this.pendingEscrowAmount = pendingEscrowAmount;
        this.completedIncomeCount = completedIncomeCount;
        this.updatedAt = updatedAt;
    }

    public Long getWalletId() { return walletId; }
    public Long getFreelancerProfileId() { return freelancerProfileId; }
    public BigDecimal getAvailableBalance() { return availableBalance; }
    public BigDecimal getTotalEarned() { return totalEarned; }
    public BigDecimal getPendingEscrowAmount() { return pendingEscrowAmount; }
    public long getCompletedIncomeCount() { return completedIncomeCount; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
