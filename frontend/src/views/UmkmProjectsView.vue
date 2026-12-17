<script setup>
import { ref, onMounted } from 'vue'
import projectService from '../services/projectService'
import { formatRupiah } from '../utils/rupiahPaket'

const projects = ref([])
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

async function loadMyProjects() {
  loading.value = true
  errorMessage.value = ''
  try {
    const res = await projectService.getMyProjects()
    const payload = res.data?.data ?? res.data
    projects.value = Array.isArray(payload) ? payload : []
  } catch (err) {
    errorMessage.value =
      err.response?.data?.message || 'Gagal memuat daftar pesanan Anda.'
  } finally {
    loading.value = false
  }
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
      <router-link to="/#katalog" class="btn-secondary">← Kembali ke Katalog</router-link>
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
          <button type="button" class="btn-secondary btn-sm" @click="openDetail(item.id)">
            Detail
          </button>

          <button
            v-if="canModify(item.status) && editingId !== item.id"
            type="button"
            class="btn-secondary btn-sm"
            @click="startEditNotes(item)"
          >
            ✏️ Ubah Catatan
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
          <p><strong>Status:</strong> {{ formatStatus(selectedProject.status) }}</p>
          <p><strong>Catatan:</strong> {{ selectedProject.notes || '-' }}</p>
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

.btn-primary:hover {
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

.btn-secondary:hover {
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

.btn-danger:hover {
  background-color: #fee2e2;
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
  max-width: 460px;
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
</style>