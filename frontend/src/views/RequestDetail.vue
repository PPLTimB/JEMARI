
<template>
  <div class="detail-page">
    <div class="container">

      <!-- Navigasi Kembali -->
      <router-link to="/request-saya" class="back-link">
        &larr; Kembali ke Request Saya
      </router-link>

      <!-- Loading State -->
      <div v-if="isLoading" class="loading-state">
        <div class="spinner"></div>
        <p>Memuat detail request...</p>
      </div>

      <!-- Error State -->
      <div v-else-if="errorMessage" class="alert alert-error">
        {{ errorMessage }}
      </div>

      <!-- Detail Request Card -->
      <div v-else-if="request" class="detail-card">

        <!-- Status Header & Stepper -->
        <div class="status-header">
          <div>
            <span
              class="badge-status"
              :class="`status-${request.status?.toLowerCase()}`"
            >
              {{
                request.statusLabel ||
                (request.status === 'OPEN' ? 'Dibuka' : request.status)
              }}
            </span>
          </div>

          <div class="header-actions" v-if="request.status === 'OPEN'">
            <router-link
              :to="`/request/edit/${request.id}`"
              class="btn btn-secondary"
            >
              Ubah Request
            </router-link>

            <button class="btn btn-danger-outline" @click="tutupRequest">
              Tutup Request
            </button>
          </div>
        </div>

        <!-- Stepper 3 Tahap Visual -->
        <div class="stepper-box">
          <div :class="['step-item', isDone('OPEN') ? 'active' : '']">
            <span class="step-num">1</span>
            <span class="step-text">Dibuka</span>
          </div>

          <div
            class="step-divider"
            :class="{ active: isLineDone(2) }"
          ></div>

          <div
            :class="['step-item', isDone('IN_PROGRESS') ? 'active' : '']"
          >
            <span class="step-num">2</span>
            <span class="step-text">Diproses</span>
          </div>

          <div
            class="step-divider"
            :class="{ active: isLineDone(3) }"
          ></div>

          <div :class="['step-item', isDone('COMPLETED') ? 'active' : '']">
            <span class="step-num">3</span>
            <span class="step-text">
              {{ request.status === 'CLOSED' ? 'Ditutup' : 'Selesai' }}
            </span>
          </div>
        </div>

        <!-- Judul & Kategori -->
        <div class="main-info">
          <div class="meta-tags">
            <span class="tag-category">
              {{ request.kategori || request.category }}
            </span>

            <span class="meta-date">
              &#128197; Batas Waktu:
              <strong>{{ formatDate(request.deadline) }}</strong>
            </span>
          </div>

          <h1 class="request-title">
            {{ request.judul || request.title }}
          </h1>
        </div>

        <!-- Highlight Anggaran -->
        <div class="budget-banner">
          <div class="budget-col">
            <span class="budget-label">Ekspektasi Anggaran UMKM</span>
            <span class="budget-value">
              {{ formatRupiah(request.harga || request.budget) }}
            </span>
          </div>

          <div
            class="budget-col"
            v-if="request.pelamarCount !== undefined"
          >
            <span class="budget-label">Total Pelamar Freelancer</span>
            <span class="budget-value pelamar-text">
              &#128101; {{ request.pelamarCount }} Orang
            </span>
          </div>
        </div>

        <!-- Deskripsi Kebutuhan -->
        <div class="section-block">
          <h3 class="section-title">Deskripsi Kebutuhan:</h3>

          <div class="desc-content">
            {{ request.deskripsi || request.description }}
          </div>
        </div>

        <!-- Daftar Pelamar Freelancer - PBI 21 -->
        <div class="section-block applicant-section">
          <h3 class="section-title">
            Daftar Pelamar Freelancer ({{ pelamarList.length }})
          </h3>

          <!-- Loading Pelamar -->
          <div v-if="isLoadingApplicants" class="loading-state">
            <div class="spinner"></div>
            <p>Memuat daftar pelamar...</p>
          </div>

          <!-- Error Pelamar -->
          <div v-else-if="applicantError" class="alert alert-error">
            {{ applicantError }}

            <button
              class="btn btn-secondary btn-sm"
              @click="loadApplicants"
            >
              Coba Lagi
            </button>
          </div>

          <!-- Pelamar Kosong -->
          <div
            v-else-if="pelamarList.length === 0"
            class="empty-pelamar"
          >
            <p>
              Belum ada freelancer yang mengajukan lamaran pada request ini.
            </p>
          </div>

          <!-- Daftar Pelamar -->
          <div v-else class="pelamar-grid">
            <div
              v-for="pelamar in pelamarList"
              :key="pelamar.applicationId"
              class="pelamar-card"
            >
              <div class="pelamar-info">
                <strong>
                  {{ pelamar.freelancerName || 'Freelancer' }}
                </strong>

                <span class="pelamar-bid">
                  Tanggal Melamar:
                  {{ formatDate(pelamar.appliedAt) }}
                </span>

                <span
                  v-if="pelamar.coverLetter"
                  class="pelamar-bid"
                >
                  {{ pelamar.coverLetter }}
                </span>
              </div>

              <button
                class="btn btn-primary btn-sm"
                :disabled="
                  isLoadingShortlists ||
                  isAddingToShortlist(pelamar.applicationId) ||
                  isAlreadyShortlisted(pelamar.applicationId)
                "
                @click="addToShortlist(pelamar)"
              >
                {{
                  isLoadingShortlists
                    ? 'Memeriksa...'
                    : isAlreadyShortlisted(pelamar.applicationId)
                      ? 'Sudah di Shortlist'
                      : isAddingToShortlist(pelamar.applicationId)
                        ? 'Menambahkan...'
                        : 'Tambah ke Shortlist'
                }}
              </button>
            </div>
          </div>

          <!-- Error Status Shortlist -->
          <p v-if="shortlistStatusError" class="shortlist-warning">
            {{ shortlistStatusError }}
          </p>

          <!-- Notifikasi Berhasil -->
          <p v-if="shortlistMessage" class="shortlist-success">
            {{ shortlistMessage }}
          </p>
        </div>

        <!-- Pertanyaan Klarifikasi (PBI-18 / JRI-31) -->
        <ClarificationQuestionsSection
          :request-id="request.id || requestId"
          :request-status="request.status"
          :request-owner-user-id="request.umkmUserId ?? null"
        />

      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { requestService } from '../services/requestService'
import { shortlistService } from '../services/shortlistService'
import ClarificationQuestionsSection from '../components/request/ClarificationQuestionsSection.vue'

const route = useRoute()
const requestId = route.params.id

const request = ref(null)
const isLoading = ref(true)
const errorMessage = ref('')

// Data pelamar dari backend
const pelamarList = ref([])
const isLoadingApplicants = ref(false)
const applicantError = ref('')
const shortlistMessage = ref('')
const shortlistStatusError = ref('')
const isLoadingShortlists = ref(true)

// Menyimpan application ID yang sedang dan sudah ditambahkan
const addingApplicationIds = ref(new Set())
const shortlistedApplicationIds = ref(new Set())

// Memuat detail request, daftar pelamar, dan status shortlist
onMounted(async () => {
  isLoading.value = true

  try {
    request.value = await requestService.getRequestById(requestId)

    await Promise.all([
      loadApplicants(),
      loadShortlists(),
    ])
  } catch (err) {
    errorMessage.value = err.message
  } finally {
    isLoading.value = false
  }
})

// Mengambil daftar pelamar dari backend
async function loadApplicants() {
  isLoadingApplicants.value = true
  applicantError.value = ''

  try {
    const result = await shortlistService.getApplicants(requestId)

    const applicants = Array.isArray(result)
      ? result
      : Array.isArray(result?.data)
        ? result.data
        : Array.isArray(result?.applicants)
          ? result.applicants
          : []

    pelamarList.value = applicants
  } catch (err) {
    applicantError.value = err.message
  } finally {
    isLoadingApplicants.value = false
  }
}

// Mengambil daftar shortlist yang sudah tersimpan di backend
async function loadShortlists() {
  isLoadingShortlists.value = true
  shortlistStatusError.value = ''

  try {
    const result = await shortlistService.getMyShortlists()

    const shortlists = Array.isArray(result)
      ? result
      : Array.isArray(result?.data)
        ? result.data
        : []

    const savedIds = new Set(
      shortlists
        .map(item => String(item.applicationId))
        .filter(id => id !== 'undefined' && id !== 'null')
    )

    shortlistedApplicationIds.value = savedIds
  } catch (err) {
    shortlistStatusError.value =
      'Status shortlist belum berhasil dimuat. Silakan refresh halaman.'

    console.error('Gagal memuat status shortlist:', err)
  } finally {
    isLoadingShortlists.value = false
  }
}

// Memeriksa apakah pelamar sedang ditambahkan
function isAddingToShortlist(applicationId) {
  return addingApplicationIds.value.has(String(applicationId))
}

// Memeriksa apakah pelamar sudah masuk shortlist
function isAlreadyShortlisted(applicationId) {
  return shortlistedApplicationIds.value.has(String(applicationId))
}

// Menambahkan pelamar ke shortlist
async function addToShortlist(pelamar) {
  const applicationId = pelamar.applicationId

  if (
    !applicationId ||
    isAlreadyShortlisted(applicationId) ||
    isLoadingShortlists.value
  ) {
    return
  }

  shortlistMessage.value = ''

  const updatedIds = new Set(addingApplicationIds.value)
  updatedIds.add(String(applicationId))
  addingApplicationIds.value = updatedIds

  try {
    await shortlistService.addToShortlist(applicationId)

    const shortlisted = new Set(shortlistedApplicationIds.value)
    shortlisted.add(String(applicationId))
    shortlistedApplicationIds.value = shortlisted

    shortlistMessage.value =
      `${pelamar.freelancerName || 'Freelancer'} berhasil ditambahkan ke shortlist.`

  } catch (err) {
    // Sinkronisasi ulang jika kandidat ternyata sudah tersimpan
    await loadShortlists()

    if (isAlreadyShortlisted(applicationId)) {
      shortlistMessage.value =
        `${pelamar.freelancerName || 'Freelancer'} sudah ada di shortlist.`
    } else {
      alert('Gagal menambahkan ke shortlist: ' + err.message)
    }
  } finally {
    const updated = new Set(addingApplicationIds.value)
    updated.delete(String(applicationId))
    addingApplicationIds.value = updated
  }
}

// Logika status stepper
function isDone(step) {
  if (!request.value) return false

  const s = request.value.status

  if (s === 'OPEN') return step === 'OPEN'
  if (s === 'IN_PROGRESS') {
    return step === 'OPEN' || step === 'IN_PROGRESS'
  }
  if (s === 'COMPLETED') return true
  if (s === 'CLOSED') {
    return step === 'OPEN' || step === 'CLOSED'
  }

  return false
}

function isLineDone(line) {
  if (!request.value) return false

  const s = request.value.status

  if (line === 2) {
    return s === 'IN_PROGRESS' || s === 'COMPLETED'
  }

  if (line === 3) {
    return s === 'COMPLETED'
  }

  return false
}

// Format Rupiah
function formatRupiah(num) {
  if (!num) return 'Rp 0'

  return 'Rp ' + Number(num).toLocaleString('id-ID')
}

// Format tanggal
function formatDate(dateStr) {
  if (!dateStr) return '-'

  try {
    const d = new Date(dateStr)

    return d.toLocaleDateString('id-ID', {
      year: 'numeric',
      month: 'long',
      day: 'numeric',
    })
  } catch {
    return dateStr
  }
}

// Menutup request
async function tutupRequest() {
  if (
    confirm(
      'Tutup lowongan request ini? Freelancer tidak akan dapat melamar lagi.',
    )
  ) {
    try {
      await requestService.closeRequest(requestId)

      request.value = await requestService.getRequestById(requestId)

      alert('Request berhasil ditutup!')
    } catch (err) {
      alert('Gagal menutup request: ' + err.message)
    }
  }
}
</script>

<style scoped>
.detail-page {
  padding: 32px 16px 64px 16px;
  background-color: #f9fafb;
  min-height: calc(100vh - 65px);
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif;
}

.container {
  max-width: 800px;
  margin: 0 auto;
}

.back-link {
  display: inline-block;
  margin-bottom: 16px;
  color: #4b5563;
  text-decoration: none;
  font-size: 14px;
  font-weight: 500;
}

.back-link:hover {
  color: #1d4ed8;
}

.detail-card {
  background-color: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 12px;
  padding: 32px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.05);
}

.status-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  flex-wrap: wrap;
  gap: 12px;
}

.badge-status {
  display: inline-block;
  padding: 6px 14px;
  border-radius: 9999px;
  font-size: 13px;
  font-weight: 700;
}

.status-open {
  background-color: #ecfdf5;
  color: #065f46;
  border: 1px solid #a7f3d0;
}

.status-in_progress {
  background-color: #fffbeb;
  color: #b45309;
  border: 1px solid #fde68a;
}

.status-completed {
  background-color: #f0fdf4;
  color: #166534;
  border: 1px solid #bbf7d0;
}

.status-closed {
  background-color: #f1f5f9;
  color: #475569;
  border: 1px solid #cbd5e1;
}

.header-actions {
  display: flex;
  gap: 8px;
}

/* Stepper Box */
.stepper-box {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background-color: #f8fafc;
  border: 1px solid #f1f5f9;
  border-radius: 10px;
  padding: 14px 20px;
  margin-bottom: 28px;
}

.step-item {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #94a3b8;
  font-size: 14px;
  font-weight: 500;
}

.step-num {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  background-color: #e2e8f0;
  color: #64748b;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: 700;
}

.step-item.active {
  color: #1d4ed8;
  font-weight: 700;
}

.step-item.active .step-num {
  background-color: #2563eb;
  color: #ffffff;
}

.step-divider {
  flex: 1;
  height: 2px;
  background-color: #e2e8f0;
  margin: 0 16px;
}

.step-divider.active {
  background-color: #2563eb;
}

/* Main Info */
.main-info {
  margin-bottom: 24px;
}

.meta-tags {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 8px;
  flex-wrap: wrap;
}

.tag-category {
  background-color: #eff6ff;
  color: #1d4ed8;
  font-size: 12px;
  font-weight: 600;
  padding: 4px 10px;
  border-radius: 6px;
}

.meta-date {
  font-size: 13px;
  color: #6b7280;
}

.request-title {
  margin: 0;
  font-size: 24px;
  font-weight: 800;
  color: #111827;
  line-height: 1.3;
}

/* Budget Banner */
.budget-banner {
  background-color: #eff6ff;
  border: 1px solid #dbeafe;
  border-radius: 10px;
  padding: 16px 20px;
  display: flex;
  justify-content: space-between;
  margin-bottom: 28px;
  flex-wrap: wrap;
  gap: 16px;
}

.budget-col {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.budget-label {
  font-size: 12px;
  text-transform: uppercase;
  color: #1e40af;
  font-weight: 600;
  letter-spacing: 0.5px;
}

.budget-value {
  font-size: 22px;
  font-weight: 800;
  color: #1e3a8a;
}

.pelamar-text {
  color: #0369a1;
}

/* Section Blocks */
.section-block {
  margin-bottom: 28px;
}

.section-title {
  font-size: 16px;
  font-weight: 700;
  color: #111827;
  margin: 0 0 10px 0;
}

.desc-content {
  background-color: #f9fafb;
  border: 1px solid #f3f4f6;
  border-radius: 8px;
  padding: 16px;
  color: #374151;
  line-height: 1.6;
  font-size: 14px;
  white-space: pre-wrap;
}

/* Pelamar Section */
.applicant-section {
  border-top: 1px solid #f3f4f6;
  padding-top: 24px;
}

.pelamar-grid {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.pelamar-card {
  display: flex;
  justify-content: space-between;
  align-items: center;
  background-color: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  padding: 12px 16px;
  gap: 12px;
}

.pelamar-info {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}

.pelamar-bid {
  font-size: 12px;
  color: #6b7280;
}

.empty-pelamar {
  padding: 16px;
  text-align: center;
  background-color: #f9fafb;
  border-radius: 8px;
  color: #6b7280;
  font-size: 14px;
}

/* Tombol */
.btn {
  padding: 8px 16px;
  font-size: 14px;
  font-weight: 600;
  border-radius: 8px;
  cursor: pointer;
  text-decoration: none;
  border: 1px solid transparent;
  transition: all 0.2s;
}

.btn-sm {
  padding: 6px 12px;
  font-size: 12px;
}

.btn-primary {
  background-color: #2563eb;
  color: #ffffff;
}

.btn-primary:hover {
  background-color: #1d4ed8;
}

.btn-secondary {
  background-color: #f3f4f6;
  color: #374151;
  border-color: #d1d5db;
}

.btn-secondary:hover {
  background-color: #e5e7eb;
}

.btn-danger-outline {
  background-color: #ffffff;
  color: #dc2626;
  border-color: #fecaca;
}

.btn-danger-outline:hover {
  background-color: #fee2e2;
}

.btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

/* Alert */
.alert-error {
  background-color: #fef2f2;
  color: #991b1b;
  border: 1px solid #fecaca;
  padding: 16px;
  border-radius: 8px;
}

/* Loading */
.loading-state {
  text-align: center;
  padding: 48px 0;
  color: #6b7280;
}

.spinner {
  width: 32px;
  height: 32px;
  border: 3px solid #e5e7eb;
  border-top-color: #2563eb;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
  margin: 0 auto 12px auto;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

/* Notifikasi Shortlist */
.shortlist-success {
  margin-top: 12px;
  padding: 10px 12px;
  color: #065f46;
  background-color: #ecfdf5;
  border: 1px solid #a7f3d0;
  border-radius: 8px;
  font-size: 13px;
}

.shortlist-warning {
  margin-top: 12px;
  padding: 10px 12px;
  color: #92400e;
  background-color: #fffbeb;
  border: 1px solid #fde68a;
  border-radius: 8px;
  font-size: 13px;
}

/* Responsive */
@media (max-width: 600px) {
  .detail-card {
    padding: 20px;
  }

  .pelamar-card {
    flex-direction: column;
    align-items: flex-start;
  }

  .stepper-box {
    padding: 12px;
  }

  .step-item {
    gap: 4px;
    font-size: 12px;
  }

  .step-divider {
    margin: 0 6px;
  }
}
</style>
