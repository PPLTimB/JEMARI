<template>
  <div class="admin-monitoring-page">
    <div class="page-header">
      <div>
        <h1>Pemantauan Admin</h1>
        <p>Ringkasan dan daftar semua request, proyek, dan escrow (read-only).</p>
      </div>
      <RouterLink to="/umkm/pesanan" class="back-button">Kembali ke Pesanan UMKM</RouterLink>
    </div>

    <div v-if="loading" class="state-message">Memuat data pemantauan admin...</div>

    <div v-else-if="errorMessage" class="state-message error" data-testid="admin-monitoring-error">
      {{ errorMessage }}
      <button @click="loadCurrentTab">Coba Lagi</button>
    </div>

    <div v-else class="summary-cards">
      <div class="summary-card">
        <div class="card-label">Total Request</div>
        <div class="card-value">{{ summary?.totalRequests ?? '-' }}</div>
      </div>
      <div class="summary-card">
        <div class="card-label">Request Dibuka</div>
        <div class="card-value">{{ summary?.openRequests ?? '-' }}</div>
      </div>
      <div class="summary-card">
        <div class="card-label">Total Proyek</div>
        <div class="card-value">{{ summary?.totalProjects ?? '-' }}</div>
      </div>
      <div class="summary-card">
        <div class="card-label">Proyek Aktif</div>
        <div class="card-value">{{ summary?.activeProjects ?? '-' }}</div>
      </div>
      <div class="summary-card">
        <div class="card-label">Total Escrow</div>
        <div class="card-value">{{ summary?.totalEscrows ?? '-' }}</div>
      </div>
      <div class="summary-card">
        <div class="card-label">Escrow Ditaungan</div>
        <div class="card-value">{{ summary?.heldEscrows ?? '-' }}</div>
      </div>
      <div class="summary-card">
        <div class="card-label">Escrow Dilepaskan</div>
        <div class="card-value">{{ summary?.releasedEscrows ?? '-' }}</div>
      </div>
    </div>

    <div class="tab-bar">
      <button
        v-for="tab in tabs"
        :key="tab"
        :class="['tab-button', { active: activeTab === tab }]"
        @click="switchTab(tab)"
      >
        {{ tab }}
      </button>
    </div>

    <div class="filter-bar">
      <select v-model="filterStatus" class="filter-select">
        <option value="">Semua Status</option>
        <option v-for="opt in statusOptions" :key="opt" :value="opt">{{ opt }}</option>
      </select>
      <input
        v-model="filterKeyword"
        type="text"
        class="filter-input"
        placeholder="Cari judul..."
        @keyup.enter="applyFilter"
      />
      <button class="apply-button" @click="applyFilter">Terapkan</button>
    </div>

    <div class="table-section">
      <div v-if="items.length === 0" class="empty-state">
        <h3>Data Kosong</h3>
        <p>Tidak ada data yang ditemukan pada tab ini.</p>
      </div>

      <table v-else class="data-table">
        <thead>
          <tr>
            <th>ID</th>
            <th>Judul</th>
            <th>Pemilik</th>
            <th>Status</th>
            <th>Nilai</th>
            <th>Tanggal</th>
            <th>Aksi</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in items" :key="item.id">
            <td>{{ item.id }}</td>
            <td>{{ item.title || '-' }}</td>
            <td>{{ item.ownerName || '-' }}</td>
            <td><span class="status-badge">{{ item.status || '-' }}</span></td>
            <td>{{ item.amount || '-' }}</td>
            <td>{{ formatDate(item.createdAt) }}</td>
            <td>
              <button class="detail-button" @click="showDetail(item)">Lihat Detail</button>
            </td>
          </tr>
        </tbody>
      </table>

      <div class="pagination">
        <button
          :disabled="page <= 1"
          class="page-button prev-button"
          @click="previousPage"
        >
          Sebelumnya
        </button>
        <span class="page-info">Halaman {{ page }} / {{ totalPages }}</span>
        <button
          :disabled="page >= totalPages || totalPages === 0"
          class="page-button next-button"
          @click="nextPage"
        >
          Berikutnya
        </button>
      </div>
    </div>

    <div v-if="detailItem" class="detail-panel">
      <h4>Detail {{ detailItem.type === 'requests' ? 'Request' : detailItem.type === 'projects' ? 'Proyek' : 'Escrow' }}</h4>
      <p><strong>ID:</strong> {{ detailItem.id }}</p>
      <p><strong>Tipe:</strong> {{ detailItem.type }}</p>
      <p><strong>Judul:</strong> {{ detailItem.title || '-' }}</p>
      <p><strong>Status:</strong> {{ detailItem.status || '-' }}</p>
      <p><strong>Pemilik:</strong> {{ detailItem.ownerName || '-' }}</p>
      <p><strong>Nilai:</strong> {{ detailItem.amount || '-' }}</p>
      <p><strong>Tanggal:</strong> {{ formatDate(detailItem.createdAt) }}</p>

      <button class="cancel-button" @click="detailItem = null">Tutup Detail</button>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import {
  fetchSummary,
  fetchRequests,
  fetchProjects,
  fetchEscrows,
  fetchDetail,
} from '../services/adminMonitoringService'

const router = useRouter()

const tabs = ['Request', 'Proyek', 'Escrow']
const activeTab = ref('Request')
const loading = ref(false)
const errorMessage = ref('')
const summary = ref(null)
const items = ref([])
const page = ref(1)
const size = ref(10)
const totalPages = ref(1)
const filterStatus = ref('')
const filterKeyword = ref('')
const detailItem = ref(null)

const statusOptions = ref([])

async function loadSummary() {
  loading.value = true
  errorMessage.value = ''

  try {
    const data = await fetchSummary()
    summary.value = data
  } catch (error) {
    console.error('Gagal memuat ringkasan:', error)
    errorMessage.value = error.message || 'Gagal memuat ringkasan pemantauan admin.'
  } finally {
    loading.value = false
  }
}

async function loadCurrentTab() {
  loading.value = true
  errorMessage.value = ''

  try {
    let data
    if (activeTab.value === 'Request') {
      data = await fetchRequests({
        status: filterStatus.value || undefined,
        keyword: filterKeyword.value || undefined,
        page: page.value - 1,
        size: size.value,
      })
    } else if (activeTab.value === 'Proyek') {
      data = await fetchProjects({
        status: filterStatus.value || undefined,
        keyword: filterKeyword.value || undefined,
        page: page.value - 1,
        size: size.value,
      })
    } else {
      data = await fetchEscrows({
        status: filterStatus.value || undefined,
        page: page.value - 1,
        size: size.value,
      })
    }

    items.value = Array.isArray(data?.items) ? data.items : []
    totalPages.value = data?.totalPages ?? 1
    page.value = data?.page ?? page.value
    size.value = data?.size ?? size.value
  } catch (error) {
    console.error('Gagal memuat data pemantauan:', error)
    errorMessage.value = error.message || 'Gagal memuat data pemantauan admin.'
  } finally {
    loading.value = false
  }
}

function switchTab(tab) {
  activeTab.value = tab
  page.value = 1
  filterStatus.value = ''
  filterKeyword.value = ''
  loadCurrentTab()
}

function applyFilter() {
  page.value = 1
  loadCurrentTab()
}

function previousPage() {
  if (page.value > 1) {
    page.value--
    loadCurrentTab()
  }
}

function nextPage() {
  if (page.value < totalPages.value) {
    page.value++
    loadCurrentTab()
  }
}

async function showDetail(item) {
  const typeMap = {
    Request: 'requests',
    Proyek: 'projects',
    Escrow: 'escrows',
  }
  const type = typeMap[activeTab.value]

  loading.value = true
  errorMessage.value = ''

  try {
    const data = await fetchDetail(type, item.id)
    detailItem.value = data
  } catch (error) {
    console.error('Gagal memuat detail:', error)
    errorMessage.value = error.message || 'Gagal memuat detail data.'
  } finally {
    loading.value = false
  }
}

function formatDate(dateString) {
  if (!dateString) return '-'
  return new Date(dateString).toLocaleDateString('id-ID', {
    day: 'numeric',
    month: 'long',
    year: 'numeric',
  })
}

onMounted(() => {
  loadSummary()
  loadCurrentTab()
})
</script>

<style scoped>
.admin-monitoring-page {
  max-width: 1200px;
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

.back-button {
  border: none;
  border-radius: 7px;
  padding: 10px 16px;
  cursor: pointer;
  font-weight: 600;
  font-size: 13px;
  background: #2563eb;
  color: white;
  text-decoration: none;
}

.summary-cards {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(140px, 1fr));
  gap: 16px;
  margin-bottom: 28px;
}

.summary-card {
  background: white;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  padding: 18px;
  box-shadow: 0 3px 12px rgba(0, 0, 0, 0.04);
}

.summary-card .card-label {
  color: #718096;
  font-size: 13px;
  font-weight: 600;
  margin-bottom: 6px;
}

.summary-card .card-value {
  font-size: 24px;
  font-weight: 700;
  color: #243247;
}

.tab-bar {
  display: flex;
  gap: 10px;
  margin-bottom: 20px;
  flex-wrap: wrap;
}

.tab-button {
  border: 1px solid #cbd5e1;
  border-radius: 7px;
  padding: 10px 18px;
  cursor: pointer;
  font-weight: 600;
  font-size: 14px;
  background: white;
  color: #475569;
}

.tab-button.active {
  background: #2563eb;
  color: white;
  border-color: #2563eb;
}

.filter-bar {
  display: flex;
  gap: 10px;
  align-items: center;
  margin-bottom: 20px;
  flex-wrap: wrap;
}

.filter-select,
.filter-input {
  border: 1px solid #cbd5e1;
  border-radius: 7px;
  padding: 10px 14px;
  font: inherit;
  font-size: 14px;
}

.filter-input {
  flex: 1;
  min-width: 200px;
}

.apply-button {
  border: none;
  border-radius: 7px;
  padding: 10px 18px;
  cursor: pointer;
  font-weight: 600;
  font-size: 14px;
  background: #2563eb;
  color: white;
}

.table-section {
  background: white;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 3px 12px rgba(0, 0, 0, 0.04);
}

.data-table {
  width: 100%;
  border-collapse: collapse;
}

.data-table th,
.data-table td {
  padding: 14px 18px;
  text-align: left;
  border-bottom: 1px solid #f1f5f9;
}

.data-table th {
  background: #f8fafc;
  color: #475569;
  font-size: 13px;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.04em;
}

.data-table td {
  font-size: 14px;
}

.status-badge {
  background: #e8f1ff;
  color: #2563eb;
  padding: 6px 12px;
  border-radius: 20px;
  font-size: 12px;
  font-weight: 600;
  white-space: nowrap;
}

.detail-button {
  border: none;
  border-radius: 7px;
  padding: 8px 14px;
  cursor: pointer;
  font-weight: 600;
  font-size: 13px;
  background: #2563eb;
  color: white;
}

.pagination {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 24px;
  background: #f8fafc;
  border-top: 1px solid #e2e8f0;
}

.page-button {
  border: 1px solid #cbd5e1;
  border-radius: 7px;
  padding: 8px 14px;
  cursor: pointer;
  font-weight: 600;
  font-size: 14px;
  background: white;
  color: #475569;
}

.page-button:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.page-info {
  font-size: 14px;
  color: #475569;
  font-weight: 600;
}

.empty-state {
  padding: 40px 20px;
  text-align: center;
  background: white;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
}

.empty-state h3 {
  margin: 0 0 8px;
  color: #475569;
}

.empty-state p {
  margin: 0;
  color: #718096;
}

.detail-panel {
  margin-top: 20px;
  padding: 20px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
}

.detail-panel h4 {
  margin: 0 0 14px;
  color: #243247;
}

.detail-panel p {
  margin: 0 0 8px;
  font-size: 14px;
  line-height: 1.6;
}

.detail-panel .cancel-button {
  border: none;
  border-radius: 7px;
  padding: 10px 18px;
  cursor: pointer;
  font-weight: 600;
  font-size: 14px;
  background: #e2e8f0;
  color: #334155;
  margin-top: 14px;
}

.state-message {
  padding: 40px 20px;
  text-align: center;
  background: white;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
}

.state-message.error {
  color: #dc2626;
}

@media (max-width: 600px) {
  .page-header {
    align-items: flex-start;
    flex-direction: column;
  }

  .back-button {
    margin-top: 12px;
  }

  .summary-cards {
    grid-template-columns: 1fr;
  }

  .filter-bar {
    flex-direction: column;
    align-items: stretch;
  }

  .filter-input {
    min-width: auto;
  }

  .data-table {
    font-size: 12px;
  }

  .data-table th,
  .data-table td {
    padding: 10px 12px;
  }

  .pagination {
    flex-direction: column;
    gap: 10px;
    align-items: stretch;
  }
}
</style>

