<template>
  <div class="detail-page">
    <div class="container">
      <div class="top-nav">
        <router-link to="/freelancer/requests" class="back-link">
          &larr; Kembali ke Daftar Request
        </router-link>
        <router-link to="/freelancer/saved-requests" class="saved-nav-link">
          &#128278; Lihat Request Tersimpan
        </router-link>
      </div>

      <!-- Loading State -->
      <div v-if="isLoading" class="state-box">
        <div class="spinner"></div>
        <p>Memuat detail request...</p>
      </div>

      <!-- Error State -->
      <div v-else-if="errorMessage" class="state-box">
        <h3>Gagal Memuat Detail</h3>
        <p>{{ errorMessage }}</p>
        <button type="button" class="btn btn-primary" @click="fetchDetail">Muat Ulang</button>
      </div>

      <div v-else-if="request" class="detail-grid">
        <!-- Kolom Utama Detail Request -->
        <div class="main-col">
          <!-- Banner Peringatan Non-OPEN (UC-20 Alur Alternatif) -->
          <div v-if="!request.available" class="unavailable-banner">
            <strong>Request tidak lagi tersedia</strong>
            <span v-if="request.statusLabel">
              (Status saat ini: {{ request.statusLabel }}). Pengajuan lamaran baru telah dinonaktifkan.
            </span>
          </div>

          <!-- Notifikasi Aksi -->
          <div v-if="alertMessage" :class="['alert', alertType === 'error' ? 'alert-error' : 'alert-success']">
            <span>{{ alertMessage }}</span>
            <button type="button" class="alert-close" @click="alertMessage = ''">&times;</button>
          </div>

          <section class="card">
            <div class="card-badges">
              <span class="badge-category">{{ request.category || request.kategori }}</span>
              <span :class="['badge-status', `status-${String(request.status || '').toLowerCase()}`]">
                {{ request.statusLabel || request.status }}
              </span>
              <span :class="['badge-deadline', `deadline-${formatRemainingDays(request.deadline).variant}`]">
                &#9200; {{ formatRemainingDays(request.deadline).text }}
              </span>
            </div>

            <h1 class="detail-title">{{ request.title || request.judul }}</h1>

            <div class="meta-strip">
              <div class="meta-box">
                <span class="meta-label">Anggaran UMKM</span>
                <strong class="meta-price">{{ formatRupiah(request.budget || request.harga) }}</strong>
              </div>
              <div class="meta-box">
                <span class="meta-label">Tenggat Pengerjaan</span>
                <strong>{{ formatDateId(request.deadline) }}</strong>
              </div>
            </div>

            <div class="section-block">
              <h2 class="section-title">Deskripsi Kebutuhan</h2>
              <p class="desc-text">{{ request.description || request.deskripsi }}</p>
            </div>

            <!-- Galeri Foto Referensi + Lightbox -->
            <div class="section-block">
              <h2 class="section-title">Foto Referensi Produk</h2>
              <div v-if="referencePhotos.length === 0" class="empty-photos">
                UMKM belum melampirkan foto referensi pada request ini.
              </div>
              <div v-else class="photo-grid">
                <button
                  v-for="photo in referencePhotos"
                  :key="photo.id"
                  type="button"
                  class="photo-item"
                  @click="openLightbox(photo)"
                >
                  <img
                    :src="resolveAssetUrl(photo.photoUrl)"
                    :alt="photo.originalName || 'Foto referensi'"
                    class="photo-img"
                  />
                  <span class="photo-caption">{{ photo.originalName || 'Lihat foto' }}</span>
                </button>
              </div>
            </div>
          </section>

          <!-- Pertanyaan Klarifikasi (PBI-18 / JRI-31) -->
          <ClarificationQuestionsSection
            :request-id="request.id || requestId"
            :request-status="request.status"
            :request-owner-user-id="request.umkmUserId ?? null"
          />
        </div>

        <!-- Kolom Samping: Profil Singkat UMKM + Simpan & Catatan + Ajukan Diri -->
        <aside class="side-col">
          <!-- Profil Singkat UMKM (Mockup 4.5.10) -->
          <section class="card">
            <h2 class="section-title">Profil UMKM</h2>
            <div class="umkm-header">
              <img
                v-if="request.umkm?.logoUrl"
                :src="resolveAssetUrl(request.umkm.logoUrl)"
                alt="Logo UMKM"
                class="umkm-logo"
              />
              <div v-else class="umkm-avatar">
                {{ getInitials(request.umkm?.businessName || request.businessName) }}
              </div>
              <div>
                <h3 class="umkm-name">
                  {{ request.umkm?.businessName || request.businessName || 'UMKM JEMARI' }}
                </h3>
                <p class="umkm-meta">
                  {{ request.umkm?.category || 'Usaha Mikro & Kecil' }}
                  <span v-if="request.umkm?.businessScaleLabel">
                    &bull; {{ request.umkm.businessScaleLabel }}
                  </span>
                </p>
              </div>
            </div>
            <p v-if="request.umkm?.description" class="umkm-desc">
              {{ request.umkm.description }}
            </p>
          </section>

          <!-- Panel Simpan Request & Catatan Pribadi (FR-10) -->
          <section class="card">
            <h2 class="section-title">Simpan &amp; Catatan Pribadi</h2>

            <template v-if="!request.saved">
              <p class="panel-hint">
                Simpan request ini untuk memantau nanti dan tambahkan catatan pribadi Anda.
              </p>
              <textarea
                v-model="noteInput"
                rows="3"
                maxlength="2000"
                class="form-textarea"
                placeholder="Tulis catatan pribadi (opsional)..."
                :disabled="!request.available || isBusySave"
              ></textarea>
              <button
                type="button"
                class="btn btn-bookmark btn-full"
                :disabled="!request.available || isBusySave"
                @click="handleSave"
              >
                {{ isBusySave ? 'Menyimpan...' : '&#9734; Simpan Request' }}
              </button>
            </template>

            <template v-else>
              <div class="saved-badge-row">
                <span class="saved-pill">&#9733; Tersimpan di Daftar Anda</span>
              </div>

              <div v-if="!isEditingNote" class="note-preview">
                <p class="note-text">
                  {{ request.savedNote || 'Belum ada catatan pribadi.' }}
                </p>
                <div class="note-actions">
                  <button type="button" class="btn btn-secondary btn-sm" @click="startEditNote">
                    Ubah Catatan
                  </button>
                  <button
                    type="button"
                    class="btn btn-danger-outline btn-sm"
                    :disabled="isBusySave"
                    @click="handleRemoveSaved"
                  >
                    Hapus dari Tersimpan
                  </button>
                </div>
              </div>

              <div v-else class="note-edit-form">
                <textarea
                  v-model="noteInput"
                  rows="3"
                  maxlength="2000"
                  class="form-textarea"
                  placeholder="Perbarui catatan pribadi..."
                ></textarea>
                <div class="note-actions">
                  <button type="button" class="btn btn-secondary btn-sm" @click="cancelEditNote">
                    Batal
                  </button>
                  <button
                    type="button"
                    class="btn btn-primary btn-sm"
                    :disabled="isBusySave"
                    @click="handleUpdateNote"
                  >
                    {{ isBusySave ? 'Menyimpan...' : 'Simpan Catatan' }}
                  </button>
                </div>
              </div>
            </template>
          </section>

          <!-- Panel Ajukan Diri (Mockup 4.5.10 / UC-20) -->
          <section class="card">
            <h2 class="section-title">Ajukan Diri</h2>
            <p v-if="request.available" class="panel-hint">
              Request ini masih terbuka. Anda dapat mengajukan tawaran harga dan proposal pengerjaan (terhubung dengan alur lamaran PBI 19).
            </p>
            <p v-else class="panel-hint text-danger">
              Request tidak lagi tersedia. Anda tidak dapat mengajukan lamaran pada request ini.
            </p>

            <button
              type="button"
              class="btn btn-primary btn-full"
              :disabled="!request.available"
              @click="showApplyModal = true"
            >
              {{ request.available ? 'Ajukan Diri' : 'Request Tidak Lagi Tersedia' }}
            </button>
          </section>
        </aside>
      </div>
    </div>

    <!-- Modal Lightbox Foto Referensi -->
    <div v-if="lightboxPhoto" class="modal-backdrop" @click.self="lightboxPhoto = null">
      <div class="lightbox-card">
        <button type="button" class="lightbox-close" @click="lightboxPhoto = null">&times;</button>
        <img
          :src="resolveAssetUrl(lightboxPhoto.photoUrl)"
          :alt="lightboxPhoto.originalName || 'Foto referensi'"
          class="lightbox-img"
        />
        <p class="lightbox-caption">{{ lightboxPhoto.originalName }}</p>
      </div>
    </div>

    <!-- Modal Ajukan Diri Ringkas (Terintegrasi dengan Endpoint Lamaran PBI 19) -->
    <div v-if="showApplyModal" class="modal-backdrop" @click.self="showApplyModal = false">
      <div class="modal-card">
        <h3>Ajukan Lamaran Proyek</h3>
        <p class="modal-subtitle">
          Kirim tawaran untuk <strong>"{{ request?.title || request?.judul }}"</strong>.
        </p>
        <div class="form-group">
          <label class="filter-label">Tawaran Harga (Rp) *</label>
          <input
            v-model.number="applyForm.proposedBudget"
            type="number"
            min="1"
            class="filter-input"
            placeholder="Contoh: 300000"
          />
        </div>
        <div class="form-group">
          <label class="filter-label">Estimasi Pengerjaan (Hari) *</label>
          <input
            v-model.number="applyForm.estimatedDuration"
            type="number"
            min="1"
            step="1"
            class="filter-input"
            placeholder="Contoh: 14"
          />
        </div>
        <div class="form-group">
          <label class="filter-label">Proposal Singkat *</label>
          <textarea
            v-model="applyForm.proposal"
            rows="4"
            class="filter-input"
            placeholder="Jelaskan pendekatan kerja, estimasi durasi, dan pengalaman relevan..."
          ></textarea>
        </div>
        <p v-if="applyError" class="field-error">{{ applyError }}</p>
        <div class="modal-actions">
          <button type="button" class="btn btn-secondary" @click="showApplyModal = false">Batal</button>
          <button type="button" class="btn btn-primary" :disabled="isApplying" @click="submitApplication">
            {{ isApplying ? 'Mengirim...' : 'Kirim Lamaran' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { requestService } from '../../services/requestService'
import { savedRequestService } from '../../services/savedRequestService'
import applicationService from '../../services/applicationService'
import ClarificationQuestionsSection from '../../components/request/ClarificationQuestionsSection.vue'
import { formatRupiah, formatDateId, formatRemainingDays, resolveAssetUrl } from '../../utils/requestFormatters'

const route = useRoute()
const requestId = computed(() => route.params.id)

const request = ref(null)
const isLoading = ref(true)
const errorMessage = ref('')
const alertMessage = ref('')
const alertType = ref('success')

const noteInput = ref('')
const isEditingNote = ref(false)
const isBusySave = ref(false)
const lightboxPhoto = ref(null)

const showApplyModal = ref(false)
const isApplying = ref(false)
const applyError = ref('')
const applyForm = reactive({
  proposedBudget: '',
  estimatedDuration: 1,
  proposal: '',
})

const referencePhotos = computed(() => {
  return Array.isArray(request.value?.referencePhotos) ? request.value.referencePhotos : []
})

function getInitials(name) {
  if (!name) return 'UM'
  return String(name)
    .trim()
    .split(/\s+/)
    .slice(0, 2)
    .map((w) => w[0]?.toUpperCase() || '')
    .join('')
}

function showAlert(type, msg) {
  alertType.value = type
  alertMessage.value = msg
}

async function fetchDetail() {
  isLoading.value = true
  errorMessage.value = ''
  try {
    const data = await requestService.getOpenRequestDetail(requestId.value)
    request.value = data
    noteInput.value = data?.savedNote || ''
    if (data?.budget && !applyForm.proposedBudget) {
      applyForm.proposedBudget = Number(data.budget)
    }
  } catch (err) {
    errorMessage.value = err.message || 'Gagal memuat detail request.'
  } finally {
    isLoading.value = false
  }
}

function openLightbox(photo) {
  lightboxPhoto.value = photo
}

async function handleSave() {
  if (!request.value) return
  isBusySave.value = true
  try {
    const saved = await savedRequestService.saveRequest(request.value.id, noteInput.value)
    request.value.saved = true
    request.value.savedRequestId = saved.id
    request.value.savedNote = saved.note
    showAlert('success', 'Request berhasil disimpan ke daftar tersimpan Anda.')
  } catch (err) {
    showAlert('error', err.message || 'Gagal menyimpan request.')
  } finally {
    isBusySave.value = false
  }
}

function startEditNote() {
  noteInput.value = request.value?.savedNote || ''
  isEditingNote.value = true
}

function cancelEditNote() {
  noteInput.value = request.value?.savedNote || ''
  isEditingNote.value = false
}

async function handleUpdateNote() {
  if (!request.value?.savedRequestId) return
  isBusySave.value = true
  try {
    const updated = await savedRequestService.updateSavedNote(request.value.savedRequestId, noteInput.value)
    request.value.savedNote = updated.note
    isEditingNote.value = false
    showAlert('success', 'Catatan pribadi berhasil diperbarui.')
  } catch (err) {
    showAlert('error', err.message || 'Gagal memperbarui catatan.')
  } finally {
    isBusySave.value = false
  }
}

async function handleRemoveSaved() {
  if (!request.value?.savedRequestId) return
  isBusySave.value = true
  try {
    await savedRequestService.deleteSavedRequest(request.value.savedRequestId)
    request.value.saved = false
    request.value.savedRequestId = null
    request.value.savedNote = null
    noteInput.value = ''
    isEditingNote.value = false
    showAlert('success', 'Request berhasil dihapus dari daftar tersimpan.')
  } catch (err) {
    showAlert('error', err.message || 'Gagal menghapus request tersimpan.')
  } finally {
    isBusySave.value = false
  }
}

async function submitApplication() {
  applyError.value = ''
  if (!applyForm.proposedBudget || Number(applyForm.proposedBudget) <= 0) {
    applyError.value = 'Tawaran harga harus lebih besar dari 0.'
    return
  }
  if (!applyForm.proposal || !applyForm.proposal.trim()) {
    applyError.value = 'Proposal singkat wajib diisi.'
    return
  }
  if (!Number.isInteger(Number(applyForm.estimatedDuration)) || Number(applyForm.estimatedDuration) < 1) {
    applyError.value = 'Estimasi durasi minimal 1 hari.'
    return
  }

  isApplying.value = true
  try {
    await applicationService.createApplication({
      requestId: Number(request.value.id),
      offeredPrice: Number(applyForm.proposedBudget),
      estimatedDuration: Number(applyForm.estimatedDuration),
      coverLetter: applyForm.proposal.trim(),
    })
    showApplyModal.value = false
    showAlert('success', 'Lamaran Anda berhasil dikirim ke UMKM.')
  } catch (err) {
    applyError.value = err.response?.data?.message || err.message || 'Gagal mengirim lamaran.'
  } finally {
    isApplying.value = false
  }
}

onMounted(fetchDetail)
</script>

<style scoped>
.detail-page {
  padding: 28px 16px 48px;
}

.container {
  max-width: 1120px;
  margin: 0 auto;
}

.top-nav {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 18px;
}

.back-link,
.saved-nav-link {
  color: #1d4ed8;
  text-decoration: none;
  font-weight: 600;
  font-size: 14px;
}

.detail-grid {
  display: grid;
  grid-template-columns: 1fr 340px;
  gap: 24px;
  align-items: start;
}

@media (max-width: 900px) {
  .detail-grid {
    grid-template-columns: 1fr;
  }
}

.card {
  background: #ffffff;
  border: 1px solid #E2E8F0;
  border-radius: 12px;
  padding: 22px;
  margin-bottom: 18px;
}

.unavailable-banner {
  background: #fef2f2;
  border: 1px solid #fca5a5;
  color: #991b1b;
  padding: 14px 18px;
  border-radius: 10px;
  margin-bottom: 16px;
  font-size: 14px;
}

.card-badges {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;
}

.badge-category {
  background: #eff6ff;
  color: #1d4ed8;
  padding: 4px 10px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 700;
}

.badge-status {
  padding: 4px 10px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 700;
  background: #E2E8F0;
  color: #334155;
}

.status-open {
  background: #dcfce7;
  color: #166534;
}

.status-closed,
.status-in_progress {
  background: #fee2e2;
  color: #991b1b;
}

.badge-deadline {
  padding: 4px 10px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 600;
}

.deadline-normal {
  background: #ecfdf5;
  color: #047857;
}

.deadline-urgent {
  background: #fef3c7;
  color: #b45309;
}

.deadline-expired {
  background: #fee2e2;
  color: #b91c1c;
}

.detail-title {
  margin: 0 0 16px;
  font-size: 24px;
  font-weight: 800;
  color: #0F172A;
}

.meta-strip {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 12px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
  padding: 14px 16px;
  margin-bottom: 20px;
}

.meta-label {
  display: block;
  font-size: 12px;
  color: #475569;
  margin-bottom: 2px;
}

.meta-price {
  font-size: 18px;
  color: #1e40af;
}

.section-block {
  margin-top: 20px;
}

.section-title {
  margin: 0 0 10px;
  font-size: 15.5px;
  font-weight: 700;
  color: #0F172A;
}

.desc-text {
  margin: 0;
  white-space: pre-line;
  line-height: 1.65;
  color: #334155;
  font-size: 14.5px;
}

.empty-photos {
  padding: 16px;
  background: #f9fafb;
  border: 1px dashed #E2E8F0;
  border-radius: 8px;
  color: #475569;
  font-size: 13.5px;
}

.photo-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(140px, 1fr));
  gap: 12px;
}

.photo-item {
  border: 1px solid #E2E8F0;
  border-radius: 8px;
  padding: 6px;
  background: #ffffff;
  cursor: pointer;
  text-align: left;
}

.photo-item:hover {
  border-color: #2563eb;
}

.photo-img {
  width: 100%;
  height: 110px;
  object-fit: cover;
  border-radius: 6px;
  display: block;
}

.photo-caption {
  display: block;
  margin-top: 6px;
  font-size: 12px;
  color: #4b5563;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.umkm-header {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 10px;
}

.umkm-logo {
  width: 48px;
  height: 48px;
  border-radius: 10px;
  object-fit: cover;
  border: 1px solid #E2E8F0;
}

.umkm-avatar {
  width: 48px;
  height: 48px;
  border-radius: 10px;
  background: #dbeafe;
  color: #1d4ed8;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 800;
}

.umkm-name {
  margin: 0 0 2px;
  font-size: 15.5px;
  font-weight: 700;
}

.umkm-meta {
  margin: 0;
  font-size: 12.5px;
  color: #475569;
}

.umkm-desc {
  margin: 8px 0 0;
  font-size: 13.5px;
  color: #4b5563;
  line-height: 1.5;
}

.panel-hint {
  margin: 0 0 12px;
  font-size: 13.5px;
  color: #4b5563;
  line-height: 1.45;
}

.text-danger {
  color: #b91c1c;
}

.form-textarea,
.filter-input {
  width: 100%;
  padding: 9px 11px;
  border: 1px solid #E2E8F0;
  border-radius: 8px;
  font-size: 14px;
  margin-bottom: 10px;
}

.saved-badge-row {
  margin-bottom: 10px;
}

.saved-pill {
  display: inline-block;
  background: #fef3c7;
  color: #92400e;
  padding: 4px 10px;
  border-radius: 999px;
  font-size: 12.5px;
  font-weight: 700;
}

.note-preview {
  background: #f9fafb;
  border: 1px solid #E2E8F0;
  border-radius: 8px;
  padding: 12px;
}

.note-text {
  margin: 0 0 12px;
  font-size: 13.5px;
  color: #334155;
  white-space: pre-line;
}

.note-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  padding: 9px 14px;
  border-radius: 8px;
  font-size: 13.5px;
  font-weight: 600;
  border: 1px solid transparent;
  cursor: pointer;
}

.btn-sm {
  padding: 6px 10px;
  font-size: 12.5px;
}

.btn-full {
  width: 100%;
}

.btn-primary {
  background: #1d4ed8;
  color: #ffffff;
}

.btn-primary:disabled {
  background: #9ca3af;
  cursor: not-allowed;
}

.btn-secondary {
  background: #ffffff;
  color: #334155;
  border-color: #E2E8F0;
}

.btn-bookmark {
  background: #eff6ff;
  color: #1d4ed8;
  border-color: #bfdbfe;
}

.btn-bookmark:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.btn-danger-outline {
  background: #ffffff;
  color: #dc2626;
  border-color: #fecaca;
}

.state-box {
  background: #ffffff;
  border: 1px solid #E2E8F0;
  border-radius: 12px;
  padding: 48px 24px;
  text-align: center;
  color: #4b5563;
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
  margin-bottom: 16px;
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
  background: rgba(17, 24, 39, 0.6);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 16px;
  z-index: 100;
}

.lightbox-card {
  position: relative;
  background: #ffffff;
  padding: 16px;
  border-radius: 12px;
  max-width: 760px;
  width: 100%;
  text-align: center;
}

.lightbox-close {
  position: absolute;
  top: 8px;
  right: 12px;
  background: none;
  border: none;
  font-size: 26px;
  cursor: pointer;
  color: #334155;
}

.lightbox-img {
  max-width: 100%;
  max-height: 75vh;
  border-radius: 8px;
}

.lightbox-caption {
  margin: 10px 0 0;
  font-size: 13.5px;
  color: #4b5563;
}

.modal-card {
  background: #ffffff;
  border-radius: 12px;
  padding: 24px;
  width: 100%;
  max-width: 480px;
}

.modal-subtitle {
  margin: 0 0 16px;
  font-size: 14px;
  color: #4b5563;
}

.filter-label {
  display: block;
  font-size: 13px;
  font-weight: 600;
  color: #334155;
  margin-bottom: 6px;
}

.field-error {
  color: #dc2626;
  font-size: 13px;
  margin: 0 0 10px;
}

.modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}
</style>
