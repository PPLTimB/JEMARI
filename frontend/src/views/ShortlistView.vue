
<template>
  <div class="shortlist-page">
    <div class="page-header">
      <div>
        <h1>Shortlist Saya</h1>
        <p>Daftar freelancer yang telah kamu simpan untuk dipertimbangkan.</p>
      </div>
      <span class="total-badge">{{ shortlists.length }} Kandidat</span>
    </div>

    <div v-if="loading" class="state-message">
      Memuat daftar shortlist...
    </div>

    <div v-else-if="errorMessage" class="state-message error">
      {{ errorMessage }}
      <button @click="loadShortlists">Coba Lagi</button>
    </div>

    <div v-else-if="shortlists.length === 0" class="empty-state">
      <h3>Belum Ada Kandidat</h3>
      <p>Freelancer yang kamu tambahkan ke shortlist akan muncul di sini.</p>
      <RouterLink to="/request-saya" class="back-button">
        Lihat Request Saya
      </RouterLink>
    </div>

    <div v-else class="shortlist-list">
      <div
        v-for="item in shortlists"
        :key="item.shortlistId"
        class="shortlist-card"
      >
        <div class="card-header">
          <div class="freelancer-avatar">
            {{ getInitial(item.freelancerName) }}
          </div>

          <div class="freelancer-info">
            <h3>{{ item.freelancerName }}</h3>
            <p>{{ item.headline || 'Freelancer' }}</p>
            <span class="location">
              {{ item.city || 'Lokasi belum tersedia' }}
              <template v-if="item.province">
                , {{ item.province }}
              </template>
            </span>
          </div>

          <span class="status-badge">Dalam Shortlist</span>
        </div>

        <div class="card-content">
          <div class="info-group">
            <label>Request</label>
            <p>{{ item.requestTitle }}</p>
          </div>

          <div class="info-group">
            <label>Keterangan Lamaran</label>
            <p>{{ item.coverLetter || 'Tidak ada keterangan.' }}</p>
          </div>

          <div class="info-group">
            <label>Tanggal Melamar</label>
            <p>{{ formatDate(item.appliedAt) }}</p>
          </div>

          <div class="info-group">
            <label>Tanggal Ditambahkan ke Shortlist</label>
            <p>{{ formatDate(item.createdAt) }}</p>
          </div>

          <div class="notes-section">
            <label>Catatan UMKM</label>

            <div v-if="editingId === item.shortlistId">
              <textarea
                v-model="draftNotes"
                rows="3"
                placeholder="Tulis catatan mengenai freelancer ini..."
              ></textarea>

              <div class="action-buttons">
                <button
                  class="save-button"
                  :disabled="saving"
                  @click="saveNotes(item)"
                >
                  {{ saving ? 'Menyimpan...' : 'Simpan Catatan' }}
                </button>

                <button
                  class="cancel-button"
                  @click="cancelEdit"
                >
                  Batal
                </button>
              </div>
            </div>

            <div v-else>
              <p class="notes-text">
                {{ item.notes || 'Belum ada catatan.' }}
              </p>

              <button
                class="edit-button"
                @click="startEdit(item)"
              >
                {{ item.notes ? 'Ubah Catatan' : 'Tambah Catatan' }}
              </button>
            </div>
          </div>
        </div>

        <div class="card-footer">
          <button
            class="detail-button"
            @click="showDetail(item)"
          >
            Lihat Detail
          </button>

          <button
            v-if="item.applicationId"
            class="select-button"
            @click="selectApplicant(item.applicationId)"
          >
            Pilih Pelamar
          </button>

          <button
            class="delete-button"
            :disabled="deletingId === item.shortlistId"
            @click="removeShortlist(item)"
          >
            {{ deletingId === item.shortlistId ? 'Menghapus...' : 'Hapus Shortlist' }}
          </button>
        </div>

        <div
          v-if="detailId === item.shortlistId"
          class="detail-panel"
        >
          <h4>Detail Kandidat</h4>
          <p><strong>Nama:</strong> {{ item.freelancerName }}</p>
          <p><strong>Headline:</strong> {{ item.headline || '-' }}</p>
          <p><strong>Kota:</strong> {{ item.city || '-' }}</p>
          <p><strong>Provinsi:</strong> {{ item.province || '-' }}</p>
          <p><strong>Request:</strong> {{ item.requestTitle }}</p>
          <p><strong>Cover Letter:</strong> {{ item.coverLetter || '-' }}</p>

          <button
            class="cancel-button"
            @click="detailId = null"
          >
            Tutup Detail
          </button>
        </div>
      </div>
    </div>

    <div v-if="successMessage" class="success-message">
      {{ successMessage }}
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { shortlistService } from '../services/shortlistService'

const shortlists = ref([])
const loading = ref(false)
const saving = ref(false)
const deletingId = ref(null)

const errorMessage = ref('')
const successMessage = ref('')

const editingId = ref(null)
const draftNotes = ref('')
const detailId = ref(null)

async function loadShortlists() {
  loading.value = true
  errorMessage.value = ''

  try {
    const result = await shortlistService.getMyShortlists()

    shortlists.value = Array.isArray(result?.data)
      ? result.data
      : []

  } catch (error) {
    console.error('Gagal memuat shortlist:', error)
    errorMessage.value = error.message || 'Gagal memuat daftar shortlist.'
  } finally {
    loading.value = false
  }
}

function getInitial(name) {
  return name ? name.charAt(0).toUpperCase() : 'F'
}

function formatDate(dateString) {
  if (!dateString) return '-'

  return new Date(dateString).toLocaleDateString('id-ID', {
    day: 'numeric',
    month: 'long',
    year: 'numeric',
  })
}

function startEdit(item) {
  editingId.value = item.shortlistId
  draftNotes.value = item.notes || ''
}

function cancelEdit() {
  editingId.value = null
  draftNotes.value = ''
}

async function saveNotes(item) {
  saving.value = true
  successMessage.value = ''

  try {
    await shortlistService.updateNotes(
      item.shortlistId,
      draftNotes.value
    )

    item.notes = draftNotes.value
    editingId.value = null
    draftNotes.value = ''

    successMessage.value = 'Catatan berhasil diperbarui.'
  } catch (error) {
    console.error('Gagal memperbarui catatan:', error)
    alert(error.message || 'Gagal memperbarui catatan.')
  } finally {
    saving.value = false
  }
}

function showDetail(item) {
  detailId.value =
    detailId.value === item.shortlistId
      ? null
      : item.shortlistId
}

function selectApplicant(applicationId) {
  window.location.href = `/umkm/select-applicant/${applicationId}`
}

async function removeShortlist(item) {
  const confirmed = window.confirm(
    `Apakah kamu yakin ingin menghapus ${item.freelancerName} dari shortlist?`
  )

  if (!confirmed) return

  deletingId.value = item.shortlistId
  successMessage.value = ''

  try {
    await shortlistService.deleteShortlist(item.shortlistId)

    shortlists.value = shortlists.value.filter(
      candidate => candidate.shortlistId !== item.shortlistId
    )

    successMessage.value = 'Kandidat berhasil dihapus dari shortlist.'
  } catch (error) {
    console.error('Gagal menghapus shortlist:', error)
    alert(error.message || 'Gagal menghapus shortlist.')
  } finally {
    deletingId.value = null
  }
}

onMounted(() => {
  loadShortlists()
})
</script>

<style scoped>
.shortlist-page {
  max-width: 1000px;
  margin: 40px auto;
  padding: 0 24px;
  color: #243247;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  margin-bottom: 28px;
}

.page-header h1 {
  margin: 0 0 8px;
  font-size: 28px;
}

.page-header p {
  margin: 0;
  color: #718096;
}

.total-badge,
.status-badge {
  background: #e8f1ff;
  color: #2563eb;
  padding: 8px 14px;
  border-radius: 20px;
  font-size: 13px;
  font-weight: 600;
  white-space: nowrap;
}

.shortlist-list {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.shortlist-card {
  background: white;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  padding: 24px;
  box-shadow: 0 3px 12px rgba(0, 0, 0, 0.04);
}

.card-header {
  display: flex;
  align-items: center;
  gap: 16px;
  padding-bottom: 20px;
  border-bottom: 1px solid #edf0f5;
}

.freelancer-avatar {
  width: 52px;
  height: 52px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #dbeafe;
  color: #2563eb;
  font-size: 22px;
  font-weight: 700;
}

.freelancer-info {
  flex: 1;
}

.freelancer-info h3 {
  margin: 0 0 5px;
}

.freelancer-info p,
.freelancer-info .location {
  margin: 0;
  color: #718096;
  font-size: 13px;
}

.freelancer-info .location {
  display: block;
  margin-top: 4px;
}

.card-content {
  padding: 20px 0;
}

.info-group {
  margin-bottom: 18px;
}

.info-group label,
.notes-section label {
  display: block;
  color: #718096;
  font-size: 13px;
  font-weight: 600;
  margin-bottom: 6px;
}

.info-group p,
.notes-text {
  margin: 0;
  line-height: 1.6;
}

.notes-section {
  padding: 16px;
  background: #f8fafc;
  border-radius: 8px;
}

.notes-section textarea {
  width: 100%;
  box-sizing: border-box;
  padding: 12px;
  border: 1px solid #cbd5e1;
  border-radius: 8px;
  font: inherit;
  resize: vertical;
}

.action-buttons,
.card-footer {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  margin-top: 14px;
}

button,
.back-button {
  border: none;
  border-radius: 7px;
  padding: 10px 16px;
  cursor: pointer;
  font-weight: 600;
  font-size: 13px;
}

button:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.detail-button,
.back-button {
  display: inline-block;
  background: #2563eb;
  color: white;
  text-decoration: none;
}

.select-button {
  display: inline-block;
  background: #16a34a;
  color: white;
  text-decoration: none;
}

.save-button {
  background: #16a34a;
  color: white;
}

.cancel-button {
  background: #e2e8f0;
  color: #334155;
}

.delete-button {
  background: #fee2e2;
  color: #dc2626;
}

.detail-panel {
  margin-top: 18px;
  padding: 18px;
  background: #f8fafc;
  border-radius: 8px;
}

.detail-panel h4 {
  margin-top: 0;
}

.state-message,
.empty-state {
  padding: 40px 20px;
  text-align: center;
  background: white;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
}

.error {
  color: #dc2626;
}

.empty-state p {
  color: #718096;
  margin-bottom: 20px;
}

.success-message {
  margin-top: 18px;
  padding: 14px;
  background: #dcfce7;
  color: #166534;
  border-radius: 8px;
}

@media (max-width: 600px) {
  .page-header {
    align-items: flex-start;
    flex-direction: column;
  }

  .card-header {
    flex-wrap: wrap;
  }

  .status-badge {
    margin-left: 68px;
  }

  .shortlist-card {
    padding: 18px;
  }
}
</style>
