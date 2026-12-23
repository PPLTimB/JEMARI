package com.jemari.wallet;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public class WithdrawalRequest {

    @NotNull(message = "Nominal penarikan wajib diisi")
    @DecimalMin(value = "10000.00", message = "Minimal penarikan adalah Rp 10.000")
    private BigDecimal amount;

    @NotBlank(message = "Metode/nama bank wajib diisi")
    @Size(max = 50, message = "Metode maksimal 50 karakter")
    private String methodName;

    @NotBlank(message = "Nomor rekening/e-wallet wajib diisi")
    @Size(max = 50, message = "Nomor rekening maksimal 50 karakter")
    private String accountNumber;

    @NotBlank(message = "Nama pemilik rekening wajib diisi")
    @Size(max = 150, message = "Nama pemilik rekening maksimal 150 karakter")
    private String accountHolder;

    private String note;

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public String getMethodName() { return methodName; }
    public void setMethodName(String methodName) { this.methodName = methodName; }

    public String getAccountNumber() { return accountNumber; }
    public void setAccountNumber(String accountNumber) { this.accountNumber = accountNumber; }

    public String getAccountHolder() { return accountHolder; }
    public void setAccountHolder(String accountHolder) { this.accountHolder = accountHolder; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
}
