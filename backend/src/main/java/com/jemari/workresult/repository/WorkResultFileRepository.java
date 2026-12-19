
package com.jemari.workresult.repository;

import com.jemari.workresult.entity.WorkResultFile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WorkResultFileRepository
        extends JpaRepository<WorkResultFile, Long> {

    List<WorkResultFile> findByProjectIdOrderByUploadedAtDesc(Long projectId);

    Optional<WorkResultFile> findByIdAndProjectId(Long id, Long projectId);
}
