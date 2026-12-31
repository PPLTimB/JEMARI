package com.jemari.project;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProjectProgressNoteRepository extends JpaRepository<ProjectProgressNote, Long> {

    List<ProjectProgressNote> findByProjectIdOrderByCreatedAtDescIdDesc(Long projectId);

    Optional<ProjectProgressNote> findByIdAndProjectId(Long id, Long projectId);

    long countByProjectId(Long projectId);

    Optional<ProjectProgressNote> findFirstByProjectIdOrderByCreatedAtDescIdDesc(Long projectId);
}
