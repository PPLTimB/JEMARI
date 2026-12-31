
<script setup>
import { ref, onMounted } from 'vue'
import applicationService from '../../services/applicationService'

const applications = ref([])
const isLoading = ref(true)
const errorMessage = ref('')
const successMessage = ref('')

const showEditModal = ref(false)
const selectedApplication = ref(null)
const isSaving = ref(false)

const editForm = ref({
  coverLetter: '',
  offeredPrice: '',
  estimatedDuration: 1
})

const formatRupiah = (value) => {
  return new Intl.NumberFormat('id-ID', {
    style: 'currency',
    currency: 'IDR',
    maximumFractionDigits: 0
  }).format(Number(value) || 0)
}

const formatDate = (value) => {
  if (!value) return '-'

  return new Date(value).toLocaleDateString('id-ID', {
    day: 'numeric',
    month: 'long',
    year: 'numeric'
  })
}

const statusLabel = (status) => {
  const labels = {
    PENDING: 'Menunggu',
    ACCEPTED: 'Diterima',
    REJECTED: 'Ditolak',
    WITHDRAWN: 'Ditarik'
  }

  return labels[status] || status
}

const fetchApplications = async () => {
  isLoading.value = true
  errorMessage.value = ''

  try {
    const response = await applicationService.getMyApplications()
    applications.value = response.data?.data || []
  } catch (error) {
    console.error('Gagal mengambil lamaran:', error)
    errorMessage.value =
      error.response?.data?.message ||
      'Gagal memuat daftar lamaran.'
  } finally {
    isLoading.value = false
  }
}

const openEditModal = (application) => {
  selectedApplication.value = application

  editForm.value = {
    coverLetter: application.coverLetter || '',
    offeredPrice: String(application.offeredPrice || ''),
    estimatedDuration: application.estimatedDuration || 1
  }

  showEditModal.value = true
  errorMessage.value = ''
  successMessage.value = ''
}

const saveApplication = async () => {
  if (!editForm.value.coverLetter.trim()) {
    errorMessage.value = 'Surat penawaran wajib diisi.'
    return
  }

  if (Number(editForm.value.offeredPrice) <= 0) {
    errorMessage.value = 'Harga penawaran harus lebih besar dari 0.'
    return
  }

  if (Number(editForm.value.estimatedDuration) < 1) {
    errorMessage.value = 'Estimasi minimal 1 hari.'
    return
  }

  isSaving.value = true
  errorMessage.value = ''

  try {
    await applicationService.updateApplication(
      selectedApplication.value.id,
      {
        coverLetter: editForm.value.coverLetter.trim(),
        offeredPrice: Number(editForm.value.offeredPrice),
        estimatedDuration: Number(editForm.value.estimatedDuration)
      }
    )

    showEditModal.value = false
    successMessage.value = 'Lamaran berhasil diperbarui.'
    await fetchApplications()
  } catch (error) {
    console.error('Gagal memperbarui lamaran:', error)
    errorMessage.value =
      error.response?.data?.message ||
      'Gagal memperbarui lamaran.'
  } finally {
    isSaving.value = false
  }
}

const withdrawApplication = async (application) => {
  const confirmed = window.confirm(
    `Yakin ingin menarik lamaran untuk "${application.requestTitle}"?`
  )

  if (!confirmed) return

  errorMessage.value = ''
  successMessage.value = ''

  try {
    await applicationService.withdrawApplication(application.id)

    successMessage.value = 'Lamaran berhasil ditarik.'
    await fetchApplications()
  } catch (error) {
    console.error('Gagal menarik lamaran:', error)
    errorMessage.value =
      error.response?.data?.message ||
      'Gagal menarik lamaran.'
  }
}

onMounted(fetchApplications)
</script>

<template>
  <main class="applications-page">
    <div class="page-container">
      <section class="page-heading">
        <span class="eyebrow">FREELANCER WORKSPACE</span>
        <h1>Lamaran Saya</h1>
        <p>Pantau dan kelola semua lamaran pekerjaan yang telah kamu kirim.</p>
      </section>

      <div v-if="successMessage" class="message success-message">
        {{ successMessage }}
      </div>

      <div v-if="errorMessage && !showEditModal" class="message error-message">
        {{ errorMessage }}
      </div>

      <div v-if="isLoading" class="state-card">
        Memuat daftar lamaran...
      </div>

      <div v-else-if="applications.length === 0" class="empty-state">
        <div class="empty-icon">📄</div>
        <h2>Belum Ada Lamaran</h2>
        <p>Kamu belum mengirim lamaran pekerjaan.</p>
        <router-link
          to="/freelancer/requests"
          class="primary-button"
        >
          Cari Pekerjaan
        </router-link>
      </div>

      <section v-else class="applications-list">
        <article
          v-for="application in applications"
          :key="application.id"
          class="application-card"
        >
          <div class="card-top">
            <div>
              <span class="application-number">
                LAMARAN #{{ application.id }}
              </span>

              <h2>{{ application.requestTitle || `Request #${application.requestId}` }}</h2>

              <p class="date-text">
                Diajukan {{ formatDate(application.createdAt) }}
              </p>
            </div>

            <span
              class="status-badge"
              :class="String(application.status).toLowerCase()"
            >
              {{ statusLabel(application.status) }}
            </span>
          </div>

          <div class="application-info">
            <div>
              <span>Harga Penawaran</span>
              <strong>{{ formatRupiah(application.offeredPrice) }}</strong>
            </div>

            <div>
              <span>Estimasi Pengerjaan</span>
              <strong>{{ application.estimatedDuration }} Hari</strong>
            </div>
          </div>

          <div class="cover-letter">
            <span>Surat Penawaran</span>
            <p>{{ application.coverLetter }}</p>
          </div>

          <div
            v-if="application.status === 'PENDING'"
            class="card-actions"
          >
            <button
              class="edit-button"
              @click="openEditModal(application)"
            >
              Edit Lamaran
            </button>

            <button
              class="withdraw-button"
              @click="withdrawApplication(application)"
            >
              Tarik Lamaran
            </button>
          </div>
        </article>
      </section>
    </div>

    <div
      v-if="showEditModal"
      class="modal-overlay"
      @click.self="showEditModal = false"
    >
      <section class="edit-modal">
        <h2>Edit Lamaran</h2>
        <p>Perbarui informasi penawaran pekerjaanmu.</p>

        <form @submit.prevent="saveApplication">
          <div class="form-group">
            <label>Surat Penawaran</label>
            <textarea
              v-model="editForm.coverLetter"
              rows="5"
              maxlength="5000"
              required
            ></textarea>
          </div>

          <div class="form-group">
            <label>Harga Penawaran (Rp)</label>
            <input
              v-model.number="editForm.offeredPrice"
              type="number"
              min="1"
              step="1"
              required
            />
          </div>

          <div class="form-group">
            <label>Estimasi Pengerjaan (Hari)</label>
            <input
              v-model.number="editForm.estimatedDuration"
              type="number"
              min="1"
              step="1"
              required
            />
          </div>

          <div v-if="errorMessage" class="message error-message">
            {{ errorMessage }}
          </div>

          <div class="modal-actions">
            <button
              type="button"
              class="cancel-button"
              @click="showEditModal = false"
            >
              Batal
            </button>

            <button
              type="submit"
              class="primary-button"
              :disabled="isSaving"
            >
              {{ isSaving ? 'Menyimpan...' : 'Simpan Perubahan' }}
            </button>
          </div>
        </form>
      </section>
    </div>
  </main>
</template>

<style scoped>
.applications-page {
  min-height: 100vh;
  background: #f5f7f6;
  padding: 42px 20px 70px;
  color: #26352f;
}

.page-container {
  max-width: 1000px;
  margin: 0 auto;
}

.page-heading {
  margin-bottom: 30px;
}

.eyebrow {
  color: #087653;
  font-size: 11px;
  font-weight: 800;
  letter-spacing: 1.5px;
}

.page-heading h1 {
  color: #174b39;
  font-size: 32px;
  margin: 8px 0;
}

.page-heading p,
.edit-modal > p {
  color: #718078;
  line-height: 1.6;
}

.applications-list {
  display: grid;
  gap: 20px;
}

.application-card,
.empty-state,
.state-card {
  background: white;
  border: 1px solid #e5ece8;
  border-radius: 15px;
  padding: 25px;
  box-shadow: 0 5px 20px rgba(25, 70, 50, 0.04);
}

.card-top {
  display: flex;
  justify-content: space-between;
  gap: 20px;
}

.application-number {
  color: #087653;
  font-size: 11px;
  font-weight: 800;
  letter-spacing: 1px;
}

.card-top h2 {
  color: #174b39;
  font-size: 20px;
  margin: 9px 0;
}

.date-text {
  color: #8a9690;
  font-size: 12px;
}

.status-badge {
  height: fit-content;
  border-radius: 20px;
  padding: 7px 13px;
  font-size: 12px;
  font-weight: 700;
  white-space: nowrap;
}

.pending {
  background: #fff4d9;
  color: #946200;
}

.accepted {
  background: #e5f5eb;
  color: #087653;
}

.rejected {
  background: #fdebea;
  color: #b42318;
}

.withdrawn {
  background: #edf0ef;
  color: #65736b;
}

.application-info {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 15px;
  margin: 22px 0;
  padding: 18px 0;
  border-top: 1px solid #edf1ef;
  border-bottom: 1px solid #edf1ef;
}

.application-info span,
.cover-letter > span {
  display: block;
  color: #829088;
  font-size: 12px;
  margin-bottom: 8px;
}

.application-info strong {
  color: #174b39;
}

.cover-letter p {
  color: #526159;
  line-height: 1.7;
  white-space: pre-line;
}

.card-actions {
  display: flex;
  gap: 10px;
  margin-top: 20px;
}

.card-actions button,
.modal-actions button,
.primary-button {
  border: none;
  border-radius: 8px;
  padding: 11px 17px;
  font-weight: 700;
  cursor: pointer;
  font-size: 13px;
  text-decoration: none;
}

.edit-button,
.primary-button {
  background: #087653;
  color: white;
}

.withdraw-button {
  background: #fff0ef;
  color: #b42318;
}

.empty-state,
.state-card {
  text-align: center;
  padding: 55px 20px;
}

.empty-icon {
  font-size: 40px;
}

.empty-state h2 {
  color: #174b39;
}

.empty-state p {
  color: #718078;
  margin-bottom: 25px;
}

.message {
  padding: 13px 15px;
  border-radius: 8px;
  margin-bottom: 20px;
  font-size: 13px;
}

.success-message {
  background: #e8f5ef;
  color: #087653;
}

.error-message {
  background: #fff1f0;
  color: #b42318;
}

.modal-overlay {
  position: fixed;
  inset: 0;
  background: rgba(15, 35, 25, 0.5);
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 20px;
  z-index: 1000;
}

.edit-modal {
  background: white;
  border-radius: 15px;
  padding: 28px;
  width: 100%;
  max-width: 550px;
  max-height: 90vh;
  overflow-y: auto;
}

.edit-modal h2 {
  color: #174b39;
  margin-top: 0;
}

.form-group {
  margin: 20px 0;
}

.form-group label {
  display: block;
  font-size: 13px;
  font-weight: 700;
  margin-bottom: 8px;
}

.form-group input,
.form-group textarea {
  width: 100%;
  box-sizing: border-box;
  border: 1px solid #dce6e0;
  border-radius: 8px;
  padding: 12px;
  font: inherit;
}

.form-group textarea {
  resize: vertical;
}

.modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

.cancel-button {
  background: #edf1ef;
  color: #526159;
}

.primary-button:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

@media (max-width: 600px) {
  .card-top {
    flex-direction: column;
  }

  .application-info {
    grid-template-columns: 1fr;
  }

  .card-actions {
    flex-direction: column;
  }
}
</style>
