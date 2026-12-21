package com.jemari.escrow;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EscrowRepository extends JpaRepository<EscrowTransaction, Long> {

    Optional<EscrowTransaction> findByProjectId(Long projectId);

    List<EscrowTransaction> findByProject_UmkmProfile_Id(Long umkmProfileId);
}
