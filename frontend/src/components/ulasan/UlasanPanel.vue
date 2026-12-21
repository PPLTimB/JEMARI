<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import {
  getAuthToken,
  getCurrentUserRole,
  projectReviewService,
} from '../../services/projectReviewService'
import {
  MAX_RATING,
  formatReviewDate,
  mapBackendFieldErrors,
} from './ulasanValidation'
import StarRating from './StarRating.vue'
import UlasanForm from './UlasanForm.vue'
import UlasanKonfirmasiHapusModal from './UlasanKonfirmasiHapusModal.vue'

const props = defineProps({
  projectId: {
    type: [String, Number],
    required: true,
  },
})

const router = useRouter()

const isLoading = ref(true)
const loadError = ref('')
const loadErrorStatus = ref(0)

const statusData = ref(null)
const isCreateFormOpen = ref(false)
const isEditing = ref(false)

const isSubmitting = ref(false)
const formFieldErrors = ref({})
const formGeneralError = ref('')
const actionError = ref('')
const successMessage = ref('')

const itemToDelete = ref(null)
const isDeleting = ref(false)

const isReviewed = computed(() => Boolean(statusData.value?.reviewed && statusData.value?.review))
const reviewData = computed(() => statusData.value?.review || null)

function clearFeedback() {
  successMessage.value = ''
  formGeneralError.value = ''
  formFieldErrors.value = {}
  actionError.value = ''
}

function navigateBackToProjects() {
  if (window.history.length > 1) {
    router.back()
  } else {
    router.push('/umkm/pesanan')
  }
}

async function loadReviewStatus() {
  const token = getAuthToken()
  if (!token) {
    loadError.value = 'Anda belum masuk. Silakan login terlebih dahulu dengan akun UMKM.'
    loadErrorStatus.value = 401
    isLoading.value = false
    return
  }

  const role = getCurrentUserRole()
  if (role && role !== 'UMKM') {
    loadError.value = 'Halaman rating dan ulasan proyek hanya tersedia untuk akun UMKM.'
    loadErrorStatus.value = 403
    isLoading.value = false
    return
  }

  isLoading.value = true
  loadError.value = ''
  loadErrorStatus.value = 0

  try {
    const res = await projectReviewService.getReviewByProject(props.projectId)
    statusData.value = res
    if (res?.reviewed) {
      isCreateFormOpen.value = false
    }
  } catch (err) {
    loadErrorStatus.value = err.status || 0
    loadError.value = err.message || 'Gagal memuat status ulasan proyek.'
  } finally {
    isLoading.value = false
  }
}

function openCreateForm() {
  if (isReviewed.value) return
  clearFeedback()
  isCreateFormOpen.value = true
}

function cancelCreateForm() {
  clearFeedback()
  isCreateFormOpen.value = false
  navigateBackToProjects()
}

async function handleCreateSubmit({ rating, comment }) {
  clearFeedback()
  isSubmitting.value = true

  try {
    const res = await projectReviewService.createReview(props.projectId, { rating, comment })
    isCreateFormOpen.value = false
    await loadReviewStatus()
    successMessage.value = res?.message || 'Ulasan proyek berhasil disimpan.'
  } catch (err) {
    if (err.status === 409) {
      isCreateFormOpen.value = false
      await loadReviewStatus()
      actionError.value = err.message || 'Proyek ini sudah pernah diberi ulasan.'
      return
    }

    const mapped = mapBackendFieldErrors(err.errors)
    formFieldErrors.value = mapped
    if (!mapped.rating && !mapped.comment) {
      formGeneralError.value = err.message || 'Gagal menyimpan ulasan proyek.'
    } else if (err.message && err.message !== 'Validasi input gagal') {
      formGeneralError.value = err.message
    }
  } finally {
    isSubmitting.value = false
  }
}

function startEdit() {
  clearFeedback()
  isEditing.value = true
}

function cancelEdit() {
  clearFeedback()
  isEditing.value = false
}

async function handleUpdateSubmit({ rating, comment }) {
  if (!reviewData.value?.id) return
  clearFeedback()
  isSubmitting.value = true

  try {
    const res = await projectReviewService.updateReview(reviewData.value.id, { rating, comment })
    isEditing.value = false
    await loadReviewStatus()
    successMessage.value = res?.message || 'Ulasan proyek berhasil diperbarui.'
  } catch (err) {
    const mapped = mapBackendFieldErrors(err.errors)
    formFieldErrors.value = mapped
    if (!mapped.rating && !mapped.comment) {
      formGeneralError.value = err.message || 'Gagal memperbarui ulasan proyek.'
    } else if (err.message && err.message !== 'Validasi input gagal') {
      formGeneralError.value = err.message
    }
  } finally {
    isSubmitting.value = false
  }
}

function openDeleteModal() {
  clearFeedback()
  itemToDelete.value = reviewData.value
}

async function confirmDelete() {
  if (!itemToDelete.value?.id) return
  isDeleting.value = true
  clearFeedback()

  try {
    const res = await projectReviewService.deleteReview(itemToDelete.value.id)
    itemToDelete.value = null
    isEditing.value = false
    await loadReviewStatus()
    successMessage.value = res?.message || 'Ulasan proyek berhasil dihapus.'
  } catch (err) {
    itemToDelete.value = null
    actionError.value = err.message || 'Gagal menghapus ulasan proyek.'
  } finally {
    isDeleting.value = false
  }
}

function goToLogin() {
  router.push({
    path: '/login',
    query: { redirect: `/umkm/pesanan/${props.projectId}/ulasan` },
  })
}

watch(
  () => props.projectId,
  () => {
    clearFeedback()
    isCreateFormOpen.value = false
    isEditing.value = false
    itemToDelete.value = null
    loadReviewStatus()
  }
)

onMounted(() => {
  loadReviewStatus()
})
</script>

<template>
  <div class="ulasan-panel" data-testid="ulasan-panel">
    <!-- Loading State -->
    <div v-if="isLoading" class="state-box" data-testid="loading-state" role="status">
      <div class="spinner" aria-hidden="true"></div>
      <p>Memuat informasi ulasan proyek...</p>
    </div>

    <!-- Error Load State (401 / 403 / 404 / Jaringan) -->
    <div
      v-else-if="loadError"
      class="state-box state-error alert-error"
      data-testid="alert-error"
      role="alert"
    >
      <h2 class="state-title">Tidak Dapat Memuat Halaman Ulasan</h2>
      <p class="state-message">{{ loadError }}</p>
      <div class="state-actions">
        <button
          v-if="loadErrorStatus === 401"
          type="button"
          class="btn-primary"
          data-testid="btn-masuk"
          @click="goToLogin"
        >
          Masuk Sekarang
        </button>
        <button
          type="button"
          class="btn-retry"
          data-testid="btn-coba-lagi"
          @click="loadReviewStatus"
        >
          Coba lagi
        </button>
      </div>
    </div>

    <!-- Main Content -->
    <template v-else>
      <div v-if="successMessage" class="alert-success" data-testid="alert-success" role="status">
        {{ successMessage }}
      </div>

      <div v-if="actionError" class="alert-error" data-testid="alert-error" role="alert">
        {{ actionError }}
      </div>

      <!-- Status & Aksi Beri Rating -->
      <section class="panel-card">
        <div class="status-header">
          <div>
            <h2 class="section-title">Status Ulasan Proyek</h2>
            <p class="status-desc">
              {{
                isReviewed
                  ? 'Proyek ini sudah diberi rating dan ulasan.'
                  : 'Anda dapat memberikan rating bintang dan ulasan setelah proyek selesai.'
              }}
            </p>
          </div>

          <button
            type="button"
            class="btn-beri-rating"
            data-testid="btn-beri-rating"
            :disabled="isReviewed"
            :aria-disabled="isReviewed"
            @click="openCreateForm"
          >
            Beri Rating
          </button>
        </div>

        <p v-if="isReviewed" class="reviewed-note" data-testid="reviewed-note">
          Tombol Beri Rating dinonaktifkan karena proyek ini sudah pernah diberi ulasan.
        </p>
      </section>

      <!-- Formulir Tambah Ulasan (ketika belum diulas dan Beri Rating diklik) -->
      <section v-if="!isReviewed && isCreateFormOpen" class="panel-card">
        <h2 class="section-title">Beri Rating &amp; Ulasan</h2>
        <UlasanForm
          submit-label="Kirim"
          submitting-label="Mengirim..."
          :is-submitting="isSubmitting"
          :server-field-errors="formFieldErrors"
          :server-general-error="formGeneralError"
          @submit="handleCreateSubmit"
          @cancel="cancelCreateForm"
        />
      </section>

      <!-- Kartu Ulasan Tersimpan (ketika sudah diulas) -->
      <section v-if="isReviewed" class="panel-card">
        <div class="list-header">
          <h2 class="section-title">Ulasan Anda</h2>
          <span class="status-badge">Sudah Diulas</span>
        </div>

        <article v-if="!isEditing" class="ulasan-item" data-testid="ulasan-item">
          <div class="item-top">
            <div class="item-rating">
              <StarRating :model-value="reviewData.rating" readonly size="sm" />
              <span class="rating-text">{{ reviewData.rating }} / {{ MAX_RATING }}</span>
            </div>

            <div class="item-dates">
              <span class="date-label">Dibuat: {{ formatReviewDate(reviewData.createdAt) }}</span>
              <span
                v-if="reviewData.updatedAt && reviewData.updatedAt !== reviewData.createdAt"
                class="date-sub"
              >
                Diperbarui: {{ formatReviewDate(reviewData.updatedAt) }}
              </span>
            </div>
          </div>

          <p class="comment-text">{{ reviewData.comment }}</p>

          <div class="item-actions">
            <button
              type="button"
              class="btn-ubah-ulasan"
              data-testid="btn-ubah-ulasan"
              @click="startEdit"
            >
              Ubah
            </button>
            <button
              type="button"
              class="btn-hapus-ulasan"
              data-testid="btn-hapus-ulasan"
              @click="openDeleteModal"
            >
              Hapus
            </button>
          </div>
        </article>

        <!-- Form Edit Ulasan -->
        <UlasanForm
          v-else
          :initial-rating="reviewData.rating"
          :initial-comment="reviewData.comment"
          submit-label="Simpan Perubahan"
          submitting-label="Menyimpan..."
          :is-submitting="isSubmitting"
          :server-field-errors="formFieldErrors"
          :server-general-error="formGeneralError"
          @submit="handleUpdateSubmit"
          @cancel="cancelEdit"
        />
      </section>
    </template>

    <!-- Dialog Konfirmasi Hapus -->
    <UlasanKonfirmasiHapusModal
      :is-open="Boolean(itemToDelete)"
      :review-item="itemToDelete"
      :is-loading="isDeleting"
      @close="itemToDelete = null"
      @confirm="confirmDelete"
    />
  </div>
</template>

<style scoped>
.ulasan-panel {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.panel-card {
  background-color: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 12px;
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.section-title {
  margin: 0;
  font-size: 16px;
  font-weight: 700;
  color: #0f172a;
}

.status-header {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.status-desc {
  margin: 4px 0 0;
  font-size: 13.5px;
  color: #4b5563;
  line-height: 1.45;
}

.reviewed-note {
  margin: 0;
  padding: 10px 12px;
  border-radius: 8px;
  background-color: #f8fafc;
  border: 1px solid #e2e8f0;
  font-size: 13px;
  color: #475569;
}

.btn-beri-rating {
  min-height: 44px;
  padding: 10px 18px;
  border-radius: 10px;
  font-size: 14px;
  font-weight: 600;
  background-color: #2563eb;
  color: #ffffff;
  border: none;
  cursor: pointer;
}

.btn-beri-rating:hover:not(:disabled) {
  background-color: #1d4ed8;
}

.btn-beri-rating:disabled {
  background-color: #cbd5e1;
  color: #64748b;
  cursor: not-allowed;
}

.list-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.status-badge {
  font-size: 12px;
  font-weight: 700;
  padding: 4px 10px;
  border-radius: 9999px;
  background-color: #ecfdf5;
  color: #047857;
  border: 1px solid #a7f3d0;
}

.ulasan-item {
  border: 1px solid #e5e7eb;
  border-radius: 10px;
  padding: 14px;
  display: flex;
  flex-direction: column;
  gap: 12px;
  background-color: #f9fafb;
}

.item-top {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
}

.item-rating {
  display: flex;
  align-items: center;
  gap: 8px;
}

.rating-text {
  font-size: 13.5px;
  font-weight: 700;
  color: #92400e;
}

.item-dates {
  display: flex;
  flex-direction: column;
  gap: 2px;
  text-align: right;
}

.date-label {
  font-size: 12.5px;
  font-weight: 600;
  color: #374151;
}

.date-sub {
  font-size: 12px;
  color: #6b7280;
}

.comment-text {
  margin: 0;
  font-size: 14.5px;
  line-height: 1.6;
  color: #111827;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}

.item-actions {
  display: flex;
  gap: 10px;
}

.btn-ubah-ulasan,
.btn-hapus-ulasan {
  min-height: 44px;
  padding: 9px 16px;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
}

.btn-ubah-ulasan {
  background-color: #eff6ff;
  color: #1d4ed8;
  border: 1px solid #bfdbfe;
}

.btn-ubah-ulasan:hover {
  background-color: #dbeafe;
}

.btn-hapus-ulasan {
  background-color: #fef2f2;
  color: #dc2626;
  border: 1px solid #fecaca;
}

.btn-hapus-ulasan:hover {
  background-color: #fee2e2;
}

.alert-success {
  padding: 12px 14px;
  border-radius: 10px;
  background-color: #ecfdf5;
  border: 1px solid #a7f3d0;
  color: #047857;
  font-size: 14px;
  font-weight: 600;
  line-height: 1.45;
}

.alert-error {
  margin: 0;
  padding: 11px 13px;
  border-radius: 8px;
  background-color: #fef2f2;
  border: 1px solid #fecaca;
  color: #b91c1c;
  font-size: 13.5px;
  font-weight: 500;
}

.state-box {
  background-color: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 12px;
  padding: 28px 18px;
  text-align: center;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
  color: #4b5563;
}

.state-error {
  border-color: #fecaca;
  background-color: #fef2f2;
}

.state-title {
  margin: 0;
  font-size: 16px;
  font-weight: 700;
  color: #991b1b;
}

.state-message {
  margin: 0;
  font-size: 14px;
  color: #7f1d1d;
  line-height: 1.5;
}

.state-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 6px;
  width: 100%;
  justify-content: center;
}

.btn-primary,
.btn-retry {
  min-height: 44px;
  padding: 10px 18px;
  border-radius: 10px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
}

.btn-primary {
  background-color: #2563eb;
  color: #ffffff;
  border: none;
}

.btn-retry {
  background-color: #ffffff;
  color: #1d4ed8;
  border: 1px solid #93c5fd;
}

.spinner {
  width: 28px;
  height: 28px;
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
  .panel-card {
    padding: 20px;
  }
}
</style>
