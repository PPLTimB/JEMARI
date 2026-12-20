package com.jemari.admin.user.gateway;

import com.jemari.user.User;

/**
 * Gerbang pengecekan relasi akun terhadap modul proyek ({@code ProjectService})
 * dan permintaan revisi ({@code RevisionRequestRepository}).
 */
public interface AdminUserRelationGateway {

    ProjectCounts countProjects(User user);

    boolean hasRevisionRequests(Long userId);

    /**
     * Ringkasan jumlah proyek terkait suatu akun pengguna.
     *
     * @param totalProjects  seluruh proyek (semua status)
     * @param activeProjects proyek yang sedang berjalan (selain SELESAI dan DIBATALKAN)
     */
    record ProjectCounts(long totalProjects, long activeProjects) {
    }
}
