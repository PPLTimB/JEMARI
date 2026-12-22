<script setup>
import { ref, computed, onMounted } from 'vue'
import projectService from '../services/projectService'
import escrowService from '../services/escrowService'
import { formatRupiah } from '../utils/rupiahPaket'

const projects = ref([])
const escrows = ref([])
const loading = ref(true)
const errorMessage = ref('')
const feedbackMessage = ref('')

// State Edit Catatan
const editingId = ref(null)
const editNotesText = ref('')
const savingNotes = ref(false)

// State Detail Modal
const selectedProject = ref(null)
const loadingDetail = ref(false)

// State Modal Bayar DP 50% (PBI-14)
const dpProject = ref(null)
const payingDp = ref(false)
const dpError = ref('')

const escrowByProjectId = computed(() => {
  const map = new Map()
  for (const escrow of escrows.value) {
    if (escrow?.projectId != null) {
      map.set(Number(escrow.projectId), escrow)
    }
  }
  return map
})

function getEscrowForProject(projectId) {
  return escrowByProjectId.value.get(Number(projectId)) || null
}

function canPayDp(project) {
  return project.status === 'MENUNGGU_PEMBAYARAN' && !getEscrowForProject(project.id)
}

function calculateDpAmount(price) {
  return Math.round((Number(price || 0) * 0.5 + Number.EPSILON) * 100) / 100
}

function calculateRemainingAmount(price) {
  const total = Number(price || 0)
  const diff = total - calculateDpAmount(total)
  return diff > 0 ? diff : 0
}

function formatEscrowStatus(status) {
  const map = {
    DITAHAN: 'Dana Ditahan',
    DILEPAS: 'Dana Dilepas',
    DIBATALKAN: 'DP Dibatalkan',
  }
  return map[status] || status || '-'
}

async function loadMyProjects() {
  loading.value = true
  errorMessage.value = ''

  const [projectsResult, escrowsResult] = await Promise.allSettled([
    projectService.getMyProjects(),
    escrowService.getMyEscrows(),
  ])

  if (projectsResult.status === 'fulfilled') {
    const payload = projectsResult.value.data?.data ?? projectsResult.value.data
    projects.value = Array.isArray(payload) ? payload : []
  } else {
    projects.value = []
    errorMessage.value =
      projectsResult.reason?.response?.data?.message || 'Gagal memuat daftar pesanan Anda.'
  }

  if (escrowsResult.status === 'fulfilled') {
    const payload = escrowsResult.value.data?.data ?? escrowsResult.value.data
    escrows.value = Array.isArray(payload) ? payload : []
  } else {
    escrows.value = []
  }

  loading.value = false
}

async function openDetail(id) {
  loadingDetail.value = true
  try {
    const res = await projectService.getProjectById(id)
    selectedProject.value = res.data?.data ?? res.data
  } catch (err) {
    errorMessage.value =
      err.response?.data?.message || 'Gagal memuat detail pesanan.'
  } finally {
    loadingDetail.value = false
  }
}

function openDpModal(project) {
  dpProject.value = project
  dpError.value = ''
  feedbackMessage.value = ''
}

function closeDpModal() {
  if (payingDp.value) return
  dpProject.value = null
  dpError.value = ''
}

async function confirmPayDp() {
  if (!dpProject.value) return
  const target = dpProject.value
  payingDp.value = true
  dpError.value = ''
  errorMessage.value = ''

  try {
    const res = await escrowService.payDp(target.id)
    const created = res.data?.data ?? res.data
    const paidNominal = created?.dpAmount ?? calculateDpAmount(target.price)
    feedbackMessage.value = `DP sebesar ${formatRupiah(paidNominal)} untuk Order #${target.id} berhasil dibayar. Status pesanan kini Sedang Dikerjakan.`
    dpProject.value = null
    await loadMyProjects()
  } catch (err) {
    dpError.value =
      err.response?.data?.message || 'Gagal memproses pembayaran DP 50%.'
  } finally {
    payingDp.value = false
  }
}

function startEditNotes(project) {
  editingId.value = project.id
  editNotesText.value = project.notes || ''
  feedbackMessage.value = ''
}

function cancelEditNotes() {
  editingId.value = null
  editNotesText.value = ''
}

async function saveNotes(id) {
  savingNotes.value = true
  errorMessage.value = ''
  try {
    await projectService.updateNotes(id, editNotesText.value.trim())
    feedbackMessage.value = `Catatan pesanan #${id} berhasil diperbarui.`
    editingId.value = null
    await loadMyProjects()
  } catch (err) {
    errorMessage.value =
      err.response?.data?.message || 'Gagal memperbarui catatan pesanan.'
  } finally {
    savingNotes.value = false
  }
}

async function handleCancelOrder(project) {
  const yakin = window.confirm(
    `Batalkan pesanan "${project.servicePackageTitle || 'Paket #' + project.servicePackageId}"?`
  )
  if (!yakin) return

  errorMessage.value = ''
  feedbackMessage.value = ''
  try {
    await projectService.cancelOrder(project.id)
    feedbackMessage.value = `Pesanan #${project.id} berhasil dibatalkan.`
    await loadMyProjects()
  } catch (err) {
    errorMessage.value =
      err.response?.data?.message || 'Gagal membatalkan pesanan.'
  }
}

function formatStatus(status) {
  const map = {
    MENUNGGU_PEMBAYARAN: 'Menunggu Pembayaran',
    DIPESAN: 'Dipesan',
    BERJALAN: 'Sedang Dikerjakan',
    SELESAI: 'Selesai',
    DIBATALKAN: 'Dibatalkan',
  }
  return map[status] || status || '-'
}

function canModify(status) {
  return status !== 'DIBATALKAN' && status !== 'SELESAI'
}

onMounted(() => {
  loadMyProjects()
})
</script>

<template>
  <div class="page-container">
    <header class="page-header">
      <div>
        <h1 class="page-title">Pesanan Saya</h1>
        <p class="page-subtitle">Daftar paket jasa yang Anda pesan sebagai UMKM</p>
      </div>
      <div class="header-actions">
        <router-link to="/umkm/escrow" class="btn-secondary">Kelola Escrow</router-link>
        <router-link to="/#katalog" class="btn-secondary">← Kembali ke Katalog</router-link>
      </div>
    </header>

    <div v-if="feedbackMessage" class="alert-success">{{ feedbackMessage }}</div>
    <div v-if="errorMessage" class="alert-error">{{ errorMessage }}</div>

    <div v-if="loading" class="state-box">Memuat daftar pesanan...</div>

    <div v-else-if="projects.length === 0" class="state-box empty-box">
      <p>Anda belum memiliki pesanan paket jasa.</p>
      <router-link to="/" class="btn-primary">Jelajahi Katalog Paket</router-link>
    </div>

    <div v-else class="order-list">
      <article v-for="item in projects" :key="item.id" class="order-card">
        <div class="order-top">
          <div>
            <span class="order-id">Order #{{ item.id }}</span>
            <h2 class="order-title">
              {{ item.servicePackageTitle || `Paket Jasa #${item.servicePackageId}` }}
            </h2>
          </div>
          <span :class="['status-badge', `status-${(item.status || '').toLowerCase()}`]">
            {{ formatStatus(item.status) }}
          </span>
        </div>

        <div class="order-meta">
          <div>
            <span class="meta-label">Total Harga</span>
            <strong class="meta-price">{{ formatRupiah(item.price) }}</strong>
          </div>
          <div v-if="item.umkmBusinessName">
            <span class="meta-label">Pemesan</span>
            <span>{{ item.umkmBusinessName }}</span>
          </div>
          <div>
            <span class="meta-label">Nominal DP (50%)</span>
            <strong>{{ formatRupiah(getEscrowForProject(item.id)?.dpAmount ?? calculateDpAmount(item.price)) }}</strong>
          </div>
        </div>

        <!-- Ringkasan Status Escrow (PBI-14) -->
        <div
          v-if="getEscrowForProject(item.id)"
          :class="['escrow-strip', `escrow-${getEscrowForProject(item.id).status.toLowerCase()}`]"
        >
          <div>
            <strong>Escrow #{{ getEscrowForProject(item.id).id }}:</strong>
            {{ formatEscrowStatus(getEscrowForProject(item.id).status) }}
            <span v-if="getEscrowForProject(item.id).status === 'DIBATALKAN'" class="escrow-hint">
              (Transaksi escrow sudah dibatalkan sehingga DP tidak dapat dibayar ulang pada pesanan ini.)
            </span>
          </div>
          <router-link
            :to="{ path: '/umkm/escrow', query: { escrowId: getEscrowForProject(item.id).id } }"
            class="escrow-link"
          >
            Lihat Detail →
          </router-link>
        </div>

        <div v-else-if="item.status === 'MENUNGGU_PEMBAYARAN'" class="escrow-strip escrow-pending">
          <span>Bayar DP 50% melalui simulasi escrow agar pesanan mulai dikerjakan.</span>
        </div>

        <!-- Area Catatan (Tampilan atau Form Edit) -->
        <div class="notes-section">
          <span class="meta-label">Catatan Pesanan:</span>

          <div v-if="editingId === item.id" class="edit-notes-box">
            <textarea
              v-model="editNotesText"
              rows="3"
              class="form-textarea"
              placeholder="Tulis catatan revisi untuk freelancer..."
            ></textarea>
            <div class="edit-actions">
              <button
                type="button"
                class="btn-secondary btn-sm"
                :disabled="savingNotes"
                @click="cancelEditNotes"
              >
                Batal
              </button>
              <button
                type="button"
                class="btn-primary btn-sm"
                :disabled="savingNotes"
                @click="saveNotes(item.id)"
              >
                {{ savingNotes ? 'Menyimpan...' : 'Simpan Catatan' }}
              </button>
            </div>
          </div>

          <p v-else class="notes-text">
            {{ item.notes || 'Tidak ada catatan tambahan.' }}
          </p>
        </div>

        <!-- Tombol Aksi Order -->
        <div class="card-actions">
          <button
            v-if="canPayDp(item)"
            type="button"
            class="btn-primary btn-sm"
            @click="openDpModal(item)"
          >
            Bayar DP 50%
          </button>

          <router-link
            v-if="getEscrowForProject(item.id)"
            :to="{ path: '/umkm/escrow', query: { escrowId: getEscrowForProject(item.id).id } }"
            class="btn-secondary btn-sm"
          >
            Detail Escrow
          </router-link>

          <router-link
            :to="`/umkm/projects/${item.id}`"
            class="btn-secondary btn-sm"
          >
            Pantau Progres
          </router-link>

          <button type="button" class="btn-secondary btn-sm" @click="openDetail(item.id)">
            Detail
          </button>

          <button
            v-if="canModify(item.status) && editingId !== item.id"
            type="button"
            class="btn-secondary btn-sm"
            @click="startEditNotes(item)"
          >
            Ubah Catatan
          </button>

          <button
            v-if="canModify(item.status)"
            type="button"
            class="btn-danger btn-sm"
            @click="handleCancelOrder(item)"
          >
            Batalkan Pesanan
          </button>
        </div>
      </article>
    </div>

    <!-- Modal Detail Pesanan -->
    <div
      v-if="selectedProject || loadingDetail"
      class="modal-backdrop"
      @click.self="selectedProject = null"
    >
      <div class="modal-card">
        <div class="modal-header">
          <h2>Detail Pesanan #{{ selectedProject?.id }}</h2>
          <button type="button" class="btn-close" @click="selectedProject = null">✕</button>
        </div>

        <div v-if="loadingDetail" class="modal-body">Memuat detail...</div>
        <div v-else-if="selectedProject" class="modal-body detail-grid">
          <p><strong>Paket Jasa:</strong> {{ selectedProject.servicePackageTitle || `#${selectedProject.servicePackageId}` }}</p>
          <p><strong>UMKM:</strong> {{ selectedProject.umkmBusinessName || '-' }}</p>
          <p><strong>Harga:</strong> {{ formatRupiah(selectedProject.price) }}</p>
          <p><strong>Status Pesanan:</strong> {{ formatStatus(selectedProject.status) }}</p>
          <p v-if="getEscrowForProject(selectedProject.id)">
            <strong>Status Escrow DP:</strong>
            {{ formatEscrowStatus(getEscrowForProject(selectedProject.id).status) }}
            ({{ formatRupiah(getEscrowForProject(selectedProject.id).dpAmount) }})
          </p>
          <p><strong>Catatan:</strong> {{ selectedProject.notes || '-' }}</p>
        </div>
      </div>
    </div>

    <!-- Modal Konfirmasi Bayar DP 50% -->
    <div
      v-if="dpProject"
      class="modal-backdrop"
      @click.self="closeDpModal"
    >
      <div class="modal-card">
        <div class="modal-header">
          <h2>Konfirmasi Bayar DP 50%</h2>
          <button
            type="button"
            class="btn-close"
            :disabled="payingDp"
            @click="closeDpModal"
          >
            ✕
          </button>
        </div>

        <div class="modal-body">
          <div class="dp-breakdown">
            <div class="dp-row">
              <span>Pesanan</span>
              <strong>#{{ dpProject.id }} — {{ dpProject.servicePackageTitle || `Paket #${dpProject.servicePackageId}` }}</strong>
            </div>
            <div class="dp-row">
              <span>Total Harga Paket</span>
              <span>{{ formatRupiah(dpProject.price) }}</span>
            </div>
            <div class="dp-row dp-row-highlight">
              <span>DP Dibayar Sekarang (50%)</span>
              <strong>{{ formatRupiah(calculateDpAmount(dpProject.price)) }}</strong>
            </div>
            <div class="dp-row">
              <span>Sisa Pelunasan (50%)</span>
              <span>{{ formatRupiah(calculateRemainingAmount(dpProject.price)) }}</span>
            </div>
          </div>

          <p class="dp-info">
            Dana DP akan disimpan sementara dengan status <strong>Dana Ditahan</strong> pada simulasi escrow,
            dan status pesanan otomatis berubah menjadi <strong>Sedang Dikerjakan</strong>.
          </p>

          <div v-if="dpError" class="alert-error modal-alert">{{ dpError }}</div>

          <div class="modal-actions">
            <button
              type="button"
              class="btn-secondary btn-sm"
              :disabled="payingDp"
              @click="closeDpModal"
            >
              Batal
            </button>
            <button
              type="button"
              class="btn-primary btn-sm"
              :disabled="payingDp"
              @click="confirmPayDp"
            >
              {{ payingDp ? 'Memproses...' : 'Konfirmasi Bayar DP' }}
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
  color: #1f2937;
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
  color: #111827;
}

.page-subtitle {
  margin: 4px 0 0;
  font-size: 14px;
  color: #6b7280;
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

.state-box {
  padding: 48px 24px;
  text-align: center;
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 12px;
  color: #6b7280;
}

.empty-box {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 14px;
}

.order-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.order-card {
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 12px;
  padding: 20px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.04);
}

.order-top {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
  margin-bottom: 12px;
}

.order-id {
  font-size: 12px;
  font-weight: 700;
  color: #7c3aed;
}

.order-title {
  margin: 4px 0 0;
  font-size: 18px;
  font-weight: 700;
  color: #111827;
}

.status-badge {
  padding: 4px 12px;
  border-radius: 9999px;
  font-size: 12px;
  font-weight: 700;
  background-color: #ede9fe;
  color: #6d28d9;
  white-space: nowrap;
}

.status-menunggu_pembayaran {
  background-color: #fef3c7;
  color: #92400e;
}

.status-berjalan {
  background-color: #dbeafe;
  color: #1e40af;
}

.status-dibatalkan {
  background-color: #fee2e2;
  color: #b91c1c;
}

.status-selesai {
  background-color: #d1fae5;
  color: #065f46;
}

.order-meta {
  display: flex;
  gap: 32px;
  flex-wrap: wrap;
  padding: 12px 0;
  border-top: 1px solid #f3f4f6;
  border-bottom: 1px solid #f3f4f6;
  font-size: 14px;
}

.meta-label {
  display: block;
  font-size: 12px;
  color: #6b7280;
  margin-bottom: 2px;
}

.meta-price {
  color: #7c3aed;
  font-size: 16px;
}

.escrow-strip {
  margin-top: 12px;
  padding: 10px 12px;
  border-radius: 8px;
  font-size: 13px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.escrow-pending {
  background-color: #fffbeb;
  border: 1px solid #fde68a;
  color: #92400e;
}

.escrow-ditahan {
  background-color: #eff6ff;
  border: 1px solid #bfdbfe;
  color: #1e40af;
}

.escrow-dilepas {
  background-color: #ecfdf5;
  border: 1px solid #a7f3d0;
  color: #065f46;
}

.escrow-dibatalkan {
  background-color: #fef2f2;
  border: 1px solid #fecaca;
  color: #b91c1c;
}

.escrow-hint {
  margin-left: 4px;
  font-size: 12px;
}

.escrow-link {
  color: inherit;
  font-weight: 700;
  text-decoration: underline;
  white-space: nowrap;
}

.notes-section {
  margin-top: 12px;
}

.notes-text {
  margin: 4px 0 0;
  font-size: 14px;
  color: #374151;
  background: #f9fafb;
  padding: 10px 12px;
  border-radius: 8px;
}

.edit-notes-box {
  margin-top: 6px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.form-textarea {
  width: 100%;
  padding: 10px;
  border: 1px solid #d1d5db;
  border-radius: 8px;
  font-family: inherit;
  font-size: 14px;
  box-sizing: border-box;
}

.edit-actions,
.card-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  margin-top: 14px;
}

.btn-primary {
  padding: 10px 16px;
  background-color: #7c3aed;
  color: #ffffff;
  border: none;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 600;
  text-decoration: none;
  cursor: pointer;
}

.btn-primary:hover:not(:disabled) {
  background-color: #6d28d9;
}

.btn-secondary {
  padding: 10px 16px;
  background-color: #f3f4f6;
  color: #374151;
  border: 1px solid #d1d5db;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 600;
  text-decoration: none;
  cursor: pointer;
}

.btn-secondary:hover:not(:disabled) {
  background-color: #e5e7eb;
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
  border-bottom: 1px solid #e5e7eb;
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

.dp-breakdown {
  background: #f9fafb;
  border: 1px solid #e5e7eb;
  border-radius: 10px;
  padding: 14px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.dp-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  font-size: 14px;
}

.dp-row-highlight {
  padding-top: 10px;
  border-top: 1px dashed #d1d5db;
  color: #6d28d9;
  font-size: 15px;
}

.dp-info {
  margin: 14px 0 0;
  font-size: 13px;
  color: #4b5563;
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