package com.jemari.review.gateway;

import java.util.Optional;

/**
 * Gateway internal modul ulasan untuk mengambil ID profil freelancer dari modul profil.
 */
public interface FreelancerProfileGateway {

    Optional<FreelancerProfileSnapshot> findByUserId(Long freelancerUserId);

    record FreelancerProfileSnapshot(
            Long freelancerProfileId,
            Long freelancerUserId,
            String fullName
    ) {
    }
}
