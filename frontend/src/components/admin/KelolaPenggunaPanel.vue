<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import {
  adminUserService,
  getAuthToken,
  getCurrentUserRole,
} from '../../services/adminUserService'
import {
  DEFAULT_PAGE,
  DEFAULT_PAGE_SIZE,
  PAGE_SIZE_OPTIONS,
  SEARCH_DEBOUNCE_MS,
  ROLE_OPTIONS,
  STATUS_OPTIONS,
  ROLE_LABELS,
  STATUS_LABELS,
} from './adminUserConstants'
import {
  formatDateTimeId,
  mapBackendFieldErrors,
} from './adminUserValidation'
import PenggunaDetailCard from './PenggunaDetailCard.vue'
import PenggunaFormModal from './PenggunaFormModal.vue'
import PenggunaStatusModal from './PenggunaStatusModal.vue'
import PenggunaHapusModal from './PenggunaHapusModal.vue'

const router = useRouter()

// Auth gate state
const isLoading = ref(true)
const loadError = ref('')
const loadErrorStatus = ref(0)

// Banner feedback
const successMessage = ref('')
const actionError = ref('')

// Filter & pagination state
const searchQuery = ref('')
const roleFilter = ref('')
const statusFilter = ref('')
const page = ref(DEFAULT_PAGE)
const size = ref(DEFAULT_PAGE_SIZE)

// List state
const users = ref([])
const totalElements = ref(0)
const totalPages = ref(0)
const isListLoading = ref(false)

// Detail state
const selectedUserId = ref(null)
const selectedDetail = ref(null)
const isDetailLoading = ref(false)

// Create modal state
const isCreateModalOpen = ref(false)
const isCreating = ref(false)
const createFieldErrors = ref({})
const createGeneralError = ref('')

// Status modal state
const statusModalOpen = ref(false)
const statusTargetUser = ref(null)
const statusTargetValue = ref('INACTIVE')
const isUpdatingStatus = ref(false)

// Delete modal state
const deleteModalOpen = ref(false)
const deleteTargetUser = ref(null)
const isDeleting = ref(false)

let searchDebounceTimer = null

const isActionBusy = computed(
  () => isCreating.value || isUpdatingStatus.value || isDeleting.value
)

const visiblePageNumbers = computed(() => {
  const total = totalPages.value
  if (total <= 0) return []
  const current = page.value
  const windowSize = 5
  let start = Math.max(0, current - Math.floor(windowSize / 2))
  let end = Math.min(total - 1, start + windowSize - 1)
  start = Math.max(0, end - windowSize + 1)
  const pages = []
  for (let i = start; i <= end; i++) {
    pages.push(i)
  }
  return pages
})

function clearBanners() {
  successMessage.value = ''
  actionError.value = ''
}

function clearSearchTimer() {
  if (searchDebounceTimer) {
    window.clearTimeout(searchDebounceTimer)
    searchDebounceTimer = null
  }
}

function formatRole(role) {
  return ROLE_LABELS[role] || role || '-'
}

function formatStatus(status) {
  return STATUS_LABELS[status] || status || '-'
}

function checkClientAccess() {
  const token = getAuthToken()
  if (!token) {
    loadErrorStatus.value = 401
    loadError.value = 'Anda belum masuk. Silakan login terlebih dahulu dengan akun Admin.'
    isLoading.value = false
    return false
  }

  const role = getCurrentUserRole()
  if (role && role !== 'ADMIN') {
    loadErrorStatus.value = 403
    loadError.value = 'Halaman ini hanya tersedia untuk Admin'
    isLoading.value = false
    return false
  }

  return true
}

async function fetchUsers({ resetToInitialLoad = false } = {}) {
  if (!checkClientAccess()) return

  if (resetToInitialLoad) {
    isLoading.value = true
  }
  isListLoading.value = true
  loadError.value = ''
  loadErrorStatus.value = 0

  try {
    const data = await adminUserService.listUsers({
      role: roleFilter.value,
      status: statusFilter.value,
      q: searchQuery.value,
      page: page.value,
      size: size.value,
    })
    users.value = Array.isArray(data?.content) ? data.content : []
    page.value = typeof data?.page === 'number' ? data.page : page.value
    size.value = typeof data?.size === 'number' ? data.size : size.value
    totalElements.value = typeof data?.totalElements === 'number' ? data.totalElements : 0
    totalPages.value = typeof data?.totalPages === 'number' ? data.totalPages : 0
  } catch (err) {
    if (err.status === 401 || err.status === 403) {
      loadErrorStatus.value = err.status
      loadError.value =
        err.status === 403
          ? err.message || 'Halaman ini hanya tersedia untuk Admin'
          : err.message || 'Anda belum masuk. Silakan login terlebih dahulu dengan akun Admin.'
    } else if (resetToInitialLoad) {
      loadErrorStatus.value = err.status || 0
      loadError.value = err.message || 'Gagal memuat daftar pengguna.'
    } else {
      actionError.value = err.message || 'Gagal memuat daftar pengguna.'
    }
  } finally {
    isLoading.value = false
    isListLoading.value = false
  }
}

async function openDetail(userId) {
  selectedUserId.value = userId
  isDetailLoading.value = true
  actionError.value = ''

  try {
    const detail = await adminUserService.getUserDetail(userId)
    selectedDetail.value = detail
  } catch (err) {
    selectedDetail.value = null
    selectedUserId.value = null
    if (err.status === 401 || err.status === 403) {
      if (err.status === 401) {
        loadErrorStatus.value = 401
        loadError.value = err.message
      } else {
        actionError.value = err.message || 'Halaman ini hanya tersedia untuk Admin'
      }
    } else {
      actionError.value = err.message || 'Gagal memuat detail pengguna.'
    }
  } finally {
    isDetailLoading.value = false
  }
}

function closeDetail() {
  selectedUserId.value = null
  selectedDetail.value = null
}

function handleSearchInput() {
  clearSearchTimer()
  searchDebounceTimer = window.setTimeout(() => {
    page.value = 0
    fetchUsers()
  }, SEARCH_DEBOUNCE_MS)
}

function handleSearchSubmit() {
  clearSearchTimer()
  page.value = 0
  fetchUsers()
}

function handleFilterChange() {
  clearSearchTimer()
  page.value = 0
  fetchUsers()
}

function handlePageSizeChange() {
  clearSearchTimer()
  page.value = 0
  fetchUsers()
}

function goToPage(targetPage) {
  if (targetPage < 0 || targetPage >= totalPages.value || targetPage === page.value) return
  page.value = targetPage
  fetchUsers()
}

// Create flow
function openCreateModal() {
  clearBanners()
  createFieldErrors.value = {}
  createGeneralError.value = ''
  isCreateModalOpen.value = true
}

function closeCreateModal() {
  if (isCreating.value) return
  isCreateModalOpen.value = false
  createFieldErrors.value = {}
  createGeneralError.value = ''
}

async function handleCreateSubmit(payload) {
  isCreating.value = true
  createFieldErrors.value = {}
  createGeneralError.value = ''
  clearBanners()

  try {
    const res = await adminUserService.createUser(payload)
    isCreateModalOpen.value = false
    successMessage.value = res?.message || 'Akun pengguna berhasil dibuat'
    page.value = 0
    await fetchUsers()
    if (res?.data?.id) {
      selectedUserId.value = res.data.id
      selectedDetail.value = res.data
    }
  } catch (err) {
    if (err.status === 409) {
      createGeneralError.value = err.message || 'Email sudah terdaftar'
      await fetchUsers()
      return
    }
    const mapped = mapBackendFieldErrors(err.errors)
    createFieldErrors.value = mapped
    if (Object.keys(mapped).length === 0) {
      createGeneralError.value = err.message || 'Gagal menambahkan akun pengguna.'
    } else if (err.message && err.message !== 'Validasi input gagal') {
      createGeneralError.value = err.message
    }
  } finally {
    isCreating.value = false
  }
}

// Status update flow
function openStatusModal(userItem, nextStatus) {
  clearBanners()
  statusTargetUser.value = userItem
  statusTargetValue.value = nextStatus
  statusModalOpen.value = true
}

function closeStatusModal() {
  if (isUpdatingStatus.value) return
  statusModalOpen.value = false
  statusTargetUser.value = null
}

async function confirmStatusChange({ reason }) {
  if (!statusTargetUser.value?.id) return
  isUpdatingStatus.value = true
  clearBanners()

  const targetId = statusTargetUser.value.id
  try {
    const res = await adminUserService.updateUserStatus(targetId, {
      status: statusTargetValue.value,
      reason,
    })
    statusModalOpen.value = false
    statusTargetUser.value = null
    successMessage.value = res?.message || 'Status akun pengguna berhasil diperbarui'
    await fetchUsers()
    if (selectedUserId.value === targetId) {
      selectedDetail.value = res?.data ?? null
    }
  } catch (err) {
    statusModalOpen.value = false
    statusTargetUser.value = null
    actionError.value = err.message || 'Gagal memperbarui status akun pengguna.'
    if (err.status === 409) {
      await fetchUsers()
      if (selectedUserId.value === targetId) {
        await openDetail(targetId)
      }
    }
  } finally {
    isUpdatingStatus.value = false
  }
}

// Delete flow
function openDeleteModal(userItem) {
  clearBanners()
  deleteTargetUser.value = userItem
  deleteModalOpen.value = true
}

function closeDeleteModal() {
  if (isDeleting.value) return
  deleteModalOpen.value = false
  deleteTargetUser.value = null
}

async function confirmDeleteUser() {
  if (!deleteModalOpen.value || !deleteTargetUser.value?.id) return
  isDeleting.value = true
  clearBanners()

  const targetId = deleteTargetUser.value.id
  try {
    const res = await adminUserService.deleteUser(targetId)
    deleteModalOpen.value = false
    deleteTargetUser.value = null
    successMessage.value = res?.message || 'Akun pengguna berhasil dihapus'
    if (selectedUserId.value === targetId) {
      closeDetail()
    }
    if (users.value.length === 1 && page.value > 0) {
      page.value -= 1
    }
    await fetchUsers()
  } catch (err) {
    deleteModalOpen.value = false
    deleteTargetUser.value = null
    actionError.value = err.message || 'Gagal menghapus akun pengguna.'
    if (err.status === 409) {
      await fetchUsers()
      if (selectedUserId.value === targetId) {
        await openDetail(targetId)
      }
    }
  } finally {
    isDeleting.value = false
  }
}

function goToLogin() {
  router.push({ path: '/login', query: { redirect: '/admin/pengguna' } })
}

onMounted(() => {
  fetchUsers({ resetToInitialLoad: true })
})

onUnmounted(() => {
  clearSearchTimer()
})
</script>

<template>
  <div class="kelola-pengguna-panel" data-testid="kelola-pengguna-panel">
    <!-- Loading awal -->
    <div v-if="isLoading" class="state-box" data-testid="loading-state" role="status">
      <div class="spinner" aria-hidden="true"></div>
      <p>Memuat daftar pengguna...</p>
    </div>

    <!-- Error Akses / Muat Awal (401 / 403 / Jaringan) -->
    <div
      v-else-if="loadError"
      class="state-box state-error alert-error"
      data-testid="alert-error"
      role="alert"
    >
      <h2 class="state-title">Tidak Dapat Memuat Halaman</h2>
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
          @click="fetchUsers({ resetToInitialLoad: true })"
        >
          Coba Lagi
        </button>
      </div>
    </div>

    <!-- Konten Utama -->
    <template v-else>
      <div v-if="successMessage" class="alert-success" data-testid="alert-success" role="status">
        {{ successMessage }}
      </div>

      <div v-if="actionError" class="alert-error" data-testid="alert-error" role="alert">
        {{ actionError }}
      </div>

      <!-- Bar Pencarian, Filter, dan Tambah -->
      <section class="panel-card toolbar-card">
        <form class="filter-form" @submit.prevent="handleSearchSubmit">
          <div class="search-group">
            <input
              v-model="searchQuery"
              type="search"
              class="search-input"
              data-testid="search-input"
              placeholder="Cari nama atau email pengguna..."
              @input="handleSearchInput"
            />
            <button
              type="submit"
              class="btn-cari"
              data-testid="btn-cari"
              :disabled="isListLoading"
            >
              Cari
            </button>
          </div>

          <div class="filter-group">
            <select
              v-model="roleFilter"
              class="filter-select filter-peran"
              data-testid="filter-peran"
              aria-label="Filter peran"
              @change="handleFilterChange"
            >
              <option value="">Semua Peran</option>
              <option v-for="opt in ROLE_OPTIONS" :key="opt.value" :value="opt.value">
                {{ opt.label }}
              </option>
            </select>

            <select
              v-model="statusFilter"
              class="filter-select filter-status"
              data-testid="filter-status"
              aria-label="Filter status"
              @change="handleFilterChange"
            >
              <option value="">Semua Status</option>
              <option v-for="opt in STATUS_OPTIONS" :key="opt.value" :value="opt.value">
                {{ opt.label }}
              </option>
            </select>

            <select
              v-model.number="size"
              class="filter-select filter-size"
              data-testid="filter-size"
              aria-label="Ukuran halaman"
              @change="handlePageSizeChange"
            >
              <option v-for="opt in PAGE_SIZE_OPTIONS" :key="opt" :value="opt">
                {{ opt }} / hal
              </option>
            </select>

            <button
              type="button"
              class="btn-tambah-pengguna"
              data-testid="btn-tambah-pengguna"
              @click="openCreateModal"
            >
              + Tambah Pengguna
            </button>
          </div>
        </form>
      </section>

      <!-- Tabel Pengguna -->
      <section class="panel-card">
        <div class="table-meta">
          <span class="meta-text">
            Total: <strong>{{ totalElements }}</strong> pengguna
          </span>
          <span v-if="isListLoading" class="meta-loading">Memperbarui data...</span>
        </div>

        <div v-if="users.length > 0" class="table-wrapper">
          <table class="pengguna-table" data-testid="pengguna-table">
            <thead>
              <tr>
                <th>Nama</th>
                <th>Email</th>
                <th>Peran</th>
                <th>Status</th>
                <th>Dibuat</th>
                <th>Aksi</th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="item in users"
                :key="item.id"
                class="pengguna-row"
                :class="{ 'row-selected': selectedUserId === item.id }"
                :data-testid="`pengguna-row-${item.id}`"
              >
                <td class="cell-name">{{ item.name || '-' }}</td>
                <td class="cell-email">{{ item.email }}</td>
                <td>{{ formatRole(item.role) }}</td>
                <td>
                  <span
                    class="badge-status"
                    :class="item.active ? 'status-active' : 'status-inactive'"
                    :data-testid="`badge-status-${item.id}`"
                  >
                    {{ formatStatus(item.status) }}
                  </span>
                </td>
                <td class="cell-date">{{ formatDateTimeId(item.createdAt) }}</td>
                <td>
                  <button
                    type="button"
                    class="btn-detail"
                    :data-testid="`btn-detail-${item.id}`"
                    @click="openDetail(item.id)"
                  >
                    Detail
                  </button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <div v-else class="empty-box" data-testid="empty-box">
          <p class="empty-text">Tidak ada pengguna yang cocok</p>
        </div>

        <!-- Paginasi -->
        <nav
          v-if="totalPages > 0"
          class="pagination"
          data-testid="pagination"
          aria-label="Navigasi halaman pengguna"
        >
          <button
            type="button"
            class="btn-prev"
            data-testid="btn-prev"
            :disabled="page <= 0 || isListLoading"
            @click="goToPage(page - 1)"
          >
            &larr; Sebelumnya
          </button>

          <div class="page-numbers">
            <button
              v-for="p in visiblePageNumbers"
              :key="p"
              type="button"
              class="btn-page"
              :class="{ active: p === page }"
              :data-testid="`btn-page-${p}`"
              :disabled="isListLoading"
              @click="goToPage(p)"
            >
              {{ p + 1 }}
            </button>
          </div>

          <button
            type="button"
            class="btn-next"
            data-testid="btn-next"
            :disabled="page >= totalPages - 1 || isListLoading"
            @click="goToPage(page + 1)"
          >
            Berikutnya &rarr;
          </button>
        </nav>
      </section>

      <!-- Detail Pengguna -->
      <PenggunaDetailCard
        v-if="selectedUserId !== null || isDetailLoading"
        :detail="selectedDetail"
        :is-loading="isDetailLoading"
        :action-disabled="isActionBusy"
        @close="closeDetail"
        @deactivate="(user) => openStatusModal(user, 'INACTIVE')"
        @activate="(user) => openStatusModal(user, 'ACTIVE')"
        @delete="openDeleteModal"
      />
    </template>

    <!-- Modal Tambah Pengguna -->
    <PenggunaFormModal
      :is-open="isCreateModalOpen"
      :is-submitting="isCreating"
      :server-field-errors="createFieldErrors"
      :server-general-error="createGeneralError"
      @close="closeCreateModal"
      @submit="handleCreateSubmit"
    />

    <!-- Modal Konfirmasi Aktifkan / Nonaktifkan -->
    <PenggunaStatusModal
      :is-open="statusModalOpen"
      :user-item="statusTargetUser"
      :target-status="statusTargetValue"
      :is-loading="isUpdatingStatus"
      @close="closeStatusModal"
      @confirm="confirmStatusChange"
    />

    <!-- Modal Konfirmasi Hapus -->
    <PenggunaHapusModal
      :is-open="deleteModalOpen"
      :user-item="deleteTargetUser"
      :is-loading="isDeleting"
      @close="closeDeleteModal"
      @confirm="confirmDeleteUser"
    />
  </div>
</template>

<style scoped>
.kelola-pengguna-panel {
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

.filter-form {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.search-group {
  display: flex;
  gap: 8px;
  flex: 1;
}

.search-input {
  flex: 1;
  min-width: 0;
  min-height: 42px;
  padding: 8px 12px;
  border: 1px solid #cbd5e1;
  border-radius: 8px;
  font-size: 14px;
  color: #0f172a;
}

.search-input:focus {
  outline: none;
  border-color: #2563eb;
  box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.12);
}

.btn-cari {
  min-height: 42px;
  padding: 8px 16px;
  border-radius: 8px;
  border: 1px solid #cbd5e1;
  background-color: #f9fafb;
  color: #1f2937;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
}

.btn-cari:hover:not(:disabled) {
  background-color: #f3f4f6;
}

.filter-group {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
}

.filter-select {
  min-height: 42px;
  padding: 8px 10px;
  border: 1px solid #cbd5e1;
  border-radius: 8px;
  font-size: 13.5px;
  color: #0f172a;
  background-color: #ffffff;
}

.btn-tambah-pengguna {
  min-height: 42px;
  padding: 8px 16px;
  border-radius: 8px;
  border: none;
  background-color: #2563eb;
  color: #ffffff;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  margin-left: auto;
}

.btn-tambah-pengguna:hover {
  background-color: #1d4ed8;
}

.table-meta {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 13px;
  color: #4b5563;
}

.meta-loading {
  color: #2563eb;
  font-weight: 600;
}

.table-wrapper {
  overflow-x: auto;
}

.pengguna-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 14px;
}

.pengguna-table th,
.pengguna-table td {
  padding: 11px 12px;
  text-align: left;
  border-bottom: 1px solid #e5e7eb;
  vertical-align: middle;
}

.pengguna-table th {
  font-size: 12.5px;
  font-weight: 700;
  color: #4b5563;
  background-color: #f9fafb;
  white-space: nowrap;
}

.pengguna-row.row-selected {
  background-color: #eff6ff;
}

.cell-name {
  font-weight: 600;
  color: #111827;
}

.cell-email {
  color: #374151;
  overflow-wrap: anywhere;
}

.cell-date {
  font-size: 13px;
  color: #6b7280;
  white-space: nowrap;
}

.badge-status {
  display: inline-flex;
  font-size: 12px;
  font-weight: 700;
  padding: 3px 10px;
  border-radius: 9999px;
  white-space: nowrap;
}

.status-active {
  background-color: #ecfdf5;
  color: #047857;
  border: 1px solid #a7f3d0;
}

.status-inactive {
  background-color: #fef2f2;
  color: #b91c1c;
  border: 1px solid #fecaca;
}

.btn-detail {
  min-height: 34px;
  padding: 6px 12px;
  border-radius: 8px;
  border: 1px solid #bfdbfe;
  background-color: #eff6ff;
  color: #1d4ed8;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
}

.btn-detail:hover {
  background-color: #dbeafe;
}

.empty-box {
  padding: 32px 16px;
  text-align: center;
  border: 1px dashed #cbd5e1;
  border-radius: 10px;
  background-color: #f8fafc;
}

.empty-text {
  margin: 0;
  font-size: 14px;
  color: #4b5563;
}

.pagination {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding-top: 8px;
}

.page-numbers {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.btn-prev,
.btn-next,
.btn-page {
  min-height: 36px;
  padding: 6px 12px;
  border-radius: 8px;
  border: 1px solid #d1d5db;
  background-color: #ffffff;
  color: #374151;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
}

.btn-page.active {
  background-color: #2563eb;
  border-color: #2563eb;
  color: #ffffff;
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
  justify-content: center;
}

.btn-primary,
.btn-retry {
  min-height: 42px;
  padding: 8px 16px;
  border-radius: 8px;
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

button:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

@media (min-width: 900px) {
  .filter-form {
    flex-direction: row;
    align-items: center;
  }

  .btn-tambah-pengguna {
    margin-left: 0;
  }
}
</style>
