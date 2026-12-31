package com.jemari.review.gateway;

import java.util.Optional;

/**
 * Gateway internal modul ulasan untuk membaca data proyek dari modul proyek.
 */
public interface ProjectGateway {

    Optional<ProjectSnapshot> getProject(Long projectId);

    /**
     * Ringkasan data proyek yang dibutuhkan untuk validasi kepemilikan, status selesai, dan identitas freelancer.
     */
    record ProjectSnapshot(
            Long projectId,
            Long umkmUserId,
            Long freelancerUserId,
            boolean completed
    ) {
    }
}
