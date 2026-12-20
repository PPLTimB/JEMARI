package com.jemari.admin.user.gateway;

import com.jemari.auth.dto.RegisterRequest;
import com.jemari.profile.FreelancerProfile;
import com.jemari.profile.dto.FreelancerProfileRequest;
import com.jemari.umkm.UmkmProfile;
import com.jemari.user.User;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Gerbang integrasi ke modul {@code auth}, {@code user}, {@code umkm}, dan {@code profile}.
 * Tidak membuat entity atau repository baru untuk tabel {@code users}.
 */
public interface AdminUserAccountGateway {

    List<User> findAllUsers();

    Map<Long, String> findAllUmkmNamesByUserId();

    Map<Long, String> findAllFreelancerNamesByUserId();

    User getUserById(Long userId);

    Optional<User> findUserByEmail(String email);

    boolean existsByEmail(String email);

    Optional<UmkmProfile> findUmkmProfileByUserId(Long userId);

    Optional<FreelancerProfile> findFreelancerProfileByUserId(Long userId);

    User registerUmkm(RegisterRequest request);

    User createFreelancer(String email, String rawPassword, FreelancerProfileRequest profileRequest);

    void activate(Long userId);

    void deactivate(Long userId);

    void deleteAndFlush(User user);
}
