package com.jemari.wallet;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FreelancerWalletRepository extends JpaRepository<FreelancerWallet, Long> {
    Optional<FreelancerWallet> findByFreelancerProfileId(Long freelancerProfileId);
}
