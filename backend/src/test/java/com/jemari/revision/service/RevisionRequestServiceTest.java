package com.jemari.revision.service;

import com.jemari.common.exception.AppException;
import com.jemari.common.exception.ResourceNotFoundException;
import com.jemari.revision.dto.CreateRevisionRequest;
import com.jemari.revision.dto.RevisionRequestResponse;
import com.jemari.revision.dto.RevisionStatusResponse;
import com.jemari.revision.dto.UpdateRevisionRequest;
import com.jemari.revision.entity.RevisionRequest;
import com.jemari.revision.entity.RevisionRequestStatus;
import com.jemari.revision.gateway.NotificationGateway;
import com.jemari.revision.gateway.OrderGateway;
import com.jemari.revision.gateway.OrderGateway.OrderSnapshot;
import com.jemari.revision.gateway.RevisionQuotaGateway;
import com.jemari.revision.repository.RevisionRequestRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RevisionRequestServiceTest {

    @Mock
    private RevisionRequestRepository revisionRequestRepository;

    @Mock
    private OrderGateway orderGateway;

    @Mock
    private RevisionQuotaGateway revisionQuotaGateway;

    @Mock
    private NotificationGateway notificationGateway;

    @InjectMocks
    private RevisionRequestService revisionRequestService;

    private final Long orderId = 100L;
    private final Long umkmUserId = 10L;
    private final Long otherUmkmUserId = 99L;
    private final Long freelancerUserId = 20L;
    private final Long revisionId = 500L;

    @Nested
    @DisplayName("Pengujian getRevisionStatus")
    class GetRevisionStatusTests {

        @Test
        @DisplayName("Dapat mengajukan revisi jika status menunggu persetujuan dan kuota masih tersisa")
        void getRevisionStatus_CanRequestTrue() {
            OrderSnapshot order = new OrderSnapshot(orderId, umkmUserId, freelancerUserId, "MENUNGGU_PERSETUJUAN");
            when(orderGateway.getOrder(orderId)).thenReturn(Optional.of(order));
            when(orderGateway.isAwaitingApproval("MENUNGGU_PERSETUJUAN")).thenReturn(true);
            when(revisionQuotaGateway.getRemainingQuota(orderId)).thenReturn(2);

            RevisionStatusResponse response = revisionRequestService.getRevisionStatus(orderId, umkmUserId);

            assertTrue(response.canRequest());
            assertEquals(2, response.remainingQuota());
            assertEquals("MENUNGGU_PERSETUJUAN", response.orderStatus());
            assertNull(response.reason());
        }

        @Test
        @DisplayName("Tidak dapat mengajukan revisi jika kuota habis (tombol dinonaktifkan)")
        void getRevisionStatus_QuotaExhausted_CanRequestFalse() {
            OrderSnapshot order = new OrderSnapshot(orderId, umkmUserId, freelancerUserId, "MENUNGGU_PERSETUJUAN");
            when(orderGateway.getOrder(orderId)).thenReturn(Optional.of(order));
            when(orderGateway.isAwaitingApproval("MENUNGGU_PERSETUJUAN")).thenReturn(true);
            when(revisionQuotaGateway.getRemainingQuota(orderId)).thenReturn(0);

            RevisionStatusResponse response = revisionRequestService.getRevisionStatus(orderId, umkmUserId);

            assertFalse(response.canRequest());
            assertEquals(0, response.remainingQuota());
            assertNotNull(response.reason());
        }

        @Test
        @DisplayName("Tidak dapat mengajukan revisi jika hasil kerja belum dikirim")
        void getRevisionStatus_NotAwaitingApproval_CanRequestFalse() {
            OrderSnapshot order = new OrderSnapshot(orderId, umkmUserId, freelancerUserId, "SEDANG_DIKERJAKAN");
            when(orderGateway.getOrder(orderId)).thenReturn(Optional.of(order));
            when(orderGateway.isAwaitingApproval("SEDANG_DIKERJAKAN")).thenReturn(false);
            when(revisionQuotaGateway.getRemainingQuota(orderId)).thenReturn(2);

            RevisionStatusResponse response = revisionRequestService.getRevisionStatus(orderId, umkmUserId);

            assertFalse(response.canRequest());
            assertEquals(2, response.remainingQuota());
            assertNotNull(response.reason());
        }
    }

    @Nested
    @DisplayName("Pengujian createRevision (UC-14)")
    class CreateRevisionTests {

        @Test
        @DisplayName("Berhasil mengajukan revisi: simpan, kurangi kuota, ubah status pesanan, dan kirim notifikasi")
        void createRevision_Success() {
            OrderSnapshot order = new OrderSnapshot(orderId, umkmUserId, freelancerUserId, "MENUNGGU_PERSETUJUAN");
            when(orderGateway.getOrder(orderId)).thenReturn(Optional.of(order));
            when(orderGateway.isAwaitingApproval("MENUNGGU_PERSETUJUAN")).thenReturn(true);
            when(revisionQuotaGateway.getRemainingQuota(orderId)).thenReturn(2);

            when(revisionRequestRepository.save(any(RevisionRequest.class))).thenAnswer(invocation -> {
                RevisionRequest entity = invocation.getArgument(0);
                entity.setId(revisionId);
                return entity;
            });

            RevisionRequestResponse response = revisionRequestService.createRevision(
                    orderId,
                    umkmUserId,
                    new CreateRevisionRequest("  Tolong perbaiki warna logo agar lebih kontras  ")
            );

            assertNotNull(response);
            assertEquals(revisionId, response.id());
            assertEquals(orderId, response.orderId());
            assertEquals(umkmUserId, response.requesterUserId());
            assertEquals("Tolong perbaiki warna logo agar lebih kontras", response.notes());
            assertEquals(RevisionRequestStatus.SUBMITTED, response.status());

            InOrder ordered = inOrder(revisionRequestRepository, revisionQuotaGateway, orderGateway, notificationGateway);
            ordered.verify(revisionRequestRepository).save(any(RevisionRequest.class));
            ordered.verify(revisionQuotaGateway).consumeQuota(orderId);
            ordered.verify(orderGateway).markOrderInRevision(orderId);
            ordered.verify(notificationGateway).notifyRevisionSubmitted(freelancerUserId, orderId, revisionId);
        }

        @Test
        @DisplayName("Gagal jika pesanan tidak ditemukan (404)")
        void createRevision_OrderNotFound_ThrowsNotFound() {
            when(orderGateway.getOrder(orderId)).thenReturn(Optional.empty());

            ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                    () -> revisionRequestService.createRevision(orderId, umkmUserId, new CreateRevisionRequest("Perbaiki ukuran font")));

            assertTrue(ex.getMessage().contains("tidak ditemukan"));
            verifyNoInteractions(revisionRequestRepository, revisionQuotaGateway, notificationGateway);
        }

        @Test
        @DisplayName("Gagal jika pesanan bukan milik UMKM yang login (403)")
        void createRevision_OrderNotOwnedByUmkm_ThrowsForbidden() {
            OrderSnapshot order = new OrderSnapshot(orderId, otherUmkmUserId, freelancerUserId, "MENUNGGU_PERSETUJUAN");
            when(orderGateway.getOrder(orderId)).thenReturn(Optional.of(order));

            AppException ex = assertThrows(AppException.class,
                    () -> revisionRequestService.createRevision(orderId, umkmUserId, new CreateRevisionRequest("Perbaiki warna")));

            assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
            verifyNoInteractions(revisionRequestRepository, revisionQuotaGateway, notificationGateway);
        }

        @Test
        @DisplayName("Gagal jika hasil kerja belum dikirim (status pesanan bukan menunggu persetujuan)")
        void createRevision_ResultNotSubmittedYet_ThrowsBadRequest() {
            OrderSnapshot order = new OrderSnapshot(orderId, umkmUserId, freelancerUserId, "SEDANG_DIKERJAKAN");
            when(orderGateway.getOrder(orderId)).thenReturn(Optional.of(order));
            when(orderGateway.isAwaitingApproval("SEDANG_DIKERJAKAN")).thenReturn(false);

            AppException ex = assertThrows(AppException.class,
                    () -> revisionRequestService.createRevision(orderId, umkmUserId, new CreateRevisionRequest("Perbaiki layout")));

            assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
            assertNotNull(ex.getErrors());
            assertEquals("status", ex.getErrors().getFirst().getField());
            verify(revisionRequestRepository, never()).save(any());
            verifyNoInteractions(revisionQuotaGateway, notificationGateway);
        }

        @Test
        @DisplayName("Gagal jika kuota revisi sudah habis")
        void createRevision_QuotaExhausted_ThrowsBadRequest() {
            OrderSnapshot order = new OrderSnapshot(orderId, umkmUserId, freelancerUserId, "MENUNGGU_PERSETUJUAN");
            when(orderGateway.getOrder(orderId)).thenReturn(Optional.of(order));
            when(orderGateway.isAwaitingApproval("MENUNGGU_PERSETUJUAN")).thenReturn(true);
            when(revisionQuotaGateway.getRemainingQuota(orderId)).thenReturn(0);

            AppException ex = assertThrows(AppException.class,
                    () -> revisionRequestService.createRevision(orderId, umkmUserId, new CreateRevisionRequest("Perbaiki layout")));

            assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
            assertNotNull(ex.getErrors());
            assertEquals("quota", ex.getErrors().getFirst().getField());
            verify(revisionRequestRepository, never()).save(any());
            verify(revisionQuotaGateway, never()).consumeQuota(any());
            verify(orderGateway, never()).markOrderInRevision(any());
            verifyNoInteractions(notificationGateway);
        }

        @Test
        @DisplayName("Gagal jika catatan revisi kosong atau hanya spasi")
        void createRevision_BlankNotes_ThrowsBadRequestWithFieldError() {
            OrderSnapshot order = new OrderSnapshot(orderId, umkmUserId, freelancerUserId, "MENUNGGU_PERSETUJUAN");
            when(orderGateway.getOrder(orderId)).thenReturn(Optional.of(order));
            when(orderGateway.isAwaitingApproval("MENUNGGU_PERSETUJUAN")).thenReturn(true);
            when(revisionQuotaGateway.getRemainingQuota(orderId)).thenReturn(1);

            AppException ex = assertThrows(AppException.class,
                    () -> revisionRequestService.createRevision(orderId, umkmUserId, new CreateRevisionRequest("   ")));

            assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
            assertNotNull(ex.getErrors());
            assertEquals("notes", ex.getErrors().getFirst().getField());
            verify(revisionRequestRepository, never()).save(any());
            verify(revisionQuotaGateway, never()).consumeQuota(any());
        }

        @Test
        @DisplayName("Gagal jika catatan revisi melebihi 1000 karakter")
        void createRevision_NotesTooLong_ThrowsBadRequestWithFieldError() {
            OrderSnapshot order = new OrderSnapshot(orderId, umkmUserId, freelancerUserId, "MENUNGGU_PERSETUJUAN");
            when(orderGateway.getOrder(orderId)).thenReturn(Optional.of(order));
            when(orderGateway.isAwaitingApproval("MENUNGGU_PERSETUJUAN")).thenReturn(true);
            when(revisionQuotaGateway.getRemainingQuota(orderId)).thenReturn(1);
            String longNotes = "a".repeat(1001);

            AppException ex = assertThrows(AppException.class,
                    () -> revisionRequestService.createRevision(orderId, umkmUserId, new CreateRevisionRequest(longNotes)));

            assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
            assertNotNull(ex.getErrors());
            assertEquals("notes", ex.getErrors().getFirst().getField());
            verify(revisionRequestRepository, never()).save(any());
        }

        @Test
        @DisplayName("Melempar exception bila langkah setelah penyimpanan gagal agar transaksi dapat di-rollback")
        void createRevision_NotificationFails_PropagatesException() {
            OrderSnapshot order = new OrderSnapshot(orderId, umkmUserId, freelancerUserId, "MENUNGGU_PERSETUJUAN");
            when(orderGateway.getOrder(orderId)).thenReturn(Optional.of(order));
            when(orderGateway.isAwaitingApproval("MENUNGGU_PERSETUJUAN")).thenReturn(true);
            when(revisionQuotaGateway.getRemainingQuota(orderId)).thenReturn(2);
            when(revisionRequestRepository.save(any(RevisionRequest.class))).thenAnswer(invocation -> {
                RevisionRequest entity = invocation.getArgument(0);
                entity.setId(revisionId);
                return entity;
            });
            doThrow(new AppException("Modul notifikasi belum tersedia pada branch ini", HttpStatus.SERVICE_UNAVAILABLE))
                    .when(notificationGateway).notifyRevisionSubmitted(freelancerUserId, orderId, revisionId);

            AppException ex = assertThrows(AppException.class,
                    () -> revisionRequestService.createRevision(orderId, umkmUserId, new CreateRevisionRequest("Ubah warna header")));

            assertEquals(HttpStatus.SERVICE_UNAVAILABLE, ex.getStatus());
        }
    }

    @Nested
    @DisplayName("Pengujian read, update, dan withdraw revisi")
    class ReadUpdateWithdrawTests {

        @Test
        @DisplayName("Berhasil mengambil daftar permintaan revisi untuk pesanan milik UMKM")
        void getRevisionsByOrder_Success() {
            OrderSnapshot order = new OrderSnapshot(orderId, umkmUserId, freelancerUserId, "REVISI");
            when(orderGateway.getOrder(orderId)).thenReturn(Optional.of(order));

            RevisionRequest rev = new RevisionRequest(orderId, umkmUserId, "Perbaiki margin");
            rev.setId(revisionId);
            when(revisionRequestRepository.findByOrderIdOrderByCreatedAtDesc(orderId)).thenReturn(List.of(rev));

            List<RevisionRequestResponse> responses = revisionRequestService.getRevisionsByOrder(orderId, umkmUserId);

            assertEquals(1, responses.size());
            assertEquals(revisionId, responses.getFirst().id());
            assertEquals("Perbaiki margin", responses.getFirst().notes());
        }

        @Test
        @DisplayName("Berhasil mengambil detail revisi milik sendiri, dan menolak milik UMKM lain")
        void getRevisionById_OwnerVsNonOwner() {
            RevisionRequest rev = new RevisionRequest(orderId, umkmUserId, "Perbaiki ikon");
            rev.setId(revisionId);
            when(revisionRequestRepository.findById(revisionId)).thenReturn(Optional.of(rev));

            RevisionRequestResponse owned = revisionRequestService.getRevisionById(revisionId, umkmUserId);
            assertEquals(revisionId, owned.id());

            AppException forbidden = assertThrows(AppException.class,
                    () -> revisionRequestService.getRevisionById(revisionId, otherUmkmUserId));
            assertEquals(HttpStatus.FORBIDDEN, forbidden.getStatus());
        }

        @Test
        @DisplayName("Berhasil mengubah catatan revisi selama berstatus SUBMITTED")
        void updateRevision_WhenSubmitted_Success() {
            RevisionRequest rev = new RevisionRequest(orderId, umkmUserId, "Catatan lama");
            rev.setId(revisionId);
            rev.setStatus(RevisionRequestStatus.SUBMITTED);
            when(revisionRequestRepository.findById(revisionId)).thenReturn(Optional.of(rev));
            when(revisionRequestRepository.save(rev)).thenReturn(rev);

            RevisionRequestResponse response = revisionRequestService.updateRevision(
                    revisionId,
                    umkmUserId,
                    new UpdateRevisionRequest("Catatan perbaikan terbaru")
            );

            assertEquals("Catatan perbaikan terbaru", response.notes());
            assertEquals(RevisionRequestStatus.SUBMITTED, response.status());
            verify(revisionRequestRepository).save(rev);
        }

        @Test
        @DisplayName("Gagal mengubah catatan revisi jika status sudah WITHDRAWN")
        void updateRevision_WhenWithdrawn_ThrowsBadRequest() {
            RevisionRequest rev = new RevisionRequest(orderId, umkmUserId, "Catatan lama");
            rev.setId(revisionId);
            rev.setStatus(RevisionRequestStatus.WITHDRAWN);
            when(revisionRequestRepository.findById(revisionId)).thenReturn(Optional.of(rev));

            AppException ex = assertThrows(AppException.class,
                    () -> revisionRequestService.updateRevision(revisionId, umkmUserId, new UpdateRevisionRequest("Catatan baru")));

            assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
            assertEquals("status", ex.getErrors().getFirst().getField());
            verify(revisionRequestRepository, never()).save(any());
        }

        @Test
        @DisplayName("Berhasil menarik permintaan revisi: status menjadi WITHDRAWN tanpa hapus baris dan kuota dikembalikan")
        void withdrawRevision_WhenSubmitted_SetsWithdrawnAndRestoresQuota() {
            RevisionRequest rev = new RevisionRequest(orderId, umkmUserId, "Catatan revisi");
            rev.setId(revisionId);
            rev.setStatus(RevisionRequestStatus.SUBMITTED);
            when(revisionRequestRepository.findById(revisionId)).thenReturn(Optional.of(rev));
            when(revisionRequestRepository.save(rev)).thenReturn(rev);

            RevisionRequestResponse response = revisionRequestService.withdrawRevision(revisionId, umkmUserId);

            assertEquals(RevisionRequestStatus.WITHDRAWN, response.status());
            assertNotNull(response.withdrawnAt());
            verify(revisionRequestRepository, never()).delete(any());
            verify(revisionRequestRepository, never()).deleteById(any());
            verify(revisionRequestRepository).save(rev);
            verify(revisionQuotaGateway).restoreQuota(orderId);
        }

        @Test
        @DisplayName("Gagal menarik permintaan revisi yang sudah WITHDRAWN sebelumnya")
        void withdrawRevision_AlreadyWithdrawn_ThrowsBadRequest() {
            RevisionRequest rev = new RevisionRequest(orderId, umkmUserId, "Catatan revisi");
            rev.setId(revisionId);
            rev.setStatus(RevisionRequestStatus.WITHDRAWN);
            when(revisionRequestRepository.findById(revisionId)).thenReturn(Optional.of(rev));

            AppException ex = assertThrows(AppException.class,
                    () -> revisionRequestService.withdrawRevision(revisionId, umkmUserId));

            assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
            verify(revisionRequestRepository, never()).save(any());
            verify(revisionQuotaGateway, never()).restoreQuota(any());
        }

        @Test
        @DisplayName("Gagal menarik permintaan revisi milik UMKM lain (403)")
        void withdrawRevision_NotOwner_ThrowsForbidden() {
            RevisionRequest rev = new RevisionRequest(orderId, umkmUserId, "Catatan revisi");
            rev.setId(revisionId);
            when(revisionRequestRepository.findById(revisionId)).thenReturn(Optional.of(rev));

            AppException ex = assertThrows(AppException.class,
                    () -> revisionRequestService.withdrawRevision(revisionId, otherUmkmUserId));

            assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
            verify(revisionRequestRepository, never()).save(any());
            verify(revisionQuotaGateway, never()).restoreQuota(any());
        }
    }
}
