
package com.jemari.paidaddon.service;

import com.jemari.paidaddon.dto.PaidAddonRequest;
import com.jemari.paidaddon.dto.PaidAddonResponse;
import com.jemari.paidaddon.entity.PaidAddon;
import com.jemari.paidaddon.repository.PaidAddonRepository;
import com.jemari.servicepackage.entity.ServicePackage;
import com.jemari.servicepackage.repository.ServicePackageRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class PaidAddonService {

    private final PaidAddonRepository paidAddonRepository;
    private final ServicePackageRepository servicePackageRepository;

    public PaidAddonService(
            PaidAddonRepository paidAddonRepository,
            ServicePackageRepository servicePackageRepository) {
        this.paidAddonRepository = paidAddonRepository;
        this.servicePackageRepository = servicePackageRepository;
    }

    @Transactional
    public PaidAddonResponse createAddon(Long freelancerId, PaidAddonRequest request) {

        ServicePackage servicePackage = servicePackageRepository
                .findByIdAndIsActiveTrue(request.getServicePackageId())
                .orElseThrow(() -> new RuntimeException("Paket jasa tidak ditemukan"));

        if (!servicePackage.getFreelancerId().equals(freelancerId)) {
            throw new RuntimeException("Anda tidak memiliki akses ke paket jasa ini");
        }

        PaidAddon addon = new PaidAddon(
                request.getServicePackageId(),
                request.getName(),
                request.getDescription(),
                request.getPrice()
        );

        return PaidAddonResponse.fromEntity(paidAddonRepository.save(addon));
    }

    @Transactional(readOnly = true)
    public List<PaidAddonResponse> getMyAddons(Long freelancerId) {
        return servicePackageRepository.findByFreelancerIdAndIsActiveTrue(freelancerId)
                .stream()
                .flatMap(pkg -> paidAddonRepository
                        .findByServicePackageId(pkg.getId()).stream())
                .map(PaidAddonResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<PaidAddonResponse> getActiveAddonsByPackage(Long packageId) {

        servicePackageRepository.findByIdAndIsActiveTrue(packageId)
                .orElseThrow(() -> new RuntimeException("Paket jasa tidak ditemukan"));

        return paidAddonRepository
                .findByServicePackageIdAndIsActiveTrue(packageId)
                .stream()
                .map(PaidAddonResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional
    public PaidAddonResponse updateAddon(
            Long addonId, Long freelancerId, PaidAddonRequest request) {

        PaidAddon addon = paidAddonRepository.findByIdAndIsActiveTrue(addonId)
                .orElseThrow(() -> new RuntimeException("Paid Add-on tidak ditemukan"));

        ServicePackage servicePackage = servicePackageRepository
                .findByIdAndIsActiveTrue(addon.getServicePackageId())
                .orElseThrow(() -> new RuntimeException("Paket jasa tidak ditemukan"));

        if (!servicePackage.getFreelancerId().equals(freelancerId)) {
            throw new RuntimeException("Anda tidak memiliki akses untuk mengubah add-on ini");
        }

        if (!addon.getServicePackageId().equals(request.getServicePackageId())) {
            ServicePackage targetPackage = servicePackageRepository
                    .findByIdAndIsActiveTrue(request.getServicePackageId())
                    .orElseThrow(() -> new RuntimeException("Paket jasa tujuan tidak ditemukan"));

            if (!targetPackage.getFreelancerId().equals(freelancerId)) {
                throw new RuntimeException("Anda tidak memiliki akses ke paket jasa tujuan");
            }

            addon.setServicePackageId(request.getServicePackageId());
        }

        addon.setName(request.getName());
        addon.setDescription(request.getDescription());
        addon.setPrice(request.getPrice());

        return PaidAddonResponse.fromEntity(paidAddonRepository.save(addon));
    }

    @Transactional
    public PaidAddonResponse toggleAddon(Long addonId, Long freelancerId) {

        PaidAddon addon = paidAddonRepository.findById(addonId)
                .orElseThrow(() -> new RuntimeException("Paid Add-on tidak ditemukan"));

        ServicePackage servicePackage = servicePackageRepository
                .findById(addon.getServicePackageId())
                .orElseThrow(() -> new RuntimeException("Paket jasa tidak ditemukan"));

        if (!servicePackage.getFreelancerId().equals(freelancerId)) {
            throw new RuntimeException("Anda tidak memiliki akses untuk mengubah add-on ini");
        }

        addon.setIsActive(!addon.getIsActive());

        return PaidAddonResponse.fromEntity(paidAddonRepository.save(addon));
    }

    @Transactional
    public void deleteAddon(Long addonId, Long freelancerId) {

        PaidAddon addon = paidAddonRepository.findById(addonId)
                .orElseThrow(() -> new RuntimeException("Paid Add-on tidak ditemukan"));

        ServicePackage servicePackage = servicePackageRepository
                .findById(addon.getServicePackageId())
                .orElseThrow(() -> new RuntimeException("Paket jasa tidak ditemukan"));

        if (!servicePackage.getFreelancerId().equals(freelancerId)) {
            throw new RuntimeException("Anda tidak memiliki akses untuk menghapus add-on ini");
        }

        paidAddonRepository.delete(addon);
    }
}
