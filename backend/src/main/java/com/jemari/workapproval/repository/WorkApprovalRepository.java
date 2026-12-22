package com.jemari.workapproval.repository;

import com.jemari.workapproval.entity.WorkApproval;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Repository untuk entity WorkApproval.
 * UNIQUE constraint pada projectIdPastikan setiap proyek hanya punya satu record persetujuan.
 * @see com.jemari.workapproval.entity.WorkApproval
 */
@Repository
public interface WorkApprovalRepository extends JpaRepository<WorkApproval, Long> {

    /**
     * Cari work approval berdasarkan projectId.
     * Karena projectId UNIQUE, akan selalu mengembalikan satu hasil atau null.
     */
    @Query("SELECT wa FROM WorkApproval wa WHERE wa.projectId = :projectId")
    Optional<WorkApproval> findByProjectId(@Param("projectId") Long projectId);

    /**
     * Cek apakah sudah ada work approval untuk projectId tertentu.
     */
    boolean existsByProjectId(Long projectId);

    List<WorkApproval> findByProjectIdIn(Collection<Long> projectIds);
}