package com.jemari.review.gateway;

import com.jemari.profile.FreelancerProfileService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Adapter {@link FreelancerProfileGateway} yang memanggil {@link FreelancerProfileService}.
 */
@Component("pbi16FreelancerProfileGateway")
public class DefaultFreelancerProfileGateway implements FreelancerProfileGateway {

    private final FreelancerProfileService freelancerProfileService;

    public DefaultFreelancerProfileGateway(FreelancerProfileService freelancerProfileService) {
        this.freelancerProfileService = freelancerProfileService;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<FreelancerProfileSnapshot> findByUserId(Long freelancerUserId) {
        if (freelancerUserId == null) {
            return Optional.empty();
        }
        return freelancerProfileService.findProfileEntityByUserId(freelancerUserId)
                .map(profile -> new FreelancerProfileSnapshot(
                        profile.getId(),
                        freelancerUserId,
                        profile.getFullName()
                ));
    }
}
