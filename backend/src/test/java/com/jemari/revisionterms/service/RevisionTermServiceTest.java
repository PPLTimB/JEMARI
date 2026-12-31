package com.jemari.revisionterms.service;

import com.jemari.common.exception.AppException;
import com.jemari.revisionterms.entity.RevisionTerm;
import com.jemari.revisionterms.repository.RevisionTermRepository;
import com.jemari.servicepackage.entity.ServicePackage;
import com.jemari.servicepackage.repository.ServicePackageRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RevisionTermServiceTest {

    @Mock
    private RevisionTermRepository revisionTermRepository;

    @Mock
    private ServicePackageRepository servicePackageRepository;

    @InjectMocks
    private RevisionTermService revisionTermService;

    private final Long freelancerId = 10L;
    private final Long otherFreelancerId = 99L;
    private final Long packageId = 100L;
    private final Long termId = 500L;

    private ServicePackage createPackage(Long id, Long ownerId) {
        ServicePackage pkg = new ServicePackage(
                ownerId,
                "Website Basic",
                "Website",
                "Paket pembuatan website",
                new BigDecimal("500000")
        );
        pkg.setId(id);
        return pkg;
    }

    private RevisionTerm createTerm() {
        RevisionTerm term = new RevisionTerm(packageId, 3, 7);
        term.setId(termId);
        return term;
    }

    @Test
    void createTerm_Success() {
        ServicePackage pkg = createPackage(packageId, freelancerId);

        when(servicePackageRepository.findByIdAndIsActiveTrue(packageId))
                .thenReturn(Optional.of(pkg));

        when(revisionTermRepository.findByServicePackageId(packageId))
                .thenReturn(Optional.empty());

        when(revisionTermRepository.save(any(RevisionTerm.class)))
                .thenAnswer(invocation -> {
                    RevisionTerm term = invocation.getArgument(0);
                    term.setId(termId);
                    return term;
                });

        RevisionTerm result = revisionTermService.createTerm(
                freelancerId, packageId, 3, 7
        );

        assertNotNull(result);
        assertEquals(termId, result.getId());
        assertEquals(packageId, result.getServicePackageId());
        assertEquals(3, result.getRevisionQuota());
        assertEquals(7, result.getRevisionDeadlineDays());

        verify(revisionTermRepository).save(any(RevisionTerm.class));
    }

    @Test
    void createTerm_Duplicate_ThrowsConflict() {
        ServicePackage pkg = createPackage(packageId, freelancerId);

        when(servicePackageRepository.findByIdAndIsActiveTrue(packageId))
                .thenReturn(Optional.of(pkg));

        when(revisionTermRepository.findByServicePackageId(packageId))
                .thenReturn(Optional.of(createTerm()));

        AppException ex = assertThrows(
                AppException.class,
                () -> revisionTermService.createTerm(
                        freelancerId, packageId, 3, 7
                )
        );

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());

        verify(revisionTermRepository, never()).save(any());
    }

    @Test
    void createTerm_NotOwner_ThrowsForbidden() {
        ServicePackage pkg = createPackage(packageId, otherFreelancerId);

        when(servicePackageRepository.findByIdAndIsActiveTrue(packageId))
                .thenReturn(Optional.of(pkg));

        AppException ex = assertThrows(
                AppException.class,
                () -> revisionTermService.createTerm(
                        freelancerId, packageId, 3, 7
                )
        );

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());

        verifyNoInteractions(revisionTermRepository);
    }

    @Test
    void createTerm_InvalidQuota_ThrowsBadRequest() {
        AppException ex = assertThrows(
                AppException.class,
                () -> revisionTermService.createTerm(
                        freelancerId, packageId, -1, 7
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        verifyNoInteractions(servicePackageRepository, revisionTermRepository);
    }

    @Test
    void createTerm_InvalidDeadline_ThrowsBadRequest() {
        AppException ex = assertThrows(
                AppException.class,
                () -> revisionTermService.createTerm(
                        freelancerId, packageId, 3, 0
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        verifyNoInteractions(servicePackageRepository, revisionTermRepository);
    }

    @Test
    void getMyTerms_Success() {
        ServicePackage pkg1 = createPackage(100L, freelancerId);
        ServicePackage pkg2 = createPackage(200L, freelancerId);

        RevisionTerm term = createTerm();

        when(servicePackageRepository.findByFreelancerIdAndIsActiveTrue(freelancerId))
                .thenReturn(List.of(pkg1, pkg2));

        when(revisionTermRepository.findByServicePackageId(100L))
                .thenReturn(Optional.of(term));

        when(revisionTermRepository.findByServicePackageId(200L))
                .thenReturn(Optional.empty());

        List<RevisionTerm> result =
                revisionTermService.getMyTerms(freelancerId);

        assertEquals(1, result.size());
        assertEquals(termId, result.getFirst().getId());
    }

    @Test
    void updateTerm_Success() {
        RevisionTerm term = createTerm();
        ServicePackage pkg = createPackage(packageId, freelancerId);

        when(revisionTermRepository.findById(termId))
                .thenReturn(Optional.of(term));

        when(servicePackageRepository.findByIdAndIsActiveTrue(packageId))
                .thenReturn(Optional.of(pkg));

        when(revisionTermRepository.save(term)).thenReturn(term);

        RevisionTerm result = revisionTermService.updateTerm(
                termId, freelancerId, 5, 14
        );

        assertEquals(5, result.getRevisionQuota());
        assertEquals(14, result.getRevisionDeadlineDays());

        verify(revisionTermRepository).save(term);
    }

    @Test
    void updateTerm_NotOwner_ThrowsForbidden() {
        RevisionTerm term = createTerm();
        ServicePackage pkg = createPackage(packageId, otherFreelancerId);

        when(revisionTermRepository.findById(termId))
                .thenReturn(Optional.of(term));

        when(servicePackageRepository.findByIdAndIsActiveTrue(packageId))
                .thenReturn(Optional.of(pkg));

        AppException ex = assertThrows(
                AppException.class,
                () -> revisionTermService.updateTerm(
                        termId, freelancerId, 5, 14
                )
        );

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());

        verify(revisionTermRepository, never()).save(any());
    }

    @Test
    void deleteTerm_Success() {
        RevisionTerm term = createTerm();
        ServicePackage pkg = createPackage(packageId, freelancerId);

        when(revisionTermRepository.findById(termId))
                .thenReturn(Optional.of(term));

        when(servicePackageRepository.findById(packageId))
                .thenReturn(Optional.of(pkg));

        revisionTermService.deleteTerm(termId, freelancerId);

        verify(revisionTermRepository).delete(term);
    }

    @Test
    void deleteTerm_NotOwner_ThrowsForbidden() {
        RevisionTerm term = createTerm();
        ServicePackage pkg = createPackage(packageId, otherFreelancerId);

        when(revisionTermRepository.findById(termId))
                .thenReturn(Optional.of(term));

        when(servicePackageRepository.findById(packageId))
                .thenReturn(Optional.of(pkg));

        AppException ex = assertThrows(
                AppException.class,
                () -> revisionTermService.deleteTerm(termId, freelancerId)
        );

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());

        verify(revisionTermRepository, never()).delete(any());
    }
}