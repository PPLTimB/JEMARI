package com.jemari.application.repository;

import com.jemari.application.Shortlist;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ShortlistRepository extends JpaRepository<Shortlist, Long> {

    List<Shortlist> findByUmkmProfile_Id(Long umkmProfileId);

    Optional<Shortlist> findByIdAndUmkmProfile_Id(
        Long id,
        Long umkmProfileId
    );

    boolean existsByApplication_Id(Long applicationId);
}
