package com.jemari.wallet;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class WithdrawalResponse {
    private Long id;
    private Long walletId;
    private BigDecimal amount;
    private String methodName;
    private String accountNumber;
    private String accountHolder;
    private WithdrawalStatus status;
    private String note;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public WithdrawalResponse(
            Long id,
            Long walletId,
            BigDecimal amount,
            String methodName,
            String accountNumber,
            String accountHolder,
            WithdrawalStatus status,
            String note,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
        this.id = id;
        this.walletId = walletId;
        this.amount = amount;
        this.methodName = methodName;
        this.accountNumber = accountNumber;
        this.accountHolder = accountHolder;
        this.status = status;
        this.note = note;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() { return id; }
    public Long getWalletId() { return walletId; }
    public BigDecimal getAmount() { return amount; }
    public String getMethodName() { return methodName; }
    public String getAccountNumber() { return accountNumber; }
    public String getAccountHolder() { return accountHolder; }
    public WithdrawalStatus getStatus() { return status; }
    public String getNote() { return note; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
