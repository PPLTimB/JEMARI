<template>
  <div class="saved-page">
    <div class="container">
      <div class="page-header">
        <div>
          <span class="eyebrow">Daftar Pantauan Anda</span>
          <h1 class="page-title">Request Tersimpan</h1>
          <p class="page-subtitle">
            Kelola daftar request yang Anda simpan beserta catatan pribadi sebelum mengajukan lamaran.
          </p>
        </div>
        <router-link to="/freelancer/requests" class="btn btn-primary">
          + Cari Request Terbuka
        </router-link>
      </div>

      <!-- Notifikasi Aksi -->
      <div v-if="alertMessage" :class="['alert', alertType === 'error' ? 'alert-error' : 'alert-success']">
        <span>{{ alertMessage }}</span>
        <button type="button" class="alert-close" @click="alertMessage = ''">&times;</button>
      </div>

      <!-- Loading State -->
      <div v-if="isLoading" class="state-box">
        <div class="spinner"></div>
        <p>Memuat request tersimpan...</p>
      </div>

      <!-- Error State -->
      <div v-else-if="errorMessage" class="state-box">
        <h3>Gagal Memuat Data</h3>
        <p>{{ errorMessage }}</p>
        <button type="button" class="btn btn-primary" @click="fetchSavedRequests">Muat Ulang</button>
      </div>

      <!-- Empty State -->
      <div v-else-if="savedItems.length === 0" class="state-box">
        <div class="state-icon">&#128278;</div>
        <h3>Belum Ada Request Tersimpan</h3>
        <p>
          Anda belum menyimpan request apa pun. Jelajahi daftar request terbuka dari UMKM dan simpan proyek yang menarik untuk Anda.
        </p>
        <router-link to="/freelancer/requests" class="btn btn-primary">
          Jelajahi Request Terbuka
        </router-link>
      </div>

      <!-- Daftar Kartu Request Tersimpan -->
      <div v-else class="saved-grid">
        <article v-for="item in savedItems" :key="item.id" class="saved-card">
          <div class="card-top">
            <div class="badges">
              <span class="badge-category">{{ item.requestCategory }}</span>
              <span :class="['badge-status', item.available ? 'status-open' : 'status-closed']">
                {{ item.available ? (item.requestStatusLabel || 'Dibuka') : 'Tidak Lagi Tersedia' }}
              </span>
            </div>
            <span class="saved-time">Tenggat: {{ formatDateId(item.deadline) }}</span>
          </div>

          <h3 class="card-title">
            <router-link :to="`/freelancer/requests/${item.requestId}`" class="title-link">
              {{ item.requestTitle }}
            </router-link>
          </h3>

          <p class="card-meta">
            Oleh <strong>{{ item.umkmBusinessName || 'UMKM JEMARI' }}</strong>
            &bull; Anggaran <strong class="price-text">{{ formatRupiah(item.budget) }}</strong>
          </p>

          <!-- Blok Catatan Pribadi -->
          <div class="note-box">
            <div class="note-box-header">
              <span class="note-label">Catatan Pribadi</span>
              <button
                v-if="editingId !== item.id"
                type="button"
                class="btn-inline-edit"
                @click="startEdit(item)"
              >
                Ubah Catatan
              </button>
            </div>

            <div v-if="editingId === item.id" class="note-editor">
              <textarea
                v-model="editingNote"
                rows="3"
                maxlength="2000"
                class="note-textarea"
                placeholder="Tulis catatan pribadi Anda untuk proyek ini..."
              ></textarea>
              <div class="editor-actions">
                <button type="button" class="btn btn-secondary btn-sm" @click="cancelEdit">
                  Batal
                </button>
                <button
                  type="button"
                  class="btn btn-primary btn-sm"
                  :disabled="isUpdating"
                  @click="saveEdit(item)"
                >
                  {{ isUpdating ? 'Menyimpan...' : 'Simpan Catatan' }}
                </button>
              </div>
            </div>

            <p v-else class="note-content">
              {{ item.note || 'Belum ada catatan pribadi.' }}
            </p>
          </div>

          <div class="card-footer">
            <router-link :to="`/freelancer/requests/${item.requestId}`" class="btn btn-outline">
              Lihat Detail &raquo;
            </router-link>
            <button type="button" class="btn btn-danger-outline" @click="confirmDelete(item)">
              Hapus
            </button>
          </div>
        </article>
      </div>
    </div>

    <!-- Modal Konfirmasi Hapus -->
    <div v-if="deleteModal.show" class="modal-backdrop" @click.self="deleteModal.show = false">
      <div class="modal-card">
        <h3>Hapus dari Request Tersimpan?</h3>
        <p>
          Apakah Anda yakin ingin menghapus <strong>"{{ deleteModal.item?.requestTitle }}"</strong> beserta catatannya dari daftar tersimpan?
        </p>
        <div class="modal-actions">
          <button type="button" class="btn btn-secondary" @click="deleteModal.show = false">Batal</button>
          <button type="button" class="btn btn-danger" :disabled="deleteModal.deleting" @click="executeDelete">
            {{ deleteModal.deleting ? 'Menghapus...' : 'Ya, Hapus' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { savedRequestService } from '../../services/savedRequestService'
import { formatRupiah, formatDateId } from '../../utils/requestFormatters'

const savedItems = ref([])
const isLoading = ref(true)
const errorMessage = ref('')
const alertMessage = ref('')
const alertType = ref('success')

const editingId = ref(null)
const editingNote = ref('')
const isUpdating = ref(false)

const deleteModal = reactive({
  show: false,
  item: null,
  deleting: false,
})

function showAlert(type, msg) {
  alertType.value = type
  alertMessage.value = msg
}

async function fetchSavedRequests() {
  isLoading.value = true
  errorMessage.value = ''
  try {
    savedItems.value = await savedRequestService.getSavedRequests()
  } catch (err) {
    errorMessage.value = err.message || 'Gagal memuat daftar request tersimpan.'
  } finally {
    isLoading.value = false
  }
}

function startEdit(item) {
  editingId.value = item.id
  editingNote.value = item.note || ''
}

function cancelEdit() {
  editingId.value = null
  editingNote.value = ''
}

async function saveEdit(item) {
  isUpdating.value = true
  try {
    const updated = await savedRequestService.updateSavedNote(item.id, editingNote.value)
    item.note = updated.note
    editingId.value = null
    editingNote.value = ''
    showAlert('success', 'Catatan request tersimpan berhasil diperbarui.')
  } catch (err) {
    showAlert('error', err.message || 'Gagal memperbarui catatan.')
  } finally {
    isUpdating.value = false
  }
}

function confirmDelete(item) {
  deleteModal.item = item
  deleteModal.show = true
}

async function executeDelete() {
  if (!deleteModal.item) return
  deleteModal.deleting = true
  try {
    await savedRequestService.deleteSavedRequest(deleteModal.item.id)
    savedItems.value = savedItems.value.filter((i) => i.id !== deleteModal.item.id)
    showAlert('success', 'Request berhasil dihapus dari daftar tersimpan.')
    deleteModal.show = false
    deleteModal.item = null
  } catch (err) {
    showAlert('error', err.message || 'Gagal menghapus request tersimpan.')
  } finally {
    deleteModal.deleting = false
  }
}

onMounted(fetchSavedRequests)
</script>

<style scoped>
.saved-page {
  padding: 28px 16px 48px;
}

.container {
  max-width: 1040px;
  margin: 0 auto;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  gap: 16px;
  flex-wrap: wrap;
  margin-bottom: 24px;
}

.eyebrow {
  display: inline-block;
  font-size: 12px;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.05em;
  color: #1d4ed8;
  margin-bottom: 4px;
}

.page-title {
  margin: 0 0 6px;
  font-size: 26px;
  font-weight: 800;
  color: #0F172A;
}

.page-subtitle {
  margin: 0;
  color: #4b5563;
  font-size: 14.5px;
}

.saved-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(340px, 1fr));
  gap: 18px;
}

.saved-card {
  background: #ffffff;
  border: 1px solid #E2E8F0;
  border-radius: 12px;
  padding: 20px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.card-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.badges {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.badge-category {
  background: #eff6ff;
  color: #1d4ed8;
  font-size: 12px;
  font-weight: 700;
  padding: 4px 10px;
  border-radius: 999px;
}

.badge-status {
  font-size: 12px;
  font-weight: 700;
  padding: 4px 10px;
  border-radius: 999px;
}

.status-open {
  background: #dcfce7;
  color: #166534;
}

.status-closed {
  background: #fee2e2;
  color: #991b1b;
}

.saved-time {
  font-size: 12.5px;
  color: #475569;
}

.card-title {
  margin: 0;
  font-size: 17.5px;
  font-weight: 700;
}

.title-link {
  color: #0F172A;
  text-decoration: none;
}

.title-link:hover {
  color: #1d4ed8;
}

.card-meta {
  margin: 0;
  font-size: 13.5px;
  color: #4b5563;
}

.price-text {
  color: #1e40af;
}

.note-box {
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  padding: 12px;
  flex: 1;
}

.note-box-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 6px;
}

.note-label {
  font-size: 12px;
  font-weight: 700;
  color: #475569;
  text-transform: uppercase;
}

.btn-inline-edit {
  background: none;
  border: none;
  color: #1d4ed8;
  font-size: 12.5px;
  font-weight: 600;
  cursor: pointer;
  padding: 0;
}

.note-content {
  margin: 0;
  font-size: 13.5px;
  color: #334155;
  white-space: pre-line;
  line-height: 1.5;
}

.note-textarea {
  width: 100%;
  padding: 8px 10px;
  border: 1px solid #cbd5e1;
  border-radius: 6px;
  font-size: 13.5px;
  margin-bottom: 8px;
}

.editor-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

.card-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-top: 10px;
  border-top: 1px solid #f3f4f6;
}

.btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  padding: 8px 14px;
  border-radius: 8px;
  font-size: 13.5px;
  font-weight: 600;
  border: 1px solid transparent;
  cursor: pointer;
  text-decoration: none;
}

.btn-sm {
  padding: 6px 10px;
  font-size: 12.5px;
}

.btn-primary {
  background: #1d4ed8;
  color: #ffffff;
}

.btn-secondary {
  background: #ffffff;
  color: #334155;
  border-color: #E2E8F0;
}

.btn-outline {
  background: #ffffff;
  color: #1d4ed8;
  border-color: #bfdbfe;
}

.btn-danger-outline {
  background: #ffffff;
  color: #dc2626;
  border-color: #fecaca;
}

.btn-danger {
  background: #dc2626;
  color: #ffffff;
}

.state-box {
  background: #ffffff;
  border: 1px solid #E2E8F0;
  border-radius: 12px;
  padding: 48px 24px;
  text-align: center;
  color: #4b5563;
}

.state-box h3 {
  margin: 0 0 8px;
  color: #0F172A;
}

.state-box p {
  margin: 0 0 16px;
  max-width: 440px;
  margin-left: auto;
  margin-right: auto;
}

.state-icon {
  font-size: 36px;
  margin-bottom: 10px;
}

.spinner {
  width: 32px;
  height: 32px;
  border: 3px solid #dbeafe;
  border-top-color: #1d4ed8;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
  margin: 0 auto 12px;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

.alert {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 16px;
  border-radius: 10px;
  margin-bottom: 18px;
  font-size: 14px;
}

.alert-success {
  background: #ecfdf5;
  border: 1px solid #a7f3d0;
  color: #065f46;
}

.alert-error {
  background: #fef2f2;
  border: 1px solid #fecaca;
  color: #991b1b;
}

.alert-close {
  background: none;
  border: none;
  font-size: 18px;
  cursor: pointer;
  color: inherit;
}

.modal-backdrop {
  position: fixed;
  inset: 0;
  background: rgba(17, 24, 39, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 16px;
  z-index: 100;
}

.modal-card {
  background: #ffffff;
  border-radius: 12px;
  padding: 24px;
  width: 100%;
  max-width: 440px;
}

.modal-card h3 {
  margin: 0 0 8px;
}

.modal-card p {
  margin: 0 0 18px;
  font-size: 14px;
  color: #4b5563;
}

.modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}
</style>
