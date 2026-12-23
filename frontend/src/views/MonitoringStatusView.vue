<template>
  <div class="monitoring-page">
    <div class="monitoring-container">
      <!-- Header Halaman -->
      <header class="page-header">
        <div>
          <h1 class="page-title">Pemantauan Status Request &amp; Proyek</h1>
          <p class="page-subtitle">
            Pantau seluruh request kebutuhan jasa, jumlah pelamar, dan progres proyek aktif Anda dalam satu tampilan.
          </p>
        </div>
        <div class="header-actions">
          <button
            type="button"
            class="btn btn-secondary"
            :disabled="isLoading"
            @click="refreshAll"
          >
            <span aria-hidden="true">&#8635;</span>
            {{ isLoading ? 'Memuat...' : 'Muat Ulang' }}
          </button>
          <router-link to="/request/buat" class="btn btn-primary">
            + Buat Request
          </router-link>
        </div>
      </header>

      <!-- Error State -->
      <div
        v-if="errorMessage"
        class="alert alert-error"
        role="alert"
        data-testid="monitoring-error-alert"
      >
        <div class="alert-content">
          <strong>Gagal memuat data pemantauan:</strong>
          <span>{{ errorMessage }}</span>
        </div>
        <button type="button" class="btn btn-sm btn-retry" @click="refreshAll">
          Coba Lagi
        </button>
      </div>

      <!-- Kartu Ringkasan KPI -->
      <section class="summary-section" aria-label="Ringkasan status pemantauan">
        <div class="kpi-grid">
          <button
            type="button"
            class="kpi-card"
            :class="{ 'kpi-active': activeStatus === 'ALL' && activeType === 'ALL' }"
            data-testid="monitoring-summary-card-total"
            @click="applyQuickFilter({ type: 'ALL', status: 'ALL' })"
          >
            <span class="kpi-label">Total Item</span>
            <strong class="kpi-value">{{ summary.totalItems }}</strong>
            <span class="kpi-sub">
              {{ summary.totalRequests }} Request &middot; {{ summary.totalProjects }} Proyek
            </span>
          </button>

          <button
            type="button"
            class="kpi-card"
            :class="{ 'kpi-active': activeStatus === 'DIBUKA' }"
            data-testid="monitoring-summary-card-dibuka"
            @click="toggleStatusShortcut('DIBUKA')"
          >
            <span class="kpi-label">Dibuka</span>
            <strong class="kpi-value kpi-value-green">{{ summary.dibukaCount }}</strong>
            <span class="kpi-sub">Request aktif menerima pelamar</span>
          </button>

          <button
            type="button"
            class="kpi-card"
            :class="{ 'kpi-active': activeStatus === 'DIPROSES' }"
            data-testid="monitoring-summary-card-diproses"
            @click="toggleStatusShortcut('DIPROSES')"
          >
            <span class="kpi-label">Diproses</span>
            <strong class="kpi-value kpi-value-teal">{{ summary.diprosesCount }}</strong>
            <span class="kpi-sub">
              {{ summary.inProgressRequests }} Request &middot; {{ summary.runningProjects }} Proyek
            </span>
          </button>

          <button
            type="button"
            class="kpi-card"
            :class="{ 'kpi-active': activeStatus === 'SELESAI' }"
            data-testid="monitoring-summary-card-selesai"
            @click="toggleStatusShortcut('SELESAI')"
          >
            <span class="kpi-label">Selesai</span>
            <strong class="kpi-value kpi-value-emerald">{{ summary.selesaiCount }}</strong>
            <span class="kpi-sub">
              {{ summary.completedRequests }} Request &middot; {{ summary.completedProjects }} Proyek
            </span>
          </button>

          <button
            type="button"
            class="kpi-card"
            :class="{ 'kpi-active': activeType === 'REQUEST' && activeSort === 'applicants_desc' }"
            data-testid="monitoring-summary-card-applicants"
            @click="applyQuickFilter({ type: 'REQUEST', status: 'ALL', sort: 'applicants_desc' })"
          >
            <span class="kpi-label">Total Pelamar</span>
            <strong class="kpi-value kpi-value-dark">{{ summary.totalApplicants }}</strong>
            <span class="kpi-sub">
              {{ summary.pendingApplicants }} menunggu &middot; {{ summary.acceptedApplicants }} diterima
            </span>
          </button>
        </div>

        <!-- Baris Chip Ringkas Status Sekunder -->
        <div class="secondary-chips">
          <button
            type="button"
            class="sec-chip sec-chip-amber"
            :class="{ active: activeStatus === 'MENUNGGU_PEMBAYARAN' }"
            @click="toggleStatusShortcut('MENUNGGU_PEMBAYARAN')"
          >
            Menunggu Pembayaran: <strong>{{ summary.menungguPembayaranCount }}</strong>
          </button>
          <button
            type="button"
            class="sec-chip sec-chip-gray"
            :class="{ active: activeStatus === 'DITUTUP' }"
            @click="toggleStatusShortcut('DITUTUP')"
          >
            Ditutup: <strong>{{ summary.ditutupCount }}</strong>
          </button>
          <button
            type="button"
            class="sec-chip sec-chip-red"
            :class="{ active: activeStatus === 'DIBATALKAN' }"
            @click="toggleStatusShortcut('DIBATALKAN')"
          >
            Dibatalkan: <strong>{{ summary.dibatalkanCount }}</strong>
          </button>
          <span class="sec-chip sec-chip-static">
            Hasil Kerja Disetujui: <strong>{{ summary.approvedWorkProjects }}</strong>
          </span>
        </div>
      </section>

      <!-- Kontrol Filter, Pencarian, & Pengurutan -->
      <section class="controls-card" aria-label="Filter dan pencarian pemantauan">
        <div class="type-tabs" role="tablist" aria-label="Filter jenis item">
          <button
            type="button"
            role="tab"
            :aria-selected="activeType === 'ALL'"
            :class="['type-tab', { active: activeType === 'ALL' }]"
            data-testid="monitoring-filter-type-all"
            @click="activeType = 'ALL'"
          >
            Semua
            <span class="tab-count">{{ summary.totalItems }}</span>
          </button>
          <button
            type="button"
            role="tab"
            :aria-selected="activeType === 'REQUEST'"
            :class="['type-tab', { active: activeType === 'REQUEST' }]"
            data-testid="monitoring-filter-type-request"
            @click="activeType = 'REQUEST'"
          >
            Request
            <span class="tab-count">{{ summary.totalRequests }}</span>
          </button>
          <button
            type="button"
            role="tab"
            :aria-selected="activeType === 'PROJECT'"
            :class="['type-tab', { active: activeType === 'PROJECT' }]"
            data-testid="monitoring-filter-type-project"
            @click="activeType = 'PROJECT'"
          >
            Proyek
            <span class="tab-count">{{ summary.totalProjects }}</span>
          </button>
        </div>

        <div class="filters-row">
          <div class="search-box">
            <span class="search-icon" aria-hidden="true">&#128269;</span>
            <input
              v-model="searchInput"
              type="text"
              class="search-input"
              placeholder="Cari judul request, paket jasa, atau catatan..."
              aria-label="Cari item pemantauan"
              data-testid="monitoring-search-input"
            />
            <button
              v-if="searchInput"
              type="button"
              class="search-clear"
              aria-label="Hapus pencarian"
              @click="clearSearch"
            >
              &times;
            </button>
          </div>

          <div class="select-group">
            <select
              v-model="activeStatus"
              class="filter-select"
              aria-label="Filter status"
              data-testid="monitoring-filter-status"
            >
              <option value="ALL">Semua Status</option>
              <option value="DIBUKA">Dibuka</option>
              <option value="DIPROSES">Diproses</option>
              <option value="SELESAI">Selesai</option>
              <option value="MENUNGGU_PEMBAYARAN">Menunggu Pembayaran</option>
              <option value="DITUTUP">Ditutup</option>
              <option value="DIBATALKAN">Dibatalkan</option>
            </select>

            <select
              v-model="activeSort"
              class="filter-select"
              aria-label="Urutkan daftar"
              data-testid="monitoring-sort-select"
            >
              <option value="updated_desc">Terbaru Diperbarui</option>
              <option value="created_desc">Terbaru Dibuat</option>
              <option value="deadline_asc">Deadline Terdekat</option>
              <option value="applicants_desc">Pelamar Terbanyak</option>
            </select>

            <button
              v-if="hasActiveFilters"
              type="button"
              class="btn btn-reset"
              @click="resetFilters"
            >
              Reset Filter
            </button>
          </div>
        </div>
      </section>

      <!-- Loading State -->
      <div v-if="isLoading" class="loading-box" aria-live="polite">
        <div class="spinner"></div>
        <p>Memuat daftar status request dan proyek...</p>
      </div>

      <!-- Empty State -->
      <div
        v-else-if="items.length === 0 && !errorMessage"
        class="empty-box"
        data-testid="monitoring-empty-state"
      >
        <template v-if="totalUnfiltered === 0">
          <div class="empty-icon" aria-hidden="true">&#128203;</div>
          <h3>Belum ada request maupun proyek</h3>
          <p>
            Mulai buat request kebutuhan jasa pertama Anda untuk menemukan freelancer terbaik bagi usaha Anda.
          </p>
          <router-link to="/request/buat" class="btn btn-primary">
            + Buat Request Pertama
          </router-link>
        </template>
        <template v-else>
          <div class="empty-icon" aria-hidden="true">&#128269;</div>
          <h3>Tidak ada item yang sesuai</h3>
          <p>
            Coba ubah filter status, jenis item, atau kata kunci pencarian Anda.
          </p>
          <button type="button" class="btn btn-secondary" @click="resetFilters">
            Reset Filter
          </button>
        </template>
      </div>

      <!-- Daftar Pemantauan Responsif -->
      <section v-else class="list-card" aria-label="Daftar request dan proyek">
        <div class="list-header-bar">
          <span>Tipe &amp; Judul</span>
          <span>Status &amp; Progres</span>
          <span>Pelamar / Keterkaitan</span>
          <span>Anggaran &amp; Jadwal</span>
          <span class="col-actions-head">Aksi</span>
        </div>

        <div class="list-rows">
          <article
            v-for="item in items"
            :key="`${item.itemType}-${item.id}`"
            class="item-row"
            data-testid="monitoring-item-row"
          >
            <!-- Kolom 1: Tipe & Judul -->
            <div class="col-title">
              <div class="badges-top">
                <span :class="['type-badge', item.itemType === 'REQUEST' ? 'type-request' : 'type-project']">
                  {{ formatItemTypeLabel(item.itemType) }}
                </span>
                <span v-if="item.category" class="category-chip">
                  {{ item.category }}
                </span>
                <span v-if="item.itemType === 'REQUEST' && item.isActive === false" class="inactive-badge">
                  Nonaktif
                </span>
              </div>
              <h2 class="item-title">{{ item.title }}</h2>
              <p v-if="item.itemType === 'PROJECT' && item.notes" class="item-notes">
                {{ item.notes }}
              </p>
            </div>

            <!-- Kolom 2: Status & Progres -->
            <div class="col-status">
              <span :class="['status-badge', getMonitoringStatusBadgeClass(item.monitoringStatus)]">
                {{ item.monitoringLabel || formatMonitoringStatus(item.monitoringStatus) }}
              </span>
              <StatusProgressIndicator
                :monitoring-status="item.monitoringStatus"
                :monitoring-label="item.monitoringLabel"
                :progress-step="item.progressStep"
              />
            </div>

            <!-- Kolom 3: Pelamar / Keterkaitan -->
            <div class="col-relation">
              <template v-if="item.itemType === 'REQUEST'">
                <div class="applicant-summary" data-testid="monitoring-applicant-count">
                  <strong>
                    {{ item.totalApplicants > 0 ? `${item.totalApplicants} pelamar` : 'Belum ada pelamar' }}
                  </strong>
                </div>
                <div class="applicant-breakdown">
                  {{ item.pendingApplicants || 0 }} menunggu &middot;
                  {{ item.acceptedApplicants || 0 }} diterima &middot;
                  {{ item.rejectedApplicants || 0 }} ditolak
                  <span v-if="(item.withdrawnApplicants || 0) > 0">
                    &middot; {{ item.withdrawnApplicants }} ditarik
                  </span>
                </div>
                <div v-if="item.linkedProjectId" class="linked-info">
                  Proyek #{{ item.linkedProjectId }} ({{ item.linkedProjectLabel || item.linkedProjectStatus }}):
                  <router-link to="/umkm/pesanan" class="inline-link">
                    Lihat Proyek
                  </router-link>
                </div>
              </template>

              <template v-else>
                <div class="package-name">
                  Paket: <strong>{{ item.servicePackageName || item.title }}</strong>
                </div>
                <div v-if="item.linkedRequestId" class="linked-info">
                  Dari Request:
                  <router-link :to="`/request/${item.linkedRequestId}`" class="inline-link">
                    {{ item.linkedRequestTitle || `#${item.linkedRequestId}` }}
                  </router-link>
                </div>
                <div v-else-if="item.applicationId == null" class="direct-order-badge">
                  Order Langsung Paket Jasa
                </div>
                <div v-if="item.hasWorkApproval" class="approval-badge">
                  &#10003; Hasil Kerja Disetujui
                  <span v-if="item.workApprovedAt">({{ formatDateId(item.workApprovedAt) }})</span>
                </div>
                <div v-if="(item.activeRevisionsCount || 0) > 0" class="meta-hint">
                  {{ item.activeRevisionsCount }} revisi aktif
                </div>
                <div v-if="item.hasReview" class="meta-hint meta-hint-green">
                  Sudah diberi ulasan
                </div>
              </template>
            </div>

            <!-- Kolom 4: Anggaran / Harga & Jadwal -->
            <div class="col-schedule">
              <div class="price-value">{{ formatRupiah(item.amount) }}</div>
              <div v-if="item.itemType === 'REQUEST' && item.deadline" class="deadline-row">
                <span>Tenggat: {{ formatDateId(item.deadline) }}</span>
                <span v-if="item.isOverdue" class="overdue-badge">Lewat Deadline</span>
              </div>
              <div class="updated-row">
                Diperbarui: {{ formatDateTimeId(item.updatedAt || item.createdAt) }}
              </div>
            </div>

            <!-- Kolom 5: Aksi -->
            <div class="col-actions">
              <router-link
                v-if="item.itemType === 'REQUEST'"
                :to="`/request/${item.id}`"
                class="btn btn-outline btn-sm"
              >
                Lihat Detail
              </router-link>
              <router-link
                v-else
                to="/umkm/pesanan"
                class="btn btn-outline btn-sm"
              >
                Lihat Proyek
              </router-link>
            </div>
          </article>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted, onBeforeUnmount } from 'vue'
import monitoringService from '../services/monitoringService'
import StatusProgressIndicator from '../components/monitoring/StatusProgressIndicator.vue'
import {
  formatRupiah,
  formatDateId,
  formatDateTimeId,
  formatMonitoringStatus,
  getMonitoringStatusBadgeClass,
  formatItemTypeLabel,
} from '../utils/requestFormatters'

const emptySummary = () => ({
  totalItems: 0,
  dibukaCount: 0,
  diprosesCount: 0,
  selesaiCount: 0,
  menungguPembayaranCount: 0,
  ditutupCount: 0,
  dibatalkanCount: 0,
  totalRequests: 0,
  openRequests: 0,
  inProgressRequests: 0,
  completedRequests: 0,
  closedRequests: 0,
  inactiveRequests: 0,
  totalApplicants: 0,
  totalAllApplicants: 0,
  pendingApplicants: 0,
  acceptedApplicants: 0,
  rejectedApplicants: 0,
  withdrawnApplicants: 0,
  totalProjects: 0,
  awaitingPaymentProjects: 0,
  runningProjects: 0,
  completedProjects: 0,
  cancelledProjects: 0,
  approvedWorkProjects: 0,
})

const summary = ref(emptySummary())
const items = ref([])
const totalUnfiltered = ref(0)

const activeType = ref('ALL')
const activeStatus = ref('ALL')
const activeSort = ref('updated_desc')
const searchInput = ref('')
const debouncedSearch = ref('')

const isLoading = ref(false)
const errorMessage = ref('')

let searchTimer = null

const hasActiveFilters = computed(() => {
  return (
    activeType.value !== 'ALL' ||
    activeStatus.value !== 'ALL' ||
    debouncedSearch.value !== '' ||
    activeSort.value !== 'updated_desc'
  )
})

async function fetchSummary() {
  const data = await monitoringService.getMonitoringSummary()
  summary.value = { ...emptySummary(), ...(data || {}) }
}

async function fetchItems() {
  const data = await monitoringService.getMonitoringItems({
    type: activeType.value,
    status: activeStatus.value,
    search: debouncedSearch.value,
    sort: activeSort.value,
  })
  items.value = Array.isArray(data?.items) ? data.items : []
  totalUnfiltered.value = Number(data?.totalUnfiltered ?? items.value.length)
}

async function refreshAll() {
  isLoading.value = true
  errorMessage.value = ''
  try {
    await Promise.all([fetchSummary(), fetchItems()])
  } catch (err) {
    errorMessage.value = err?.message || 'Terjadi kesalahan saat memuat data pemantauan.'
  } finally {
    isLoading.value = false
  }
}

async function reloadItemsOnly() {
  isLoading.value = true
  errorMessage.value = ''
  try {
    await fetchItems()
  } catch (err) {
    errorMessage.value = err?.message || 'Terjadi kesalahan saat memuat daftar pemantauan.'
  } finally {
    isLoading.value = false
  }
}

function toggleStatusShortcut(statusValue) {
  activeStatus.value = activeStatus.value === statusValue ? 'ALL' : statusValue
}

function applyQuickFilter({ type = 'ALL', status = 'ALL', sort = 'updated_desc' }) {
  activeType.value = type
  activeStatus.value = status
  activeSort.value = sort
}

function clearSearch() {
  searchInput.value = ''
  debouncedSearch.value = ''
}

function resetFilters() {
  activeType.value = 'ALL'
  activeStatus.value = 'ALL'
  activeSort.value = 'updated_desc'
  searchInput.value = ''
  debouncedSearch.value = ''
}

watch(searchInput, (val) => {
  if (searchTimer) clearTimeout(searchTimer)
  searchTimer = setTimeout(() => {
    debouncedSearch.value = (val || '').trim()
  }, 300)
})

watch([activeType, activeStatus, activeSort, debouncedSearch], () => {
  reloadItemsOnly()
})

onMounted(() => {
  refreshAll()
})

onBeforeUnmount(() => {
  if (searchTimer) clearTimeout(searchTimer)
})
</script>

<style scoped>
.monitoring-page {
  min-height: calc(100vh - 68px);
  background: linear-gradient(180deg, #f0fdf4 0%, #f8fafc 220px, #f8fafc 100%);
  padding: 28px 20px 56px;
}

.monitoring-container {
  max-width: 1240px;
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  gap: 20px;
}

/* Header */
.page-header {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16px;
}

.page-title {
  margin: 0;
  font-size: 26px;
  font-weight: 800;
  color: #064e3b;
  letter-spacing: -0.02em;
}

.page-subtitle {
  margin: 6px 0 0;
  font-size: 14px;
  color: #4b5563;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

/* Buttons */
.btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  padding: 9px 16px;
  border-radius: 9px;
  font-size: 13.5px;
  font-weight: 600;
  text-decoration: none;
  cursor: pointer;
  border: 1px solid transparent;
  transition: all 0.18s ease;
}

.btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.btn-sm {
  padding: 6px 12px;
  font-size: 12.5px;
}

.btn-primary {
  background: linear-gradient(135deg, #0d7a4e 0%, #065f46 100%);
  color: #ffffff;
  box-shadow: 0 2px 8px rgba(6, 95, 70, 0.22);
}

.btn-primary:hover:not(:disabled) {
  filter: brightness(1.06);
  transform: translateY(-1px);
}

.btn-secondary {
  background-color: #ffffff;
  color: #065f46;
  border-color: #a7f3d0;
}

.btn-secondary:hover:not(:disabled) {
  background-color: #ecfdf5;
  border-color: #10b981;
}

.btn-outline {
  background-color: #ffffff;
  color: #065f46;
  border-color: #6ee7b7;
}

.btn-outline:hover {
  background-color: #ecfdf5;
  border-color: #0d7a4e;
}

.btn-reset {
  background-color: #fef2f2;
  color: #b91c1c;
  border-color: #fecaca;
  padding: 8px 12px;
  font-size: 13px;
}

.btn-reset:hover {
  background-color: #fee2e2;
}

.btn-retry {
  background-color: #ffffff;
  color: #991b1b;
  border-color: #fca5a5;
}

/* Alert */
.alert {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 12px 16px;
  border-radius: 10px;
  font-size: 13.5px;
}

.alert-error {
  background-color: #fef2f2;
  border: 1px solid #fecaca;
  color: #991b1b;
}

.alert-content {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

/* Summary Section */
.summary-section {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.kpi-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 12px;
}

@media (max-width: 1024px) {
  .kpi-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (max-width: 640px) {
  .kpi-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

.kpi-card {
  background-color: #ffffff;
  border: 1px solid #d1fae5;
  border-radius: 12px;
  padding: 14px 16px;
  text-align: left;
  display: flex;
  flex-direction: column;
  gap: 4px;
  cursor: pointer;
  transition: all 0.18s ease;
  box-shadow: 0 1px 4px rgba(6, 95, 70, 0.04);
}

.kpi-card:hover {
  border-color: #10b981;
  transform: translateY(-2px);
  box-shadow: 0 6px 14px rgba(6, 95, 70, 0.08);
}

.kpi-card.kpi-active {
  background-color: #ecfdf5;
  border-color: #0d7a4e;
  box-shadow: 0 0 0 2px rgba(13, 122, 78, 0.15);
}

.kpi-label {
  font-size: 12.5px;
  font-weight: 600;
  color: #4b5563;
}

.kpi-value {
  font-size: 26px;
  font-weight: 800;
  color: #064e3b;
  line-height: 1.15;
}

.kpi-value-green { color: #059669; }
.kpi-value-teal { color: #0f766e; }
.kpi-value-emerald { color: #047857; }
.kpi-value-dark { color: #1f2937; }

.kpi-sub {
  font-size: 11.5px;
  color: #6b7280;
}

.secondary-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.sec-chip {
  font-size: 12.5px;
  padding: 5px 12px;
  border-radius: 9999px;
  border: 1px solid #e5e7eb;
  background-color: #ffffff;
  color: #374151;
  cursor: pointer;
  transition: all 0.15s ease;
}

.sec-chip-amber {
  border-color: #fde68a;
  background-color: #fffbeb;
  color: #92400e;
}

.sec-chip-amber.active {
  border-color: #d97706;
  box-shadow: 0 0 0 2px rgba(217, 119, 6, 0.18);
}

.sec-chip-gray {
  border-color: #d1d5db;
  background-color: #f9fafb;
  color: #374151;
}

.sec-chip-gray.active {
  border-color: #4b5563;
  box-shadow: 0 0 0 2px rgba(75, 85, 99, 0.15);
}

.sec-chip-red {
  border-color: #fecaca;
  background-color: #fef2f2;
  color: #991b1b;
}

.sec-chip-red.active {
  border-color: #dc2626;
  box-shadow: 0 0 0 2px rgba(220, 38, 38, 0.15);
}

.sec-chip-static {
  cursor: default;
  border-color: #a7f3d0;
  background-color: #ecfdf5;
  color: #065f46;
}

/* Controls Card */
.controls-card {
  background-color: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 12px;
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 14px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.03);
}

.type-tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  border-bottom: 1px solid #f3f4f6;
  padding-bottom: 12px;
}

.type-tab {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 7px 14px;
  border-radius: 8px;
  border: 1px solid #e5e7eb;
  background-color: #f9fafb;
  color: #4b5563;
  font-size: 13.5px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.15s ease;
}

.type-tab:hover {
  background-color: #ecfdf5;
  color: #065f46;
  border-color: #a7f3d0;
}

.type-tab.active {
  background-color: #0d7a4e;
  color: #ffffff;
  border-color: #0d7a4e;
}

.tab-count {
  font-size: 11.5px;
  font-weight: 700;
  padding: 1px 7px;
  border-radius: 9999px;
  background-color: rgba(0, 0, 0, 0.08);
}

.type-tab.active .tab-count {
  background-color: rgba(255, 255, 255, 0.22);
}

.filters-row {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  align-items: center;
  justify-content: space-between;
}

.search-box {
  position: relative;
  flex: 1 1 280px;
  display: flex;
  align-items: center;
}

.search-icon {
  position: absolute;
  left: 12px;
  font-size: 14px;
  color: #9ca3af;
  pointer-events: none;
}

.search-input {
  width: 100%;
  padding: 9px 34px 9px 36px;
  border: 1px solid #d1d5db;
  border-radius: 8px;
  font-size: 13.5px;
  color: #111827;
  background-color: #ffffff;
}

.search-input:focus {
  outline: none;
  border-color: #0d7a4e;
  box-shadow: 0 0 0 3px rgba(13, 122, 78, 0.12);
}

.search-clear {
  position: absolute;
  right: 10px;
  border: none;
  background: transparent;
  color: #6b7280;
  font-size: 18px;
  cursor: pointer;
  line-height: 1;
}

.select-group {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
}

.filter-select {
  padding: 9px 12px;
  border: 1px solid #d1d5db;
  border-radius: 8px;
  font-size: 13.5px;
  color: #1f2937;
  background-color: #ffffff;
  cursor: pointer;
}

.filter-select:focus {
  outline: none;
  border-color: #0d7a4e;
}

/* Loading & Empty States */
.loading-box,
.empty-box {
  background-color: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 12px;
  padding: 48px 24px;
  text-align: center;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
  color: #4b5563;
}

.spinner {
  width: 34px;
  height: 34px;
  border: 3px solid #d1fae5;
  border-top-color: #0d7a4e;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.empty-icon {
  font-size: 36px;
}

.empty-box h3 {
  margin: 0;
  font-size: 18px;
  color: #064e3b;
}

.empty-box p {
  margin: 0 0 8px;
  max-width: 460px;
  font-size: 14px;
}

/* List / Table */
.list-card {
  background-color: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.03);
}

.list-header-bar {
  display: grid;
  grid-template-columns: 2fr 1.6fr 1.6fr 1.2fr 0.9fr;
  gap: 16px;
  padding: 12px 18px;
  background-color: #ecfdf5;
  border-bottom: 1px solid #d1fae5;
  font-size: 12px;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.03em;
  color: #065f46;
}

.col-actions-head {
  text-align: right;
}

.list-rows {
  display: flex;
  flex-direction: column;
}

.item-row {
  display: grid;
  grid-template-columns: 2fr 1.6fr 1.6fr 1.2fr 0.9fr;
  gap: 16px;
  padding: 16px 18px;
  border-bottom: 1px solid #f3f4f6;
  align-items: start;
  transition: background-color 0.15s ease;
}

.item-row:last-child {
  border-bottom: none;
}

.item-row:hover {
  background-color: #f9fafb;
}

.badges-top {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 6px;
}

.type-badge {
  font-size: 11px;
  font-weight: 700;
  padding: 2px 8px;
  border-radius: 9999px;
}

.type-request {
  background-color: #ecfdf5;
  color: #047857;
  border: 1px solid #a7f3d0;
}

.type-project {
  background-color: #eff6ff;
  color: #1d4ed8;
  border: 1px solid #bfdbfe;
}

.category-chip {
  font-size: 11px;
  font-weight: 500;
  padding: 2px 8px;
  border-radius: 9999px;
  background-color: #f3f4f6;
  color: #4b5563;
}

.inactive-badge {
  font-size: 11px;
  font-weight: 700;
  padding: 2px 8px;
  border-radius: 9999px;
  background-color: #fef3c7;
  color: #92400e;
}

.item-title {
  margin: 0;
  font-size: 15px;
  font-weight: 700;
  color: #111827;
  line-height: 1.35;
}

.item-notes {
  margin: 4px 0 0;
  font-size: 12.5px;
  color: #6b7280;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.col-status {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.status-badge {
  display: inline-block;
  width: fit-content;
  font-size: 12px;
  font-weight: 700;
  padding: 3px 10px;
  border-radius: 9999px;
}

.badge-dibuka {
  background-color: #ecfdf5;
  color: #047857;
  border: 1px solid #6ee7b7;
}

.badge-menunggu {
  background-color: #fffbeb;
  color: #b45309;
  border: 1px solid #fde68a;
}

.badge-diproses {
  background-color: #f0fdfa;
  color: #0f766e;
  border: 1px solid #99f6e4;
}

.badge-selesai {
  background-color: #d1fae5;
  color: #065f46;
  border: 1px solid #34d399;
}

.badge-ditutup {
  background-color: #f3f4f6;
  color: #4b5563;
  border: 1px solid #d1d5db;
}

.badge-dibatalkan {
  background-color: #fef2f2;
  color: #b91c1c;
  border: 1px solid #fecaca;
}

.col-relation {
  display: flex;
  flex-direction: column;
  gap: 5px;
  font-size: 13px;
  color: #374151;
}

.applicant-summary {
  color: #065f46;
  font-size: 13.5px;
}

.applicant-breakdown {
  font-size: 12px;
  color: #6b7280;
}

.linked-info {
  font-size: 12.5px;
  color: #374151;
}

.inline-link {
  color: #0d7a4e;
  font-weight: 600;
  text-decoration: underline;
}

.direct-order-badge {
  display: inline-block;
  width: fit-content;
  font-size: 11.5px;
  font-weight: 600;
  padding: 2px 8px;
  border-radius: 6px;
  background-color: #f3f4f6;
  color: #374151;
}

.approval-badge {
  display: inline-block;
  width: fit-content;
  font-size: 11.5px;
  font-weight: 700;
  padding: 2px 8px;
  border-radius: 6px;
  background-color: #d1fae5;
  color: #065f46;
}

.meta-hint {
  font-size: 11.5px;
  color: #b45309;
}

.meta-hint-green {
  color: #047857;
}

.col-schedule {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.price-value {
  font-size: 14.5px;
  font-weight: 700;
  color: #064e3b;
}

.deadline-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: #4b5563;
}

.overdue-badge {
  font-size: 11px;
  font-weight: 700;
  padding: 1px 6px;
  border-radius: 6px;
  background-color: #fef2f2;
  color: #b91c1c;
  border: 1px solid #fecaca;
}

.updated-row {
  font-size: 11.5px;
  color: #6b7280;
}

.col-actions {
  display: flex;
  justify-content: flex-end;
}

@media (max-width: 767px) {
  .list-header-bar {
    display: none;
  }

  .item-row {
    grid-template-columns: 1fr;
    gap: 12px;
    padding: 16px;
  }

  .col-actions {
    justify-content: flex-start;
  }
}
</style>
