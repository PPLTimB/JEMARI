package com.jemari.project;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    List<Project> findByUmkmProfileId(Long umkmProfileId);

    List<Project> findByServicePackageFreelancerId(Long freelancerId);

    @Query("""
            SELECT p FROM Project p
            LEFT JOIN FETCH p.servicePackage
            LEFT JOIN FETCH p.application a
            LEFT JOIN FETCH a.serviceRequest
            WHERE p.umkmProfile.id = :umkmProfileId
            ORDER BY p.updatedAt DESC
            """)
    List<Project> findByUmkmProfileIdWithDetailsOrderByUpdatedAtDesc(@Param("umkmProfileId") Long umkmProfileId);
}