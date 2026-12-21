package com.jemari.project;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    List<Project> findByUmkmProfileId(Long umkmProfileId);

    List<Project> findByServicePackageFreelancerId(Long freelancerId);
}