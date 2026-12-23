<template>
  <div class="browse-page">
    <div class="container">
      <!-- Header Halaman -->
      <div class="page-header">
        <div>
          <span class="eyebrow">Peluang Proyek UMKM</span>
          <h1 class="page-title">Cari Request Kebutuhan</h1>
          <p class="page-subtitle">
            Temukan proyek jasa dari pelaku UMKM yang sesuai keahlian dan anggaran Anda.
          </p>
        </div>
        <router-link to="/freelancer/saved-requests" class="btn btn-saved-link">
          &#128278; Request Tersimpan
        </router-link>
      </div>

      <!-- Notifikasi Aksi -->
      <div v-if="alertMessage" :class="['alert', alertType === 'error' ? 'alert-error' : 'alert-success']">
        <span>{{ alertMessage }}</span>
        <button type="button" class="alert-close" @click="alertMessage = ''">&times;</button>
      </div>

      <div class="browse-layout">
        <!-- Sidebar Filter (Sesuai Mockup 4.5.9) -->
        <aside class="filter-sidebar">
          <div class="filter-card">
            <div class="filter-header">
              <h2>Filter Pencarian</h2>
              <button type="button" class="btn-link-reset" @click="resetFilters">Reset</button>
            </div>

            <!-- Pencarian Kata Kunci -->
            <div class="filter-group">
              <label for="keyword-input" class="filter-label">Kata Kunci</label>
              <input
                id="keyword-input"
                v-model="filters.keyword"
                type="text"
                class="filter-input"
                placeholder="Cari judul atau deskripsi..."
                @keyup.enter="applyFilters"
              />
            </div>

            <!-- Filter Kategori -->
            <div class="filter-group">
              <label class="filter-label">Kategori</label>
              <div class="category-radio-list">
                <label class="radio-item">
                  <input type="radio" name="kategori" value="Semua" v-model="filters.category" @change="applyFilters" />
                  <span>Semua</span>
                </label>
                <label v-for="cat in categoryOptions" :key="cat" class="radio-item">
                  <input type="radio" name="kategori" :value="cat" v-model="filters.category" @change="applyFilters" />
                  <span>{{ cat }}</span>
                </label>
              </div>
            </div>

            <!-- Filter Rentang Budget -->
            <div class="filter-group">
              <label class="filter-label">Rentang Budget (Rp)</label>
              <div class="budget-inputs">
                <input
                  v-model="filters.budgetMin"
                  type="number"
                  min="0"
                  class="filter-input"
                  placeholder="Min"
                  @keyup.enter="applyFilters"
                />
                <span class="budget-sep">&ndash;</span>
                <input
                  v-model="filters.budgetMax"
                  type="number"
                  min="0"
                  class="filter-input"
                  placeholder="Max"
                  @keyup.enter="applyFilters"
                />
              </div>
              <p v-if="budgetError" class="field-error">{{ budgetError }}</p>
            </div>

            <!-- Urutkan -->
            <div class="filter-group">
              <label for="sort-select" class="filter-label">Urutkan</label>
              <select id="sort-select" v-model="filters.sort" class="filter-input" @change="applyFilters">
                <option value="newest">Terbaru</option>
                <option value="deadline">Tenggat Terdekat</option>
                <option value="budget_desc">Budget Tertinggi</option>
                <option value="budget_asc">Budget Terendah</option>
              </select>
            </div>

            <button type="button" class="btn btn-primary btn-full" @click="applyFilters" :disabled="isLoading">
              Terapkan Filter
            </button>
          </div>
        </aside>

        <!-- Konten Daftar Request -->
        <main class="results-section">
          <div class="results-toolbar" v-if="!isLoading && !errorMessage">
            <span class="results-count">
              Menampilkan <strong>{{ requests.length }}</strong> request terbuka
            </span>
          </div>

          <!-- Loading State -->
          <div v-if="isLoading" class="state-box">
            <div class="spinner"></div>
            <p>Memuat daftar request terbuka...</p>
          </div>

          <!-- Error State (UC-19 Alur Alternatif) -->
          <div v-else-if="errorMessage" class="state-box state-error">
            <div class="state-icon">&#9888;</div>
            <h3>Gagal Memuat Data</h3>
            <p>{{ errorMessage }}</p>
            <button type="button" class="btn btn-primary" @click="fetchOpenRequests">
              Muat Ulang
            </button>
          </div>

          <!-- Empty State (UC-19 Alur Alternatif) -->
          <div v-else-if="requests.length === 0" class="state-box">
            <div class="state-icon">&#128269;</div>
            <h3>Tidak Ada Request</h3>
            <p>
              Tidak ditemukan request terbuka yang sesuai dengan kriteria pencarian Anda. Coba longgarkan filter atau gunakan kata kunci lain.
            </p>
            <button type="button" class="btn btn-secondary" @click="resetFilters">
              Reset Filter
            </button>
          </div>

          <!-- Grid Kartu Request -->
          <div v-else class="request-list">
            <article v-for="req in requests" :key="req.id" class="request-card">
              <div class="card-top">
                <div class="card-badges">
                  <span class="badge-category">{{ req.category || req.kategori }}</span>
                  <span v-if="req.umkm?.businessScaleLabel" class="badge-scale">
                    {{ req.umkm.businessScaleLabel }}
                  </span>
                </div>
                <span :class="['badge-deadline', `deadline-${formatRemainingDays(req.deadline).variant}`]">
                  &#9200; {{ formatRemainingDays(req.deadline).text }}
                </span>
              </div>

              <h3 class="card-title">
                <router-link :to="`/freelancer/requests/${req.id}`" class="title-link">
                  {{ req.title || req.judul }}
                </router-link>
              </h3>

              <p class="card-umkm">
                Oleh <strong>{{ req.umkm?.businessName || req.businessName || 'UMKM JEMARI' }}</strong>
                &bull; Tenggat {{ formatDateId(req.deadline) }}
              </p>

              <p class="card-desc">{{ truncateText(req.description || req.deskripsi, 170) }}</p>

              <div class="card-footer">
                <div class="budget-block">
                  <span class="budget-label">Anggaran</span>
                  <span class="budget-value">{{ formatRupiah(req.budget || req.harga) }}</span>
                </div>

                <div class="card-actions">
                  <button
                    v-if="!req.saved"
                    type="button"
                    class="btn btn-bookmark"
                    @click="openSaveModal(req)"
                  >
                    &#9734; Simpan
                  </button>
                  <button
                    v-else
                    type="button"
                    class="btn btn-bookmarked"
                    @click="handleQuickUnsave(req)"
                    :disabled="busySaveId === req.id"
                    title="Klik untuk hapus dari tersimpan"
                  >
                    &#9733; Tersimpan
                  </button>

                  <router-link :to="`/freelancer/requests/${req.id}`" class="btn btn-primary">
                    Lihat &raquo;
                  </router-link>
                </div>
              </div>
            </article>
          </div>
        </main>
      </div>
    </div>

    <!-- Modal Simpan Request + Catatan Opsional -->
    <div v-if="saveModal.show" class="modal-backdrop" @click.self="closeSaveModal">
      <div class="modal-card">
        <h3>Simpan Request</h3>
        <p class="modal-subtitle">
          Simpan <strong>"{{ saveModal.item?.title || saveModal.item?.judul }}"</strong> ke daftar tersimpan Anda.
        </p>

        <div class="filter-group">
          <label for="modal-note" class="filter-label">Catatan Pribadi (Opsional)</label>
          <textarea
            id="modal-note"
            v-model="saveModal.note"
            rows="3"
            maxlength="2000"
            class="filter-input"
            placeholder="Contoh: Cocok dengan portofolio foto kuliner saya, tawarkan paket 350rb..."
          ></textarea>
        </div>

        <div class="modal-actions">
          <button type="button" class="btn btn-secondary" @click="closeSaveModal">Batal</button>
          <button type="button" class="btn btn-primary" @click="confirmSaveRequest" :disabled="saveModal.saving">
            {{ saveModal.saving ? 'Menyimpan...' : 'Simpan Request' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { requestService } from '../../services/requestService'
import { savedRequestService } from '../../services/savedRequestService'
import { formatRupiah, formatDateId, formatRemainingDays } from '../../utils/requestFormatters'

const DEFAULT_CATEGORIES = [
  'Fotografi',
  'Desain Grafis',
  'Konten Media Sosial',
  'Copywriting',
  'Video Editing',
  'Website & IT',
]

const requests = ref([])
const categoryOptions = ref([...DEFAULT_CATEGORIES])
const isLoading = ref(true)
const errorMessage = ref('')
const budgetError = ref('')
const alertMessage = ref('')
const alertType = ref('success')
const busySaveId = ref(null)

const filters = reactive({
  keyword: '',
  category: 'Semua',
  budgetMin: '',
  budgetMax: '',
  sort: 'newest',
})

const saveModal = reactive({
  show: false,
  item: null,
  note: '',
  saving: false,
})

function truncateText(text, maxLength) {
  if (!text) return ''
  const str = String(text).trim()
  return str.length > maxLength ? `${str.slice(0, maxLength)}...` : str
}

function showAlert(type, message) {
  alertType.value = type
  alertMessage.value = message
}

function validateBudgetFilters() {
  budgetError.value = ''
  const hasMin = filters.budgetMin !== '' && filters.budgetMin !== null
  const hasMax = filters.budgetMax !== '' && filters.budgetMax !== null
  const minVal = hasMin ? Number(filters.budgetMin) : null
  const maxVal = hasMax ? Number(filters.budgetMax) : null

  if (minVal !== null && (Number.isNaN(minVal) || minVal < 0)) {
    budgetError.value = 'Budget minimum tidak boleh negatif.'
    return false
  }
  if (maxVal !== null && (Number.isNaN(maxVal) || maxVal < 0)) {
    budgetError.value = 'Budget maksimum tidak boleh negatif.'
    return false
  }
  if (minVal !== null && maxVal !== null && minVal > maxVal) {
    budgetError.value = 'Budget minimum tidak boleh lebih besar dari budget maksimum.'
    return false
  }
  return true
}

async function fetchOpenRequests() {
  if (!validateBudgetFilters()) return

  isLoading.value = true
  errorMessage.value = ''
  try {
    const data = await requestService.getOpenRequests({
      keyword: filters.keyword,
      category: filters.category,
      budgetMin: filters.budgetMin,
      budgetMax: filters.budgetMax,
      sort: filters.sort,
    })
    requests.value = data
  } catch (err) {
    errorMessage.value = err.message || 'Gagal memuat daftar request terbuka.'
  } finally {
    isLoading.value = false
  }
}

async function loadCategories() {
  const tree = await requestService.getCategories()
  if (Array.isArray(tree) && tree.length > 0) {
    const names = new Set(DEFAULT_CATEGORIES)
    tree.forEach((node) => {
      if (node?.name) names.add(node.name)
    })
    categoryOptions.value = Array.from(names)
  }
}

function applyFilters() {
  fetchOpenRequests()
}

function resetFilters() {
  filters.keyword = ''
  filters.category = 'Semua'
  filters.budgetMin = ''
  filters.budgetMax = ''
  filters.sort = 'newest'
  budgetError.value = ''
  fetchOpenRequests()
}

function openSaveModal(req) {
  saveModal.item = req
  saveModal.note = ''
  saveModal.show = true
}

function closeSaveModal() {
  saveModal.show = false
  saveModal.item = null
  saveModal.note = ''
}

async function confirmSaveRequest() {
  if (!saveModal.item) return
  saveModal.saving = true
  try {
    const saved = await savedRequestService.saveRequest(saveModal.item.id, saveModal.note)
    saveModal.item.saved = true
    saveModal.item.savedRequestId = saved.id
    saveModal.item.savedNote = saved.note
    showAlert('success', 'Request berhasil disimpan ke daftar tersimpan Anda.')
    closeSaveModal()
  } catch (err) {
    showAlert('error', err.message || 'Gagal menyimpan request.')
  } finally {
    saveModal.saving = false
  }
}

async function handleQuickUnsave(req) {
  if (!req.savedRequestId) return
  busySaveId.value = req.id
  try {
    await savedRequestService.deleteSavedRequest(req.savedRequestId)
    req.saved = false
    req.savedRequestId = null
    req.savedNote = null
    showAlert('success', 'Request dihapus dari daftar tersimpan.')
  } catch (err) {
    showAlert('error', err.message || 'Gagal menghapus request tersimpan.')
  } finally {
    busySaveId.value = null
  }
}

onMounted(() => {
  loadCategories()
  fetchOpenRequests()
})
</script>

<style scoped>
.browse-page {
  padding: 28px 16px 48px;
}

.container {
  max-width: 1200px;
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

.btn-saved-link {
  background: #eff6ff;
  color: #1d4ed8;
  border: 1px solid #bfdbfe;
  padding: 9px 16px;
  border-radius: 8px;
  font-weight: 600;
  font-size: 14px;
  text-decoration: none;
}

.btn-saved-link:hover {
  background: #dbeafe;
}

.browse-layout {
  display: grid;
  grid-template-columns: 280px 1fr;
  gap: 24px;
  align-items: start;
}

@media (max-width: 860px) {
  .browse-layout {
    grid-template-columns: 1fr;
  }
}

.filter-card {
  background: #ffffff;
  border: 1px solid #E2E8F0;
  border-radius: 12px;
  padding: 20px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.04);
}

.filter-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.filter-header h2 {
  margin: 0;
  font-size: 16px;
  font-weight: 700;
  color: #0F172A;
}

.btn-link-reset {
  background: none;
  border: none;
  color: #2563eb;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  padding: 0;
}

.filter-group {
  margin-bottom: 16px;
}

.filter-label {
  display: block;
  font-size: 13px;
  font-weight: 600;
  color: #334155;
  margin-bottom: 6px;
}

.filter-input {
  width: 100%;
  padding: 9px 11px;
  border: 1px solid #E2E8F0;
  border-radius: 8px;
  font-size: 14px;
  color: #0F172A;
  background: #ffffff;
}

.filter-input:focus {
  outline: none;
  border-color: #2563eb;
  box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.12);
}

.category-radio-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.radio-item {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13.5px;
  color: #334155;
  cursor: pointer;
}

.budget-inputs {
  display: flex;
  align-items: center;
  gap: 8px;
}

.budget-sep {
  color: #475569;
  font-weight: 600;
}

.field-error {
  margin: 6px 0 0;
  font-size: 12.5px;
  color: #dc2626;
}

.results-toolbar {
  margin-bottom: 14px;
  font-size: 14px;
  color: #4b5563;
}

.request-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.request-card {
  background: #ffffff;
  border: 1px solid #E2E8F0;
  border-radius: 12px;
  padding: 20px;
  transition: border-color 0.2s, box-shadow 0.2s;
}

.request-card:hover {
  border-color: #93c5fd;
  box-shadow: 0 4px 12px rgba(37, 99, 235, 0.08);
}

.card-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: 10px;
}

.card-badges {
  display: flex;
  gap: 8px;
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

.badge-scale {
  background: #f3f4f6;
  color: #334155;
  font-size: 12px;
  font-weight: 600;
  padding: 4px 10px;
  border-radius: 999px;
}

.badge-deadline {
  font-size: 12px;
  font-weight: 600;
  padding: 4px 10px;
  border-radius: 999px;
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

.card-title {
  margin: 0 0 6px;
  font-size: 18px;
  font-weight: 700;
}

.title-link {
  color: #0F172A;
  text-decoration: none;
}

.title-link:hover {
  color: #1d4ed8;
}

.card-umkm {
  margin: 0 0 10px;
  font-size: 13px;
  color: #475569;
}

.card-desc {
  margin: 0 0 16px;
  font-size: 14px;
  color: #334155;
  line-height: 1.55;
}

.card-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  padding-top: 14px;
  border-top: 1px solid #f3f4f6;
}

.budget-block {
  display: flex;
  flex-direction: column;
}

.budget-label {
  font-size: 11.5px;
  color: #475569;
}

.budget-value {
  font-size: 16.5px;
  font-weight: 800;
  color: #1e40af;
}

.card-actions {
  display: flex;
  gap: 8px;
  align-items: center;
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

.btn-full {
  width: 100%;
}

.btn-primary {
  background: #1d4ed8;
  color: #ffffff;
}

.btn-primary:hover:not(:disabled) {
  background: #1e40af;
}

.btn-secondary {
  background: #ffffff;
  color: #334155;
  border-color: #E2E8F0;
}

.btn-bookmark {
  background: #ffffff;
  color: #334155;
  border-color: #E2E8F0;
}

.btn-bookmark:hover {
  border-color: #1d4ed8;
  color: #1d4ed8;
}

.btn-bookmarked {
  background: #fef3c7;
  color: #92400e;
  border-color: #fcd34d;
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
  max-width: 460px;
  box-shadow: 0 20px 40px rgba(0, 0, 0, 0.16);
}

.modal-card h3 {
  margin: 0 0 6px;
  font-size: 18px;
}

.modal-subtitle {
  margin: 0 0 16px;
  font-size: 14px;
  color: #4b5563;
}

.modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}
</style>
