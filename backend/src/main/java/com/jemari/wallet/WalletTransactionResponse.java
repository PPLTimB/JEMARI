package com.jemari.wallet;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class WalletTransactionResponse {
    private Long id;
    private Long escrowId;
    private Long projectId;
    private Long withdrawalId;
    private String servicePackageTitle;
    private String umkmBusinessName;
    private WalletTransactionType type;
    private WalletTransactionDirection direction;
    private WalletTransactionStatus status;
    private BigDecimal amount;
    private BigDecimal balanceBefore;
    private BigDecimal balanceAfter;
    private String description;
    private LocalDateTime createdAt;

    public WalletTransactionResponse(
            Long id,
            Long escrowId,
            Long projectId,
            Long withdrawalId,
            String servicePackageTitle,
            String umkmBusinessName,
            WalletTransactionType type,
            WalletTransactionDirection direction,
            WalletTransactionStatus status,
            BigDecimal amount,
            BigDecimal balanceBefore,
            BigDecimal balanceAfter,
            String description,
            LocalDateTime createdAt
    ) {
        this.id = id;
        this.escrowId = escrowId;
        this.projectId = projectId;
        this.withdrawalId = withdrawalId;
        this.servicePackageTitle = servicePackageTitle;
        this.umkmBusinessName = umkmBusinessName;
        this.type = type;
        this.direction = direction;
        this.status = status;
        this.amount = amount;
        this.balanceBefore = balanceBefore;
        this.balanceAfter = balanceAfter;
        this.description = description;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public Long getEscrowId() { return escrowId; }
    public Long getProjectId() { return projectId; }
    public Long getWithdrawalId() { return withdrawalId; }
    public String getServicePackageTitle() { return servicePackageTitle; }
    public String getUmkmBusinessName() { return umkmBusinessName; }
    public WalletTransactionType getType() { return type; }
    public WalletTransactionDirection getDirection() { return direction; }
    public WalletTransactionStatus getStatus() { return status; }
    public BigDecimal getAmount() { return amount; }
    public BigDecimal getBalanceBefore() { return balanceBefore; }
    public BigDecimal getBalanceAfter() { return balanceAfter; }
    public String getDescription() { return description; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
