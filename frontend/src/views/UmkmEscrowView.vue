<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import escrowService from '../services/escrowService'
import { formatRupiah } from '../utils/rupiahPaket'

const route = useRoute()
const router = useRouter()

const escrows = ref([])
const loading = ref(true)
const errorMessage = ref('')
const feedbackMessage = ref('')
const activeFilter = ref('SEMUA')

// State Modal Detail
const selectedEscrow = ref(null)
const loadingDetail = ref(false)

// State Modal Konfirmasi Batal DP
const escrowToCancel = ref(null)
const cancellingId = ref(null)
const cancelError = ref('')

const statusFilters = [
  { key: 'SEMUA', label: 'Semua' },
  { key: 'DITAHAN', label: 'Ditahan' },
  { key: 'DILEPAS', label: 'Dilepas' },
  { key: 'DIBATALKAN', label: 'Dibatalkan' },
]

const summaryStats = computed(() => {
  let heldAmount = 0
  let heldCount = 0
  let releasedCount = 0
  let cancelledCount = 0

  for (const item of escrows.value) {
    if (item.status === 'DITAHAN') {
      heldAmount += Number(item.dpAmount || 0)
      heldCount += 1
    } else if (item.status === 'DILEPAS') {
      releasedCount += 1
    } else if (item.status === 'DIBATALKAN') {
      cancelledCount += 1
    }
  }

  return {
    heldAmount,
    heldCount,
    releasedCount,
    cancelledCount,
    totalCount: escrows.value.length,
  }
})

const filteredEscrows = computed(() => {
  if (activeFilter.value === 'SEMUA') return escrows.value
  return escrows.value.filter((item) => item.status === activeFilter.value)
})

function countByStatus(key) {
  if (key === 'SEMUA') return summaryStats.value.totalCount
  if (key === 'DITAHAN') return summaryStats.value.heldCount
  if (key === 'DILEPAS') return summaryStats.value.releasedCount
  if (key === 'DIBATALKAN') return summaryStats.value.cancelledCount
  return 0
}

function calcRemainingAmount(totalAmount, dpAmount) {
  const diff = Number(totalAmount || 0) - Number(dpAmount || 0)
  return diff > 0 ? diff : 0
}

function formatStatus(status) {
  const map = {
    DITAHAN: 'Dana Ditahan',
    DILEPAS: 'Dana Dilepas',
    DIBATALKAN: 'Dibatalkan',
  }
  return map[status] || status || '-'
}

function formatDateTime(value) {
  if (!value) return '-'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return '-'
  return new Intl.DateTimeFormat('id-ID', {
    dateStyle: 'medium',
    timeStyle: 'short',
  }).format(date)
}

async function loadEscrows() {
  loading.value = true
  errorMessage.value = ''
  try {
    const res = await escrowService.getMyEscrows()
    const payload = res.data?.data ?? res.data
    escrows.value = Array.isArray(payload) ? payload : []
  } catch (err) {
    errorMessage.value =
      err.response?.data?.message || 'Gagal memuat daftar transaksi escrow.'
  } finally {
    loading.value = false
  }
}

async function openDetail(id) {
  loadingDetail.value = true
  errorMessage.value = ''
  try {
    const res = await escrowService.getEscrowById(id)
    selectedEscrow.value = res.data?.data ?? res.data
  } catch (err) {
    errorMessage.value =
      err.response?.data?.message || 'Gagal memuat detail escrow.'
  } finally {
    loadingDetail.value = false
  }
}

function closeDetail() {
  selectedEscrow.value = null
  if (route.query.escrowId) {
    router.replace({ path: '/umkm/escrow' })
  }
}

function promptCancel(escrow) {
  escrowToCancel.value = escrow
  cancelError.value = ''
  feedbackMessage.value = ''
}

function closeCancelModal() {
  if (cancellingId.value !== null) return
  escrowToCancel.value = null
  cancelError.value = ''
}

async function confirmCancelEscrow() {
  if (!escrowToCancel.value) return
  const target = escrowToCancel.value
  cancellingId.value = target.id
  cancelError.value = ''
  errorMessage.value = ''

  try {
    const res = await escrowService.cancelEscrow(target.id)
    const updated = res.data?.data ?? res.data
    feedbackMessage.value = `DP untuk Order #${target.projectId} berhasil dibatalkan. Status pesanan kembali ke Menunggu Pembayaran.`

    if (selectedEscrow.value?.id === target.id && updated) {
      selectedEscrow.value = updated
    }

    escrowToCancel.value = null
    await loadEscrows()
  } catch (err) {
    cancelError.value =
      err.response?.data?.message || 'Gagal membatalkan transaksi escrow.'
  } finally {
    cancellingId.value = null
  }
}

onMounted(async () => {
  await loadEscrows()

  const queryEscrowId = Number(route.query.escrowId)
  if (queryEscrowId && escrows.value.some((item) => Number(item.id) === queryEscrowId)) {
    await openDetail(queryEscrowId)
  }
})
</script>

<template>
  <div class="page-container">
    <header class="page-header">
      <div>
        <h1 class="page-title">Escrow &amp; Pembayaran DP</h1>
        <p class="page-subtitle">Pantau dana DP 50% yang ditahan untuk setiap pesanan Anda</p>
      </div>
      <div class="header-actions">
        <button
          type="button"
          class="btn-secondary"
          :disabled="loading"
          @click="loadEscrows"
        >
          Muat Ulang
        </button>
        <router-link to="/umkm/pesanan" class="btn-secondary">
          ← Pesanan Saya
        </router-link>
      </div>
    </header>

    <div v-if="feedbackMessage" class="alert-success">{{ feedbackMessage }}</div>
    <div v-if="errorMessage" class="alert-error">{{ errorMessage }}</div>

    <!-- Ringkasan Escrow -->
    <section class="summary-grid" aria-label="Ringkasan Escrow">
      <div class="summary-card summary-highlight">
        <span class="summary-label">Total DP Sedang Ditahan</span>
        <strong class="summary-value">{{ formatRupiah(summaryStats.heldAmount) }}</strong>
      </div>
      <div class="summary-card">
        <span class="summary-label">Transaksi Aktif (Ditahan)</span>
        <strong class="summary-value">{{ summaryStats.heldCount }}</strong>
      </div>
      <div class="summary-card">
        <span class="summary-label">Total Riwayat Escrow</span>
        <strong class="summary-value">{{ summaryStats.totalCount }}</strong>
      </div>
    </section>

    <!-- Filter Status -->
    <nav class="filter-tabs" aria-label="Filter Status Escrow">
      <button
        v-for="tab in statusFilters"
        :key="tab.key"
        type="button"
        :class="['tab-btn', { active: activeFilter === tab.key }]"
        @click="activeFilter = tab.key"
      >
        {{ tab.label }}
        <span class="tab-count">{{ countByStatus(tab.key) }}</span>
      </button>
    </nav>

    <div v-if="loading" class="state-box">Memuat daftar transaksi escrow...</div>

    <div v-else-if="escrows.length === 0" class="state-box empty-box">
      <p>Belum ada transaksi escrow. Lakukan pembayaran DP 50% dari halaman Pesanan Saya.</p>
      <router-link to="/umkm/pesanan" class="btn-primary">Buka Pesanan Saya</router-link>
    </div>

    <div v-else-if="filteredEscrows.length === 0" class="state-box">
      Tidak ada transaksi escrow dengan status "{{ statusFilters.find((t) => t.key === activeFilter)?.label }}".
    </div>

    <div v-else class="escrow-list">
      <article v-for="item in filteredEscrows" :key="item.id" class="escrow-card">
        <div class="escrow-top">
          <div>
            <span class="escrow-id">Escrow #{{ item.id }} · Order #{{ item.projectId }}</span>
            <h2 class="escrow-title">
              {{ item.servicePackageTitle || `Pesanan #${item.projectId}` }}
            </h2>
          </div>
          <span :class="['status-badge', `status-${(item.status || '').toLowerCase()}`]">
            {{ formatStatus(item.status) }}
          </span>
        </div>

        <div class="escrow-meta">
          <div>
            <span class="meta-label">DP 50%</span>
            <strong class="meta-price">{{ formatRupiah(item.dpAmount) }}</strong>
          </div>
          <div>
            <span class="meta-label">Total Harga Paket</span>
            <span>{{ formatRupiah(item.totalAmount) }}</span>
          </div>
          <div>
            <span class="meta-label">Sisa Pelunasan (50%)</span>
            <span>{{ formatRupiah(calcRemainingAmount(item.totalAmount, item.dpAmount)) }}</span>
          </div>
          <div>
            <span class="meta-label">Tanggal Bayar DP</span>
            <span>{{ formatDateTime(item.paidAt) }}</span>
          </div>
          <div v-if="item.releasedAt">
            <span class="meta-label">Tanggal Dilepas</span>
            <span>{{ formatDateTime(item.releasedAt) }}</span>
          </div>
        </div>

        <div class="card-actions">
          <button
            type="button"
            class="btn-secondary btn-sm"
            @click="openDetail(item.id)"
          >
            Detail
          </button>

          <router-link
            to="/umkm/pesanan"
            class="btn-secondary btn-sm"
          >
            Lihat Pesanan
          </router-link>

          <button
            v-if="item.status === 'DITAHAN'"
            type="button"
            class="btn-danger btn-sm"
            :disabled="cancellingId === item.id"
            @click="promptCancel(item)"
          >
            Batalkan DP
          </button>
        </div>
      </article>
    </div>

    <!-- Modal Detail Escrow -->
    <div
      v-if="selectedEscrow || loadingDetail"
      class="modal-backdrop"
      @click.self="closeDetail"
    >
      <div class="modal-card">
        <div class="modal-header">
          <h2>Detail Escrow #{{ selectedEscrow?.id }}</h2>
          <button type="button" class="btn-close" @click="closeDetail">✕</button>
        </div>

        <div v-if="loadingDetail" class="modal-body">Memuat detail escrow...</div>
        <div v-else-if="selectedEscrow" class="modal-body detail-grid">
          <p><strong>ID Pesanan:</strong> #{{ selectedEscrow.projectId }}</p>
          <p><strong>Paket Jasa:</strong> {{ selectedEscrow.servicePackageTitle || '-' }}</p>
          <p>
            <strong>Status:</strong>
            <span :class="['status-badge', 'inline-badge', `status-${(selectedEscrow.status || '').toLowerCase()}`]">
              {{ formatStatus(selectedEscrow.status) }}
            </span>
          </p>
          <p><strong>Total Harga:</strong> {{ formatRupiah(selectedEscrow.totalAmount) }}</p>
          <p><strong>DP Dibayar (50%):</strong> <strong class="text-purple">{{ formatRupiah(selectedEscrow.dpAmount) }}</strong></p>
          <p><strong>Sisa Pelunasan (50%):</strong> {{ formatRupiah(calcRemainingAmount(selectedEscrow.totalAmount, selectedEscrow.dpAmount)) }}</p>
          <p><strong>Waktu Bayar DP:</strong> {{ formatDateTime(selectedEscrow.paidAt) }}</p>
          <p v-if="selectedEscrow.releasedAt"><strong>Waktu Dilepas:</strong> {{ formatDateTime(selectedEscrow.releasedAt) }}</p>
          <p><strong>Terakhir Diperbarui:</strong> {{ formatDateTime(selectedEscrow.updatedAt) }}</p>

          <div class="modal-actions">
            <button
              v-if="selectedEscrow.status === 'DITAHAN'"
              type="button"
              class="btn-danger btn-sm"
              @click="promptCancel(selectedEscrow)"
            >
              Batalkan DP
            </button>
            <button type="button" class="btn-secondary btn-sm" @click="closeDetail">
              Tutup
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- Modal Konfirmasi Batalkan DP -->
    <div
      v-if="escrowToCancel"
      class="modal-backdrop"
      @click.self="closeCancelModal"
    >
      <div class="modal-card">
        <div class="modal-header">
          <h2>Konfirmasi Pembatalan DP</h2>
          <button
            type="button"
            class="btn-close"
            :disabled="cancellingId !== null"
            @click="closeCancelModal"
          >
            ✕
          </button>
        </div>

        <div class="modal-body">
          <p class="confirm-text">
            Anda akan membatalkan escrow <strong>#{{ escrowToCancel.id }}</strong> untuk pesanan
            <strong>{{ escrowToCancel.servicePackageTitle || `#${escrowToCancel.projectId}` }}</strong>
            senilai <strong>{{ formatRupiah(escrowToCancel.dpAmount) }}</strong>.
          </p>

          <div class="warning-note">
            Status pesanan akan dikembalikan menjadi <strong>Menunggu Pembayaran</strong>.
            Sesuai aturan sistem saat ini, pesanan yang escrownya sudah dibatalkan tidak dapat dibayarkan DP ulang pada Order #{{ escrowToCancel.projectId }}.
          </div>

          <div v-if="cancelError" class="alert-error modal-alert">{{ cancelError }}</div>

          <div class="modal-actions">
            <button
              type="button"
              class="btn-secondary btn-sm"
              :disabled="cancellingId !== null"
              @click="closeCancelModal"
            >
              Kembali
            </button>
            <button
              type="button"
              class="btn-danger-solid btn-sm"
              :disabled="cancellingId !== null"
              @click="confirmCancelEscrow"
            >
              {{ cancellingId !== null ? 'Membatalkan...' : 'Ya, Batalkan DP' }}
            </button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.page-container {
  max-width: 920px;
  margin: 0 auto;
  padding: 28px 16px 48px;
  font-family: Arial, sans-serif;
  color: #0F172A;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
  margin-bottom: 24px;
}

.header-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.page-title {
  margin: 0;
  font-size: 26px;
  font-weight: 800;
  color: #0F172A;
}

.page-subtitle {
  margin: 4px 0 0;
  font-size: 14px;
  color: #475569;
}

.alert-success {
  padding: 12px 16px;
  margin-bottom: 16px;
  background-color: #ecfdf5;
  border: 1px solid #a7f3d0;
  color: #065f46;
  border-radius: 8px;
  font-size: 14px;
}

.alert-error {
  padding: 12px 16px;
  margin-bottom: 16px;
  background-color: #fef2f2;
  border: 1px solid #fecaca;
  color: #b91c1c;
  border-radius: 8px;
  font-size: 14px;
}

.modal-alert {
  margin-top: 12px;
  margin-bottom: 0;
}

.summary-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
  gap: 14px;
  margin-bottom: 20px;
}

.summary-card {
  background: #ffffff;
  border: 1px solid #E2E8F0;
  border-radius: 12px;
  padding: 16px 18px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.summary-highlight {
  background: #ECFDF5;
  border-color: #A7F3D0;
}

.summary-label {
  font-size: 12px;
  color: #475569;
  font-weight: 600;
}

.summary-value {
  font-size: 20px;
  font-weight: 800;
  color: #0F172A;
}

.summary-highlight .summary-value {
  color: #065F46;
}

.filter-tabs {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: 18px;
}

.tab-btn {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 8px 14px;
  border-radius: 9999px;
  border: 1px solid #E2E8F0;
  background: #ffffff;
  color: #334155;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
}

.tab-btn.active {
  background: #047857;
  border-color: #047857;
  color: #ffffff;
}

.tab-count {
  padding: 1px 7px;
  border-radius: 9999px;
  background: #f3f4f6;
  color: #334155;
  font-size: 11px;
  font-weight: 700;
}

.tab-btn.active .tab-count {
  background: rgba(255, 255, 255, 0.25);
  color: #ffffff;
}

.state-box {
  padding: 48px 24px;
  text-align: center;
  background: #ffffff;
  border: 1px solid #E2E8F0;
  border-radius: 12px;
  color: #475569;
}

.empty-box {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 14px;
}

.escrow-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.escrow-card {
  background: #ffffff;
  border: 1px solid #E2E8F0;
  border-radius: 12px;
  padding: 20px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.04);
}

.escrow-top {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
  margin-bottom: 12px;
}

.escrow-id {
  font-size: 12px;
  font-weight: 700;
  color: #047857;
}

.escrow-title {
  margin: 4px 0 0;
  font-size: 18px;
  font-weight: 700;
  color: #0F172A;
}

.status-badge {
  padding: 4px 12px;
  border-radius: 9999px;
  font-size: 12px;
  font-weight: 700;
  background-color: #ede9fe;
  color: #065F46;
  white-space: nowrap;
}

.inline-badge {
  margin-left: 6px;
  padding: 2px 10px;
}

.status-ditahan {
  background-color: #fef3c7;
  color: #92400e;
}

.status-dilepas {
  background-color: #d1fae5;
  color: #065f46;
}

.status-dibatalkan {
  background-color: #fee2e2;
  color: #b91c1c;
}

.escrow-meta {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
  gap: 14px;
  padding: 12px 0;
  border-top: 1px solid #f3f4f6;
  border-bottom: 1px solid #f3f4f6;
  font-size: 14px;
}

.meta-label {
  display: block;
  font-size: 12px;
  color: #475569;
  margin-bottom: 2px;
}

.meta-price,
.text-purple {
  color: #047857;
}

.card-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  margin-top: 14px;
}

.btn-primary {
  padding: 10px 16px;
  background-color: #047857;
  color: #ffffff;
  border: none;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 600;
  text-decoration: none;
  cursor: pointer;
}

.btn-primary:hover:not(:disabled) {
  background-color: #065F46;
}

.btn-secondary {
  padding: 10px 16px;
  background-color: #f3f4f6;
  color: #334155;
  border: 1px solid #E2E8F0;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 600;
  text-decoration: none;
  cursor: pointer;
}

.btn-secondary:hover:not(:disabled) {
  background-color: #E2E8F0;
}

.btn-danger {
  padding: 10px 16px;
  background-color: #fef2f2;
  color: #b91c1c;
  border: 1px solid #fecaca;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
}

.btn-danger:hover:not(:disabled) {
  background-color: #fee2e2;
}

.btn-danger-solid {
  padding: 10px 16px;
  background-color: #dc2626;
  color: #ffffff;
  border: none;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
}

.btn-danger-solid:hover:not(:disabled) {
  background-color: #b91c1c;
}

button:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.btn-sm {
  padding: 7px 12px;
  font-size: 13px;
}

.modal-backdrop {
  position: fixed;
  inset: 0;
  background: rgba(17, 24, 39, 0.55);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 16px;
  z-index: 50;
}

.modal-card {
  width: 100%;
  max-width: 480px;
  background: #ffffff;
  border-radius: 12px;
  overflow: hidden;
}

.modal-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 20px;
  border-bottom: 1px solid #E2E8F0;
}

.modal-header h2 {
  margin: 0;
  font-size: 18px;
}

.btn-close {
  background: transparent;
  border: none;
  font-size: 18px;
  cursor: pointer;
}

.modal-body {
  padding: 20px;
}

.detail-grid p {
  margin: 0 0 10px;
  font-size: 14px;
}

.confirm-text {
  margin: 0 0 12px;
  font-size: 14px;
  line-height: 1.5;
}

.warning-note {
  padding: 12px 14px;
  background: #fffbeb;
  border: 1px solid #fde68a;
  color: #92400e;
  border-radius: 8px;
  font-size: 13px;
  line-height: 1.5;
}

.modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 18px;
  flex-wrap: wrap;
}
</style>