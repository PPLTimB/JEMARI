<script setup>
import { computed, ref, watch } from 'vue'
import {
  ACTION_LABELS,
  ROLE_LABELS,
  STATUS_LABELS,
} from './adminUserConstants'
import {
  formatDateTimeId,
  getInitials,
  isSafeHttpUrl,
} from './adminUserValidation'

const props = defineProps({
  detail: {
    type: Object,
    default: null,
  },
  isLoading: {
    type: Boolean,
    default: false,
  },
  actionDisabled: {
    type: Boolean,
    default: false,
  },
})

const emit = defineEmits(['close', 'activate', 'deactivate', 'delete'])

const avatarLoadFailed = ref(false)

watch(
  () => props.detail?.freelancerProfile?.avatarUrl,
  () => {
    avatarLoadFailed.value = false
  }
)

const safeAvatarUrl = computed(() => {
  const url = props.detail?.freelancerProfile?.avatarUrl
  if (avatarLoadFailed.value || !isSafeHttpUrl(url)) return ''
  return url.trim()
})

const avatarInitials = computed(() =>
  getInitials(props.detail?.freelancerProfile?.fullName || props.detail?.name || props.detail?.email)
)

const roleLabel = computed(() => ROLE_LABELS[props.detail?.role] || props.detail?.role || '-')
const statusLabel = computed(() => STATUS_LABELS[props.detail?.status] || props.detail?.status || '-')
const statusLogs = computed(() =>
  Array.isArray(props.detail?.statusLogs) ? props.detail.statusLogs : []
)

function formatAction(action) {
  return ACTION_LABELS[action] || action || '-'
}

function formatStatus(status) {
  if (!status) return '-'
  return STATUS_LABELS[status] || status
}
</script>

<template>
  <section class="pengguna-detail" data-testid="pengguna-detail">
    <div v-if="isLoading" class="detail-loading" role="status">
      <div class="spinner" aria-hidden="true"></div>
      <p>Memuat detail pengguna...</p>
    </div>

    <template v-else-if="detail">
      <div class="detail-header">
        <div>
          <h2 class="detail-title">Detail Pengguna #{{ detail.id }}</h2>
          <p class="detail-subtitle">{{ detail.email }}</p>
        </div>
        <button
          type="button"
          class="btn-close-detail"
          data-testid="btn-tutup-detail"
          @click="emit('close')"
        >
          Tutup
        </button>
      </div>

      <!-- Ringkasan Akun -->
      <div class="detail-grid">
        <div class="info-item">
          <span class="info-label">Nama</span>
          <span class="info-value">{{ detail.name || '-' }}</span>
        </div>
        <div class="info-item">
          <span class="info-label">Peran</span>
          <span class="info-value">{{ roleLabel }}</span>
        </div>
        <div class="info-item">
          <span class="info-label">Status</span>
          <span
            class="badge-status"
            :class="detail.active ? 'status-active' : 'status-inactive'"
            data-testid="detail-badge-status"
          >
            {{ statusLabel }}
          </span>
        </div>
        <div class="info-item">
          <span class="info-label">Dibuat</span>
          <span class="info-value">{{ formatDateTimeId(detail.createdAt) }}</span>
        </div>
        <div class="info-item">
          <span class="info-label">Diperbarui</span>
          <span class="info-value">{{ formatDateTimeId(detail.updatedAt) }}</span>
        </div>
        <div class="info-item">
          <span class="info-label">Proyek (Total / Berjalan)</span>
          <span class="info-value" data-testid="detail-project-counts">
            {{ detail.totalProjects ?? 0 }} / {{ detail.activeProjects ?? 0 }}
          </span>
        </div>
      </div>

      <!-- Profil UMKM -->
      <div v-if="detail.umkmProfile" class="sub-card">
        <h3 class="sub-title">Profil Usaha UMKM</h3>
        <div class="detail-grid">
          <div class="info-item">
            <span class="info-label">ID Profil</span>
            <span class="info-value">{{ detail.umkmProfile.id }}</span>
          </div>
          <div class="info-item">
            <span class="info-label">Nama Usaha</span>
            <span class="info-value">{{ detail.umkmProfile.businessName || '-' }}</span>
          </div>
          <div class="info-item">
            <span class="info-label">Kategori</span>
            <span class="info-value">{{ detail.umkmProfile.category || '-' }}</span>
          </div>
          <div class="info-item">
            <span class="info-label">Skala Usaha</span>
            <span class="info-value">{{ detail.umkmProfile.businessScale || '-' }}</span>
          </div>
          <div class="info-item">
            <span class="info-label">Telepon</span>
            <span class="info-value">{{ detail.umkmProfile.phoneNumber || '-' }}</span>
          </div>
          <div class="info-item">
            <span class="info-label">Email Kontak</span>
            <span class="info-value">{{ detail.umkmProfile.contactEmail || '-' }}</span>
          </div>
          <div class="info-item full-width">
            <span class="info-label">Deskripsi</span>
            <span class="info-value">{{ detail.umkmProfile.description || '-' }}</span>
          </div>
        </div>
      </div>

      <!-- Profil Freelancer -->
      <div v-if="detail.freelancerProfile" class="sub-card">
        <h3 class="sub-title">Profil Freelancer</h3>
        <div class="freelancer-top">
          <img
            v-if="safeAvatarUrl"
            :src="safeAvatarUrl"
            :alt="detail.freelancerProfile.fullName || 'Avatar Freelancer'"
            class="avatar-img"
            data-testid="freelancer-avatar-img"
            @error="avatarLoadFailed = true"
          />
          <div v-else class="avatar-initials" data-testid="freelancer-avatar-initials">
            {{ avatarInitials }}
          </div>
          <div>
            <p class="freelancer-name">{{ detail.freelancerProfile.fullName || '-' }}</p>
            <p class="freelancer-headline">{{ detail.freelancerProfile.headline || '-' }}</p>
          </div>
        </div>

        <div class="detail-grid">
          <div class="info-item">
            <span class="info-label">ID Profil</span>
            <span class="info-value">{{ detail.freelancerProfile.id }}</span>
          </div>
          <div class="info-item">
            <span class="info-label">Nama Lengkap</span>
            <span class="info-value">{{ detail.freelancerProfile.fullName || '-' }}</span>
          </div>
          <div class="info-item">
            <span class="info-label">Telepon</span>
            <span class="info-value">{{ detail.freelancerProfile.phoneNumber || '-' }}</span>
          </div>
          <div class="info-item">
            <span class="info-label">Kota</span>
            <span class="info-value">{{ detail.freelancerProfile.city || '-' }}</span>
          </div>
          <div class="info-item">
            <span class="info-label">Provinsi</span>
            <span class="info-value">{{ detail.freelancerProfile.province || '-' }}</span>
          </div>
          <div class="info-item">
            <span class="info-label">URL Avatar</span>
            <span class="info-value break-all">{{ detail.freelancerProfile.avatarUrl || '-' }}</span>
          </div>
          <div class="info-item full-width">
            <span class="info-label">Bio</span>
            <span class="info-value">{{ detail.freelancerProfile.bio || '-' }}</span>
          </div>
        </div>
      </div>

      <!-- Aksi -->
      <div class="detail-actions">
        <button
          v-if="detail.active"
          type="button"
          class="btn-nonaktifkan"
          data-testid="btn-nonaktifkan"
          :disabled="actionDisabled"
          @click="emit('deactivate', detail)"
        >
          Nonaktifkan
        </button>
        <button
          v-else
          type="button"
          class="btn-aktifkan"
          data-testid="btn-aktifkan"
          :disabled="actionDisabled"
          @click="emit('activate', detail)"
        >
          Aktifkan
        </button>
        <button
          type="button"
          class="btn-hapus"
          data-testid="btn-hapus"
          :disabled="actionDisabled"
          @click="emit('delete', detail)"
        >
          Hapus
        </button>
      </div>

      <!-- Riwayat Perubahan Status -->
      <div class="sub-card">
        <h3 class="sub-title">Riwayat Perubahan Status</h3>
        <ul v-if="statusLogs.length > 0" class="status-log-list" data-testid="status-log-list">
          <li v-for="log in statusLogs" :key="log.id" class="status-log-item">
            <div class="log-top">
              <strong class="log-action">{{ formatAction(log.action) }}</strong>
              <span class="log-time">{{ formatDateTimeId(log.createdAt) }}</span>
            </div>
            <p class="log-transition">
              {{ formatStatus(log.oldStatus) }} &rarr; {{ formatStatus(log.newStatus) }}
            </p>
            <p v-if="log.reason" class="log-reason">Alasan: {{ log.reason }}</p>
          </li>
        </ul>
        <p v-else class="empty-log">Belum ada riwayat perubahan status.</p>
      </div>
    </template>
  </section>
</template>

<style scoped>
.pengguna-detail {
  background-color: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 12px;
  padding: 18px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.detail-loading {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 24px 0;
  color: #4b5563;
}

.detail-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  border-bottom: 1px solid #e5e7eb;
  padding-bottom: 12px;
}

.detail-title {
  margin: 0;
  font-size: 18px;
  font-weight: 700;
  color: #0f172a;
}

.detail-subtitle {
  margin: 4px 0 0;
  font-size: 13.5px;
  color: #4b5563;
  overflow-wrap: anywhere;
}

.btn-close-detail {
  min-height: 36px;
  padding: 6px 12px;
  border-radius: 8px;
  border: 1px solid #d1d5db;
  background-color: #ffffff;
  color: #374151;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
}

.detail-grid {
  display: grid;
  grid-template-columns: 1fr;
  gap: 10px 16px;
}

.info-item {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.info-item.full-width {
  grid-column: 1 / -1;
}

.info-label {
  font-size: 12px;
  font-weight: 600;
  color: #6b7280;
}

.info-value {
  font-size: 14px;
  color: #111827;
  overflow-wrap: anywhere;
}

.break-all {
  word-break: break-all;
}

.badge-status {
  display: inline-flex;
  align-self: flex-start;
  font-size: 12px;
  font-weight: 700;
  padding: 3px 10px;
  border-radius: 9999px;
}

.status-active {
  background-color: #ecfdf5;
  color: #047857;
  border: 1px solid #a7f3d0;
}

.status-inactive {
  background-color: #fef2f2;
  color: #b91c1c;
  border: 1px solid #fecaca;
}

.sub-card {
  background-color: #f9fafb;
  border: 1px solid #e5e7eb;
  border-radius: 10px;
  padding: 14px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.sub-title {
  margin: 0;
  font-size: 14.5px;
  font-weight: 700;
  color: #0f172a;
}

.freelancer-top {
  display: flex;
  align-items: center;
  gap: 12px;
}

.avatar-img,
.avatar-initials {
  width: 52px;
  height: 52px;
  border-radius: 9999px;
  flex-shrink: 0;
}

.avatar-img {
  object-fit: cover;
  border: 1px solid #e5e7eb;
}

.avatar-initials {
  display: flex;
  align-items: center;
  justify-content: center;
  background-color: #dbeafe;
  color: #1d4ed8;
  font-weight: 700;
  font-size: 16px;
}

.freelancer-name {
  margin: 0;
  font-size: 15px;
  font-weight: 700;
  color: #111827;
}

.freelancer-headline {
  margin: 2px 0 0;
  font-size: 13px;
  color: #4b5563;
}

.detail-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.btn-nonaktifkan,
.btn-aktifkan,
.btn-hapus {
  min-height: 44px;
  padding: 10px 18px;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
}

.btn-nonaktifkan {
  background-color: #fef3c7;
  color: #92400e;
  border: 1px solid #fcd34d;
}

.btn-nonaktifkan:hover:not(:disabled) {
  background-color: #fde68a;
}

.btn-aktifkan {
  background-color: #059669;
  color: #ffffff;
  border: none;
}

.btn-aktifkan:hover:not(:disabled) {
  background-color: #047857;
}

.btn-hapus {
  background-color: #fef2f2;
  color: #dc2626;
  border: 1px solid #fecaca;
}

.btn-hapus:hover:not(:disabled) {
  background-color: #fee2e2;
}

.status-log-list {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.status-log-item {
  background-color: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  padding: 10px 12px;
}

.log-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.log-action {
  font-size: 13.5px;
  color: #0f172a;
}

.log-time {
  font-size: 12px;
  color: #6b7280;
}

.log-transition {
  margin: 4px 0 0;
  font-size: 13px;
  color: #374151;
}

.log-reason {
  margin: 4px 0 0;
  font-size: 12.5px;
  color: #4b5563;
  overflow-wrap: anywhere;
}

.empty-log {
  margin: 0;
  font-size: 13px;
  color: #6b7280;
}

.spinner {
  width: 24px;
  height: 24px;
  border: 3px solid #dbeafe;
  border-top-color: #2563eb;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

@media (min-width: 640px) {
  .detail-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
