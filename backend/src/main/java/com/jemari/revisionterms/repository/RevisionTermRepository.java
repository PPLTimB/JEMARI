package com.jemari.revisionterms.repository;

import com.jemari.revisionterms.entity.RevisionTerm;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RevisionTermRepository
        extends JpaRepository<RevisionTerm, Long> {

    Optional<RevisionTerm> findByServicePackageId(Long servicePackageId);
}