<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import {
  getAuthToken,
  getCurrentUserRole,
  revisionRequestService,
} from '../../services/revisionRequestService'
import {
  MAX_REVISION_NOTES_LENGTH,
  mapBackendFieldErrors,
  validateRevisionNotes,
} from './revisiValidation'
import RevisiStatusCard from './RevisiStatusCard.vue'
import RevisiDaftarItem from './RevisiDaftarItem.vue'
import RevisiKonfirmasiTarikModal from './RevisiKonfirmasiTarikModal.vue'

const props = defineProps({
  pesananId: {
    type: [String, Number],
    required: true,
  },
})

const router = useRouter()

const isLoading = ref(true)
const loadError = ref('')
const loadErrorStatus = ref(0)

const statusData = ref(null)
const revisionList = ref([])

// State formulir Ajukan Revisi
const notesInput = ref('')
const isSubmitting = ref(false)
const submitFieldErrors = ref({})
const submitGeneralError = ref('')
const successMessage = ref('')

// State Ubah Catatan
const updatingId = ref(null)
const editFieldErrors = ref({})
const editGeneralErrors = ref({})

// State Tarik Permintaan
const itemToWithdraw = ref(null)
const isWithdrawing = ref(false)

const canSubmit = computed(() => Boolean(statusData.value?.canRequest) && !isSubmitting.value)
const displayedCreateNotesError = computed(() => submitFieldErrors.value.notes || '')

function clearBanners() {
  successMessage.value = ''
  submitGeneralError.value = ''
  editGeneralErrors.value = {}
}

async function loadAll() {
  const token = getAuthToken()
  if (!token) {
    loadError.value = 'Anda belum masuk. Silakan login terlebih dahulu dengan akun UMKM.'
    loadErrorStatus.value = 401
    isLoading.value = false
    return
  }

  const role = getCurrentUserRole()
  if (role && role !== 'UMKM') {
    loadError.value = 'Halaman pengajuan revisi hanya tersedia untuk akun UMKM.'
    loadErrorStatus.value = 403
    isLoading.value = false
    return
  }

  isLoading.value = true
  loadError.value = ''
  loadErrorStatus.value = 0

  try {
    const [statusRes, listRes] = await Promise.all([
      revisionRequestService.getRevisionStatus(props.pesananId),
      revisionRequestService.getRevisionsByOrder(props.pesananId),
    ])
    statusData.value = statusRes
    revisionList.value = Array.isArray(listRes) ? listRes : []
  } catch (err) {
    loadErrorStatus.value = err.status || 0
    loadError.value = err.message || 'Gagal memuat data pengajuan revisi.'
  } finally {
    isLoading.value = false
  }
}

async function handleCreateSubmit() {
  clearBanners()
  submitFieldErrors.value = {}

  if (!statusData.value?.canRequest) {
    submitGeneralError.value = 'Pengajuan revisi tidak tersedia untuk kondisi pesanan saat ini.'
    return
  }

  const check = validateRevisionNotes(notesInput.value)
  if (!check.valid) {
    submitFieldErrors.value = { notes: check.message }
    return
  }

  isSubmitting.value = true
  try {
    await revisionRequestService.createRevision(props.pesananId, check.normalized)
    notesInput.value = ''
    await loadAll()
    successMessage.value =
      'Permintaan revisi berhasil dikirim. Kuota revisi berkurang satu dan freelancer sudah diberi tahu.'
  } catch (err) {
    const mapped = mapBackendFieldErrors(err.errors)
    submitFieldErrors.value = mapped
    if (!mapped.notes && !mapped.status && !mapped.quota) {
      submitGeneralError.value = err.message || 'Gagal mengirim permintaan revisi.'
    } else if (!mapped.notes && err.message && err.message !== 'Validasi input gagal') {
      submitGeneralError.value = err.message
    }
  } finally {
    isSubmitting.value = false
  }
}

async function handleSaveEdit({ id, notes, onSuccess }) {
  clearBanners()
  updatingId.value = id
  editFieldErrors.value = {}
  editGeneralErrors.value = {}

  try {
    await revisionRequestService.updateRevision(id, notes)
    if (typeof onSuccess === 'function') {
      onSuccess()
    }
    await loadAll()
    successMessage.value = 'Catatan permintaan revisi berhasil diperbarui.'
  } catch (err) {
    const mapped = mapBackendFieldErrors(err.errors)
    editFieldErrors.value = { [id]: mapped }
    if (!mapped.notes) {
      editGeneralErrors.value = {
        [id]: err.message || 'Gagal memperbarui catatan revisi.',
      }
    }
  } finally {
    updatingId.value = null
  }
}

function handleCancelEdit(id) {
  if (editFieldErrors.value[id]) {
    const nextFields = { ...editFieldErrors.value }
    delete nextFields[id]
    editFieldErrors.value = nextFields
  }
  if (editGeneralErrors.value[id]) {
    const nextGeneral = { ...editGeneralErrors.value }
    delete nextGeneral[id]
    editGeneralErrors.value = nextGeneral
  }
}

function openWithdrawModal(item) {
  clearBanners()
  itemToWithdraw.value = item
}

async function confirmWithdraw() {
  if (!itemToWithdraw.value) return
  isWithdrawing.value = true
  clearBanners()

  try {
    await revisionRequestService.withdrawRevision(itemToWithdraw.value.id)
    itemToWithdraw.value = null
    await loadAll()
    successMessage.value = 'Permintaan revisi berhasil ditarik.'
  } catch (err) {
    itemToWithdraw.value = null
    submitGeneralError.value = err.message || 'Gagal menarik permintaan revisi.'
  } finally {
    isWithdrawing.value = false
  }
}

function goToLogin() {
  router.push({
    path: '/login',
    query: { redirect: `/umkm/pesanan/${props.pesananId}/revisi` },
  })
}

watch(
  () => props.pesananId,
  () => {
    clearBanners()
    submitFieldErrors.value = {}
    notesInput.value = ''
    loadAll()
  }
)

onMounted(() => {
  loadAll()
})
</script>

<template>
  <div class="revisi-panel">
    <!-- Loading State -->
    <div v-if="isLoading" class="state-box" role="status">
      <div class="spinner" aria-hidden="true"></div>
      <p>Memuat informasi revisi pesanan...</p>
    </div>

    <!-- Error Load State (401 / 403 / 404 / Jaringan) -->
    <div v-else-if="loadError" class="state-box state-error" role="alert">
      <h2 class="state-title">Tidak Dapat Memuat Halaman Revisi</h2>
      <p class="state-message">{{ loadError }}</p>
      <div class="state-actions">
        <button
          v-if="loadErrorStatus === 401"
          type="button"
          class="btn-primary"
          @click="goToLogin"
        >
          Masuk Sekarang
        </button>
        <button type="button" class="btn-retry" @click="loadAll">
          Coba lagi
        </button>
      </div>
    </div>

    <!-- Main Content -->
    <template v-else>
      <div v-if="successMessage" class="alert-success" role="status">
        {{ successMessage }}
      </div>

      <!-- Status Kuota & Kelayakan -->
      <RevisiStatusCard :status-data="statusData" />

      <!-- Formulir Ajukan Revisi -->
      <section class="panel-card">
        <h2 class="section-title">Ajukan Revisi</h2>

        <form class="create-form" @submit.prevent="handleCreateSubmit" novalidate>
          <label for="create-revision-notes" class="form-label">Catatan Perbaikan</label>
          <textarea
            id="create-revision-notes"
            v-model="notesInput"
            rows="4"
            :maxlength="MAX_REVISION_NOTES_LENGTH"
            class="form-textarea"
            :class="{ 'has-error': Boolean(displayedCreateNotesError) }"
            placeholder="Jelaskan bagian hasil kerja yang perlu diperbaiki..."
            :disabled="!statusData?.canRequest || isSubmitting"
          />

          <div class="input-meta">
            <span v-if="displayedCreateNotesError" class="field-error" role="alert">
              {{ displayedCreateNotesError }}
            </span>
            <span v-else class="field-hint">
              Jelaskan detail perbaikan secara ringkas dan jelas.
            </span>
            <span class="char-counter">
              {{ notesInput.length }} / {{ MAX_REVISION_NOTES_LENGTH }}
            </span>
          </div>

          <p v-if="submitFieldErrors.status" class="field-error" role="alert">
            {{ submitFieldErrors.status }}
          </p>
          <p v-if="submitFieldErrors.quota" class="field-error" role="alert">
            {{ submitFieldErrors.quota }}
          </p>
          <p v-if="submitGeneralError" class="alert-error" role="alert">
            {{ submitGeneralError }}
          </p>

          <button type="submit" class="btn-submit" :disabled="!canSubmit">
            {{ isSubmitting ? 'Mengirim...' : 'Kirim' }}
          </button>
        </form>
      </section>

      <!-- Daftar Permintaan Revisi -->
      <section class="panel-card">
        <div class="list-header">
          <h2 class="section-title">Daftar Permintaan Revisi</h2>
          <span class="count-pill">{{ revisionList.length }}</span>
        </div>

        <div v-if="revisionList.length === 0" class="empty-box">
          Belum ada permintaan revisi
        </div>

        <div v-else class="revisi-list">
          <RevisiDaftarItem
            v-for="item in revisionList"
            :key="item.id"
            :item="item"
            :is-updating="updatingId === item.id"
            :edit-field-error="editFieldErrors[item.id]?.notes || ''"
            :edit-general-error="editGeneralErrors[item.id] || ''"
            @save-edit="handleSaveEdit"
            @cancel-edit="handleCancelEdit(item.id)"
            @request-withdraw="openWithdrawModal"
          />
        </div>
      </section>
    </template>

    <!-- Dialog Konfirmasi Tarik -->
    <RevisiKonfirmasiTarikModal
      :is-open="Boolean(itemToWithdraw)"
      :revision-item="itemToWithdraw"
      :is-loading="isWithdrawing"
      @close="itemToWithdraw = null"
      @confirm="confirmWithdraw"
    />
  </div>
</template>

<style scoped>
.revisi-panel {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.panel-card {
  background-color: #ffffff;
  border: 1px solid #E2E8F0;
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

.create-form {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.form-label {
  font-size: 13.5px;
  font-weight: 600;
  color: #334155;
}

.form-textarea {
  width: 100%;
  padding: 12px;
  border: 1px solid #cbd5e1;
  border-radius: 10px;
  font-family: inherit;
  font-size: 14.5px;
  line-height: 1.5;
  color: #0f172a;
  background-color: #ffffff;
  resize: vertical;
}

.form-textarea:focus {
  outline: none;
  border-color: #2563eb;
  box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.12);
}

.form-textarea.has-error {
  border-color: #dc2626;
}

.form-textarea:disabled {
  background-color: #f3f4f6;
  color: #475569;
  cursor: not-allowed;
}

.input-meta {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 8px;
  font-size: 12.5px;
}

.field-hint,
.char-counter {
  color: #475569;
  flex-shrink: 0;
}

.field-hint {
  flex-shrink: 1;
}

.field-error {
  margin: 0;
  color: #dc2626;
  font-size: 13px;
  font-weight: 600;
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

.btn-submit,
.btn-primary,
.btn-retry {
  min-height: 44px;
  padding: 11px 18px;
  border-radius: 10px;
  font-size: 14.5px;
  font-weight: 600;
  cursor: pointer;
}

.btn-submit,
.btn-primary {
  background-color: #2563eb;
  color: #ffffff;
  border: none;
}

.btn-submit:hover:not(:disabled),
.btn-primary:hover:not(:disabled) {
  background-color: #1d4ed8;
}

.btn-submit:disabled {
  background-color: #cbd5e1;
  color: #64748b;
  cursor: not-allowed;
}

.btn-retry {
  background-color: #ffffff;
  color: #1d4ed8;
  border: 1px solid #93c5fd;
}

.btn-retry:hover {
  background-color: #eff6ff;
}

.list-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.count-pill {
  font-size: 12px;
  font-weight: 700;
  padding: 3px 10px;
  border-radius: 9999px;
  background-color: #f3f4f6;
  color: #334155;
}

.empty-box {
  padding: 24px 12px;
  text-align: center;
  font-size: 14px;
  color: #475569;
  background-color: #f9fafb;
  border: 1px dashed #E2E8F0;
  border-radius: 10px;
}

.revisi-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.state-box {
  background-color: #ffffff;
  border: 1px solid #E2E8F0;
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

  .btn-submit {
    align-self: flex-end;
    min-width: 160px;
  }
}
</style>
