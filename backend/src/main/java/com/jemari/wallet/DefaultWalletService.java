package com.jemari.wallet;

import com.jemari.escrow.EscrowTransaction;
import com.jemari.profile.FreelancerProfile;
import com.jemari.profile.FreelancerProfileRepository;
import com.jemari.project.Project;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class DefaultWalletService implements WalletService {

    private static final BigDecimal ZERO = new BigDecimal("0.00");

    private final FreelancerWalletRepository walletRepository;
    private final WalletTransactionRepository transactionRepository;
    private final WalletWithdrawalRepository withdrawalRepository;
    private final FreelancerProfileRepository freelancerProfileRepository;

    public DefaultWalletService(
            FreelancerWalletRepository walletRepository,
            WalletTransactionRepository transactionRepository,
            WalletWithdrawalRepository withdrawalRepository,
            FreelancerProfileRepository freelancerProfileRepository
    ) {
        this.walletRepository = walletRepository;
        this.transactionRepository = transactionRepository;
        this.withdrawalRepository = withdrawalRepository;
        this.freelancerProfileRepository = freelancerProfileRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public WalletSummaryResponse getMyWalletSummary(Long userId) {
        FreelancerProfile profile = getFreelancerProfile(userId);
        FreelancerWallet wallet = walletRepository.findByFreelancerProfileId(profile.getId()).orElse(null);

        if (wallet == null) {
            return new WalletSummaryResponse(null, profile.getId(), ZERO, ZERO, ZERO, 0L, null);
        }

        long completedIncomeCount = transactionRepository.countByWalletIdAndTypeAndStatus(
                wallet.getId(),
                WalletTransactionType.PEMASUKAN_ESCROW,
                WalletTransactionStatus.BERHASIL
        );

        // pendingEscrowAmount diisi ZERO dulu sampai EscrowTransactionRepository & aturan DP/total disepakati.
        return new WalletSummaryResponse(
                wallet.getId(),
                profile.getId(),
                wallet.getAvailableBalance(),
                wallet.getTotalEarned(),
                ZERO,
                completedIncomeCount,
                wallet.getUpdatedAt()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<WalletTransactionResponse> getMyTransactions(
            Long userId,
            WalletTransactionType type,
            WalletTransactionStatus status
    ) {
        FreelancerProfile profile = getFreelancerProfile(userId);
        FreelancerWallet wallet = walletRepository.findByFreelancerProfileId(profile.getId()).orElse(null);
        if (wallet == null) {
            return List.of();
        }

        List<WalletTransaction> items;
        if (type != null && status != null) {
            items = transactionRepository.findByWalletIdAndTypeAndStatusOrderByCreatedAtDescIdDesc(
                    wallet.getId(), type, status
            );
        } else if (type != null) {
            items = transactionRepository.findByWalletIdAndTypeOrderByCreatedAtDescIdDesc(wallet.getId(), type);
        } else if (status != null) {
            items = transactionRepository.findByWalletIdAndStatusOrderByCreatedAtDescIdDesc(wallet.getId(), status);
        } else {
            items = transactionRepository.findByWalletIdOrderByCreatedAtDescIdDesc(wallet.getId());
        }

        return items.stream().map(this::toTransactionResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public WalletTransactionResponse getTransactionById(Long userId, Long transactionId) {
        FreelancerProfile profile = getFreelancerProfile(userId);
        WalletTransaction tx = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new EntityNotFoundException("Transaksi dompet tidak ditemukan"));

        if (!tx.getWallet().getFreelancerProfile().getId().equals(profile.getId())) {
            throw new AccessDeniedException("Anda tidak memiliki akses ke sumber daya ini");
        }
        return toTransactionResponse(tx);
    }

    @Override
    @Transactional
    public WithdrawalResponse createWithdrawal(Long userId, WithdrawalRequest request) {
        FreelancerProfile profile = getFreelancerProfile(userId);
        FreelancerWallet wallet = getOrCreateWallet(profile);
        BigDecimal amount = normalizeAmount(request.getAmount());

        if (wallet.getAvailableBalance().compareTo(amount) < 0) {
            throw new IllegalStateException("Saldo tersedia tidak mencukupi untuk penarikan ini");
        }

        BigDecimal before = wallet.getAvailableBalance();
        BigDecimal after = before.subtract(amount);
        wallet.setAvailableBalance(after);
        walletRepository.save(wallet);

        WalletWithdrawal withdrawal = new WalletWithdrawal(
                wallet,
                amount,
                request.getMethodName().trim(),
                request.getAccountNumber().trim(),
                request.getAccountHolder().trim(),
                request.getNote() != null ? request.getNote().trim() : null
        );
        WalletWithdrawal saved = withdrawalRepository.save(withdrawal);

        saveTransaction(
                wallet,
                null,
                null,
                saved,
                WalletTransactionType.PENARIKAN,
                WalletTransactionDirection.DEBIT,
                amount,
                before,
                after,
                "Pengajuan penarikan ke " + saved.getMethodName() + " (" + saved.getAccountNumber() + ")"
        );

        return toWithdrawalResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<WithdrawalResponse> getMyWithdrawals(Long userId, WithdrawalStatus status) {
        FreelancerProfile profile = getFreelancerProfile(userId);
        FreelancerWallet wallet = walletRepository.findByFreelancerProfileId(profile.getId()).orElse(null);
        if (wallet == null) {
            return List.of();
        }

        List<WalletWithdrawal> items = status != null
                ? withdrawalRepository.findByWalletIdAndStatusOrderByCreatedAtDescIdDesc(wallet.getId(), status)
                : withdrawalRepository.findByWalletIdOrderByCreatedAtDescIdDesc(wallet.getId());

        return items.stream().map(this::toWithdrawalResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public WithdrawalResponse getWithdrawalById(Long userId, Long withdrawalId) {
        FreelancerProfile profile = getFreelancerProfile(userId);
        WalletWithdrawal withdrawal = findOwnedWithdrawal(profile, withdrawalId);
        return toWithdrawalResponse(withdrawal);
    }

    @Override
    @Transactional
    public WithdrawalResponse updateWithdrawal(Long userId, Long withdrawalId, WithdrawalRequest request) {
        FreelancerProfile profile = getFreelancerProfile(userId);
        WalletWithdrawal withdrawal = findOwnedWithdrawal(profile, withdrawalId);

        if (withdrawal.getStatus() != WithdrawalStatus.DIAJUKAN) {
            throw new IllegalStateException(
                    "Hanya penarikan berstatus DIAJUKAN yang dapat diubah. Status saat ini: " + withdrawal.getStatus()
            );
        }

        FreelancerWallet wallet = withdrawal.getWallet();
        BigDecimal oldAmount = withdrawal.getAmount();
        BigDecimal newAmount = normalizeAmount(request.getAmount());
        BigDecimal diff = newAmount.subtract(oldAmount);

        if (diff.compareTo(BigDecimal.ZERO) != 0) {
            BigDecimal before = wallet.getAvailableBalance();
            if (diff.compareTo(BigDecimal.ZERO) > 0 && before.compareTo(diff) < 0) {
                throw new IllegalStateException("Saldo tersedia tidak mencukupi untuk penambahan nominal penarikan");
            }
            BigDecimal after = before.subtract(diff);
            wallet.setAvailableBalance(after);
            walletRepository.save(wallet);

            WalletTransactionDirection direction = diff.compareTo(BigDecimal.ZERO) > 0
                    ? WalletTransactionDirection.DEBIT
                    : WalletTransactionDirection.CREDIT;
            saveTransaction(
                    wallet,
                    null,
                    null,
                    withdrawal,
                    WalletTransactionType.PENYESUAIAN_PENARIKAN,
                    direction,
                    diff.abs(),
                    before,
                    after,
                    "Penyesuaian nominal penarikan #" + withdrawal.getId()
            );
        }

        withdrawal.setAmount(newAmount);
        withdrawal.setMethodName(request.getMethodName().trim());
        withdrawal.setAccountNumber(request.getAccountNumber().trim());
        withdrawal.setAccountHolder(request.getAccountHolder().trim());
        withdrawal.setNote(request.getNote() != null ? request.getNote().trim() : null);

        return toWithdrawalResponse(withdrawalRepository.save(withdrawal));
    }

    @Override
    @Transactional
    public WithdrawalResponse cancelWithdrawal(Long userId, Long withdrawalId) {
        FreelancerProfile profile = getFreelancerProfile(userId);
        WalletWithdrawal withdrawal = findOwnedWithdrawal(profile, withdrawalId);

        if (withdrawal.getStatus() != WithdrawalStatus.DIAJUKAN) {
            throw new IllegalStateException(
                    "Hanya penarikan berstatus DIAJUKAN yang dapat dibatalkan. Status saat ini: " + withdrawal.getStatus()
            );
        }

        FreelancerWallet wallet = withdrawal.getWallet();
        BigDecimal before = wallet.getAvailableBalance();
        BigDecimal after = before.add(withdrawal.getAmount());
        wallet.setAvailableBalance(after);
        walletRepository.save(wallet);

        withdrawal.setStatus(WithdrawalStatus.DIBATALKAN);
        WalletWithdrawal saved = withdrawalRepository.save(withdrawal);

        saveTransaction(
                wallet,
                null,
                null,
                saved,
                WalletTransactionType.PENGEMBALIAN_PENARIKAN,
                WalletTransactionDirection.CREDIT,
                saved.getAmount(),
                before,
                after,
                "Pengembalian saldo dari pembatalan penarikan #" + saved.getId()
        );

        return toWithdrawalResponse(saved);
    }

    @Override
    @Transactional
    public void creditFromReleasedEscrow(EscrowTransaction escrow) {
        throw new UnsupportedOperationException(
                "Aturan nominal pencairan escrow ke dompet (dpAmount 50% vs totalAmount 100%) dan trigger pelepasan belum ditetapkan."
        );
    }

    private FreelancerProfile getFreelancerProfile(Long userId) {
        return freelancerProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new EntityNotFoundException("Profil freelancer tidak ditemukan"));
    }

    private FreelancerWallet getOrCreateWallet(FreelancerProfile profile) {
        return walletRepository.findByFreelancerProfileId(profile.getId())
                .orElseGet(() -> walletRepository.save(new FreelancerWallet(profile)));
    }

    private WalletWithdrawal findOwnedWithdrawal(FreelancerProfile profile, Long withdrawalId) {
        WalletWithdrawal withdrawal = withdrawalRepository.findById(withdrawalId)
                .orElseThrow(() -> new EntityNotFoundException("Pengajuan penarikan tidak ditemukan"));

        if (!withdrawal.getWallet().getFreelancerProfile().getId().equals(profile.getId())) {
            throw new AccessDeniedException("Anda tidak memiliki akses ke sumber daya ini");
        }
        return withdrawal;
    }

    private BigDecimal normalizeAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException("Nominal harus lebih dari 0");
        }
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    private void saveTransaction(
            FreelancerWallet wallet,
            EscrowTransaction escrow,
            Project project,
            WalletWithdrawal withdrawal,
            WalletTransactionType type,
            WalletTransactionDirection direction,
            BigDecimal amount,
            BigDecimal before,
            BigDecimal after,
            String description
    ) {
        WalletTransaction tx = new WalletTransaction();
        tx.setWallet(wallet);
        tx.setEscrow(escrow);
        tx.setProject(project);
        tx.setWithdrawal(withdrawal);
        tx.setType(type);
        tx.setDirection(direction);
        tx.setStatus(WalletTransactionStatus.BERHASIL);
        tx.setAmount(amount);
        tx.setBalanceBefore(before);
        tx.setBalanceAfter(after);
        tx.setDescription(description);
        transactionRepository.save(tx);
    }

    private WalletTransactionResponse toTransactionResponse(WalletTransaction tx) {
        Project project = tx.getProject();
        String packageTitle = null;
        String umkmName = null;
        if (project != null) {
            if (project.getServicePackage() != null) {
                packageTitle = project.getServicePackage().getTitle();
            }
            if (project.getUmkmProfile() != null) {
                umkmName = project.getUmkmProfile().getBusinessName();
            }
        }
        return new WalletTransactionResponse(
                tx.getId(),
                tx.getEscrow() != null ? tx.getEscrow().getId() : null,
                project != null ? project.getId() : null,
                tx.getWithdrawal() != null ? tx.getWithdrawal().getId() : null,
                packageTitle,
                umkmName,
                tx.getType(),
                tx.getDirection(),
                tx.getStatus(),
                tx.getAmount(),
                tx.getBalanceBefore(),
                tx.getBalanceAfter(),
                tx.getDescription(),
                tx.getCreatedAt()
        );
    }

    private WithdrawalResponse toWithdrawalResponse(WalletWithdrawal w) {
        return new WithdrawalResponse(
                w.getId(),
                w.getWallet().getId(),
                w.getAmount(),
                w.getMethodName(),
                w.getAccountNumber(),
                w.getAccountHolder(),
                w.getStatus(),
                w.getNote(),
                w.getCreatedAt(),
                w.getUpdatedAt()
        );
    }
}
