package com.jemari.project;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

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
    List<Project> findByUmkmProfileIdWithDetailsOrderByUpdatedAtDesc(
            @Param("umkmProfileId") Long umkmProfileId);

    @Query("""
            SELECT DISTINCT p FROM Project p
            LEFT JOIN FETCH p.umkmProfile up
            LEFT JOIN FETCH up.user upu
            LEFT JOIN FETCH p.servicePackage sp
            LEFT JOIN FETCH p.application app
            LEFT JOIN FETCH app.freelancerProfile fp
            LEFT JOIN FETCH fp.user fpu
            WHERE sp.freelancerId = :freelancerUserId
               OR fpu.id = :freelancerUserId
            ORDER BY p.createdAt DESC, p.id DESC
            """)
    List<Project> findAssignedToFreelancerUserId(@Param("freelancerUserId") Long freelancerUserId);

    @Query("""
            SELECT DISTINCT p FROM Project p
            LEFT JOIN FETCH p.umkmProfile up
            LEFT JOIN FETCH up.user upu
            LEFT JOIN FETCH p.servicePackage sp
            LEFT JOIN FETCH p.application app
            LEFT JOIN FETCH app.freelancerProfile fp
            LEFT JOIN FETCH fp.user fpu
            WHERE up.id = :umkmProfileId
            ORDER BY p.createdAt DESC, p.id DESC
            """)
    List<Project> findByUmkmProfileIdWithDetails(@Param("umkmProfileId") Long umkmProfileId);

    @Query("""
            SELECT p FROM Project p
            LEFT JOIN FETCH p.umkmProfile up
            LEFT JOIN FETCH up.user upu
            LEFT JOIN FETCH p.servicePackage sp
            LEFT JOIN FETCH p.application app
            LEFT JOIN FETCH app.freelancerProfile fp
            LEFT JOIN FETCH fp.user fpu
            WHERE p.id = :projectId
            """)
    Optional<Project> findByIdWithParticipants(@Param("projectId") Long projectId);
}