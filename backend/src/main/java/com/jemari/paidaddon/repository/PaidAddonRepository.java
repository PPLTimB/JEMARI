
package com.jemari.paidaddon.repository;

import com.jemari.paidaddon.entity.PaidAddon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaidAddonRepository extends JpaRepository<PaidAddon, Long> {

    List<PaidAddon> findByServicePackageId(Long servicePackageId);

    List<PaidAddon> findByServicePackageIdAndIsActiveTrue(Long servicePackageId);

    Optional<PaidAddon> findByIdAndIsActiveTrue(Long id);

}
