package com.jemari.revisionterms.service;

import com.jemari.common.exception.AppException;
import com.jemari.common.exception.ResourceNotFoundException;
import com.jemari.revisionterms.entity.RevisionTerm;
import com.jemari.revisionterms.repository.RevisionTermRepository;
import com.jemari.servicepackage.entity.ServicePackage;
import com.jemari.servicepackage.repository.ServicePackageRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class RevisionTermService {

    private final RevisionTermRepository revisionTermRepository;
    private final ServicePackageRepository servicePackageRepository;

    public RevisionTermService(
            RevisionTermRepository revisionTermRepository,
            ServicePackageRepository servicePackageRepository) {

        this.revisionTermRepository = revisionTermRepository;
        this.servicePackageRepository = servicePackageRepository;
    }

    // CREATE
    @Transactional
    public RevisionTerm createTerm(
            Long freelancerId,
            Long servicePackageId,
            Integer revisionQuota,
            Integer revisionDeadlineDays) {

        validateTermValues(revisionQuota, revisionDeadlineDays);

        ServicePackage servicePackage =
                getOwnedActivePackage(servicePackageId, freelancerId);

        Optional<RevisionTerm> existing =
                revisionTermRepository.findByServicePackageId(servicePackageId);

        if (existing.isPresent()) {
            throw new AppException(
                    "Ketentuan revisi untuk paket ini sudah tersedia",
                    HttpStatus.CONFLICT
            );
        }

        RevisionTerm term = new RevisionTerm(
                servicePackage.getId(),
                revisionQuota,
                revisionDeadlineDays
        );

        return revisionTermRepository.save(term);
    }

    // READ
    @Transactional(readOnly = true)
    public List<RevisionTerm> getMyTerms(Long freelancerId) {

        List<ServicePackage> packages =
                servicePackageRepository.findByFreelancerIdAndIsActiveTrue(freelancerId);

        return packages.stream()
                .map(pkg -> revisionTermRepository.findByServicePackageId(pkg.getId()))
                .flatMap(Optional::stream)
                .toList();
    }

    // UPDATE
    @Transactional
    public RevisionTerm updateTerm(
            Long termId,
            Long freelancerId,
            Integer revisionQuota,
            Integer revisionDeadlineDays) {

        validateTermValues(revisionQuota, revisionDeadlineDays);

        RevisionTerm term = revisionTermRepository.findById(termId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Ketentuan revisi tidak ditemukan"));

        getOwnedActivePackage(term.getServicePackageId(), freelancerId);

        term.setRevisionQuota(revisionQuota);
        term.setRevisionDeadlineDays(revisionDeadlineDays);

        return revisionTermRepository.save(term);
    }

    // DELETE
    @Transactional
    public void deleteTerm(Long termId, Long freelancerId) {

        RevisionTerm term = revisionTermRepository.findById(termId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Ketentuan revisi tidak ditemukan"));

        ServicePackage servicePackage =
                servicePackageRepository.findById(term.getServicePackageId())
                        .orElseThrow(() ->
                                new ResourceNotFoundException("Paket jasa tidak ditemukan"));

        if (!servicePackage.getFreelancerId().equals(freelancerId)) {
            throw new AppException(
                    "Anda tidak memiliki akses untuk menghapus ketentuan ini",
                    HttpStatus.FORBIDDEN
            );
        }

        revisionTermRepository.delete(term);
    }

    // VALIDASI KEPEMILIKAN PAKET
    private ServicePackage getOwnedActivePackage(
            Long servicePackageId,
            Long freelancerId) {

        ServicePackage servicePackage =
                servicePackageRepository.findByIdAndIsActiveTrue(servicePackageId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException("Paket jasa tidak ditemukan"));

        if (!servicePackage.getFreelancerId().equals(freelancerId)) {
            throw new AppException(
                    "Anda tidak memiliki akses terhadap paket jasa ini",
                    HttpStatus.FORBIDDEN
            );
        }

        return servicePackage;
    }

    // VALIDASI INPUT
    private void validateTermValues(
            Integer revisionQuota,
            Integer revisionDeadlineDays) {

        if (revisionQuota == null || revisionQuota < 0) {
            throw new AppException(
                    "Kuota revisi minimal 0",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (revisionDeadlineDays == null || revisionDeadlineDays < 1) {
            throw new AppException(
                    "Batas waktu revisi minimal 1 hari",
                    HttpStatus.BAD_REQUEST
            );
        }
    }
}