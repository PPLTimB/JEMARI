package com.jemari.admin.user.gateway;

import com.jemari.auth.dto.RegisterRequest;
import com.jemari.auth.service.AuthService;
import com.jemari.common.exception.ResourceNotFoundException;
import com.jemari.profile.FreelancerProfile;
import com.jemari.profile.FreelancerProfileRepository;
import com.jemari.profile.FreelancerProfileService;
import com.jemari.profile.dto.FreelancerProfileRequest;
import com.jemari.umkm.UmkmProfile;
import com.jemari.umkm.UmkmProfileRepository;
import com.jemari.user.Role;
import com.jemari.user.User;
import com.jemari.user.UserRepository;
import com.jemari.user.UserService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Adapter default {@link AdminUserAccountGateway} yang memanggil Service dan Repository
 * milik modul lain apa adanya tanpa memodifikasinya.
 */
@Component
public class DefaultAdminUserAccountGateway implements AdminUserAccountGateway {

    private final UserService userService;
    private final UserRepository userRepository;
    private final AuthService authService;
    private final UmkmProfileRepository umkmProfileRepository;
    private final FreelancerProfileRepository freelancerProfileRepository;
    private final FreelancerProfileService freelancerProfileService;
    private final PasswordEncoder passwordEncoder;

    public DefaultAdminUserAccountGateway(
            UserService userService,
            UserRepository userRepository,
            AuthService authService,
            UmkmProfileRepository umkmProfileRepository,
            FreelancerProfileRepository freelancerProfileRepository,
            FreelancerProfileService freelancerProfileService,
            PasswordEncoder passwordEncoder
    ) {
        this.userService = userService;
        this.userRepository = userRepository;
        this.authService = authService;
        this.umkmProfileRepository = umkmProfileRepository;
        this.freelancerProfileRepository = freelancerProfileRepository;
        this.freelancerProfileService = freelancerProfileService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public List<User> findAllUsers() {
        // Keterbatasan Opsi A: UserRepository belum memiliki method filter/Specification;
        // pemfilteran dan paginasi dilakukan di memori aplikasi oleh AdminUserService.
        return userRepository.findAll();
    }

    @Override
    public Map<Long, String> findAllUmkmNamesByUserId() {
        Map<Long, String> names = new HashMap<>();
        for (UmkmProfile profile : umkmProfileRepository.findAll()) {
            if (profile.getUser() != null && profile.getUser().getId() != null) {
                names.put(profile.getUser().getId(), profile.getBusinessName());
            }
        }
        return names;
    }

    @Override
    public Map<Long, String> findAllFreelancerNamesByUserId() {
        Map<Long, String> names = new HashMap<>();
        for (FreelancerProfile profile : freelancerProfileRepository.findAll()) {
            if (profile.getUser() != null && profile.getUser().getId() != null) {
                names.put(profile.getUser().getId(), profile.getFullName());
            }
        }
        return names;
    }

    @Override
    public User getUserById(Long userId) {
        return userService.getById(userId);
    }

    @Override
    public Optional<User> findUserByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    @Override
    public boolean existsByEmail(String email) {
        return userRepository.existsByEmail(email);
    }

    @Override
    public Optional<UmkmProfile> findUmkmProfileByUserId(Long userId) {
        return umkmProfileRepository.findByUserId(userId);
    }

    @Override
    public Optional<FreelancerProfile> findFreelancerProfileByUserId(Long userId) {
        return freelancerProfileRepository.findByUserId(userId);
    }

    @Override
    public User registerUmkm(RegisterRequest request) {
        // Menggunakan kembali AuthService.registerUmkm apa adanya.
        authService.registerUmkm(request);
        return userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new ResourceNotFoundException("User UMKM yang baru dibuat tidak ditemukan"));
    }

    @Override
    public User createFreelancer(String email, String rawPassword, FreelancerProfileRequest profileRequest) {
        // AuthService belum menyediakan registerFreelancer; User disimpan lewat UserRepository,
        // lalu profil dibuat melalui FreelancerProfileService.saveMyProfile yang sudah ada.
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setRole(Role.FREELANCER);
        user.setActive(true);
        User savedUser = userRepository.save(user);

        freelancerProfileService.saveMyProfile(savedUser.getId(), profileRequest);
        return savedUser;
    }

    @Override
    public void activate(Long userId) {
        userService.activate(userId);
    }

    @Override
    public void deactivate(Long userId) {
        userService.deactivate(userId);
    }

    @Override
    public void deleteAndFlush(User user) {
        userRepository.delete(user);
        userRepository.flush();
    }
}
