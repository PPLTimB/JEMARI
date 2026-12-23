<script setup>
import { ref, computed, onMounted } from 'vue'
import { projectProgressService } from '../../services/projectProgressService'

const projects = ref([])
const isLoading = ref(true)
const errorMessage = ref('')
const selectedStatus = ref('SEMUA')

const statusOptions = [
  { key: 'SEMUA', label: 'Semua' },
  { key: 'BERJALAN', label: 'Berjalan' },
  { key: 'MENUNGGU_PEMBAYARAN', label: 'Menunggu Pembayaran' },
  { key: 'SELESAI', label: 'Selesai' },
  { key: 'DIBATALKAN', label: 'Dibatalkan' },
]

const filteredProjects = computed(() => {
  if (selectedStatus.value === 'SEMUA') return projects.value
  return projects.value.filter((p) => p.status === selectedStatus.value)
})

const activeCount = computed(
  () => projects.value.filter((p) => p.status === 'BERJALAN').length,
)

const totalProgressNotes = computed(() =>
  projects.value.reduce((sum, item) => sum + Number(item.progressCount || 0), 0),
)

const formatRupiah = (value) =>
  new Intl.NumberFormat('id-ID', {
    style: 'currency',
    currency: 'IDR',
    maximumFractionDigits: 0,
  }).format(Number(value) || 0)

const formatDate = (value) => {
  if (!value) return '-'
  return new Date(value).toLocaleDateString('id-ID', {
    day: 'numeric',
    month: 'short',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  })
}

const statusLabel = (status) => {
  const map = {
    MENUNGGU_PEMBAYARAN: 'Menunggu Pembayaran',
    BERJALAN: 'Sedang Berjalan',
    SELESAI: 'Selesai',
    DIBATALKAN: 'Dibatalkan',
  }
  return map[status] || status
}

const statusClass = (status) => {
  const map = {
    MENUNGGU_PEMBAYARAN: 'status-waiting',
    BERJALAN: 'status-running',
    SELESAI: 'status-done',
    DIBATALKAN: 'status-cancelled',
  }
  return map[status] || ''
}

const fetchProjects = async () => {
  isLoading.value = true
  errorMessage.value = ''
  try {
    const res = await projectProgressService.getFreelancerProjects()
    projects.value = Array.isArray(res?.data) ? res.data : []
  } catch (err) {
    errorMessage.value = err.message || 'Gagal memuat daftar proyek.'
  } finally {
    isLoading.value = false
  }
}

onMounted(fetchProjects)
</script>

<template>
  <main class="projects-page">
    <div class="page-container">
      <section class="page-header">
        <div>
          <span class="eyebrow">FREELANCER WORKSPACE</span>
          <h1>Proyek Saya</h1>
          <p>
            Kelola catatan progres pekerjaan secara berkala agar UMKM selalu mengetahui perkembangan proyek.
          </p>
        </div>

        <div class="summary-stats">
          <div class="stat-box">
            <span class="stat-label">Total Proyek</span>
            <strong class="stat-value">{{ projects.length }}</strong>
          </div>
          <div class="stat-divider"></div>
          <div class="stat-box">
            <span class="stat-label">Sedang Berjalan</span>
            <strong class="stat-value emerald">{{ activeCount }}</strong>
          </div>
          <div class="stat-divider"></div>
          <div class="stat-box">
            <span class="stat-label">Catatan Progres</span>
            <strong class="stat-value">{{ totalProgressNotes }}</strong>
          </div>
        </div>
      </section>

      <div class="filter-bar">
        <button
          v-for="opt in statusOptions"
          :key="opt.key"
          type="button"
          :class="['filter-pill', { active: selectedStatus === opt.key }]"
          @click="selectedStatus = opt.key"
        >
          {{ opt.label }}
        </button>
      </div>

      <div v-if="isLoading" class="state-card">
        Memuat daftar proyek...
      </div>

      <div v-else-if="errorMessage" class="state-card error">
        <p>{{ errorMessage }}</p>
        <button type="button" class="btn-retry" @click="fetchProjects">Coba Lagi</button>
      </div>

      <div v-else-if="filteredProjects.length === 0" class="state-card empty">
        <div class="empty-icon">📋</div>
        <h2>Belum Ada Proyek</h2>
        <p>
          {{
            selectedStatus === 'SEMUA'
              ? 'Proyek dari pesanan UMKM atau lamaran yang diterima akan tampil di sini.'
              : `Tidak ada proyek dengan status "${statusOptions.find((o) => o.key === selectedStatus)?.label}".`
          }}
        </p>
      </div>

      <section v-else class="project-grid">
        <article v-for="project in filteredProjects" :key="project.id" class="project-card">
          <div class="card-top">
            <div>
              <span class="project-code">PROYEK #{{ project.id }}</span>
              <h2>{{ project.servicePackageTitle || `Paket Jasa #${project.servicePackageId}` }}</h2>
              <span v-if="project.servicePackageCategory" class="category-chip">
                {{ project.servicePackageCategory }}
              </span>
            </div>
            <span :class="['status-badge', statusClass(project.status)]">
              {{ statusLabel(project.status) }}
            </span>
          </div>

          <div class="meta-grid">
            <div>
              <span class="meta-label">Klien UMKM</span>
              <strong>{{ project.umkmBusinessName || 'UMKM JEMARI' }}</strong>
            </div>
            <div>
              <span class="meta-label">Nilai Proyek</span>
              <strong class="price-text">{{ formatRupiah(project.price) }}</strong>
            </div>
          </div>

          <div v-if="project.notes" class="order-notes">
            <span class="meta-label">Catatan Pesanan</span>
            <p>{{ project.notes }}</p>
          </div>

          <div class="progress-summary">
            <div class="progress-header">
              <span>Progres Terkini ({{ project.progressCount || 0 }} catatan)</span>
              <strong>{{ project.latestProgressPercentage ?? 0 }}%</strong>
            </div>
            <div class="progress-track">
              <div
                class="progress-fill"
                :style="{ width: `${project.latestProgressPercentage ?? 0}%` }"
              ></div>
            </div>
            <p v-if="project.latestProgressTitle" class="latest-note">
              Terbaru: <strong>{{ project.latestProgressTitle }}</strong> • {{ formatDate(project.latestProgressAt) }}
            </p>
            <p v-else class="latest-note muted">
              Belum ada catatan progres yang ditambahkan.
            </p>
          </div>

          <div class="card-footer">
            <router-link :to="`/freelancer/projects/${project.id}`" class="btn-manage">
              Kelola Catatan Progres →
            </router-link>
          </div>
        </article>
      </section>
    </div>
  </main>
</template>

<style scoped>
.projects-page {
  min-height: calc(100vh - 64px);
  background: #f5f7f6;
  padding: 36px 20px 64px;
  color: #1f2937;
}

.page-container {
  max-width: 1120px;
  margin: 0 auto;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 24px;
  flex-wrap: wrap;
  margin-bottom: 24px;
}

.eyebrow {
  color: #087653;
  font-size: 11px;
  font-weight: 800;
  letter-spacing: 1.4px;
}

.page-header h1 {
  color: #174b39;
  font-size: 30px;
  margin: 6px 0;
}

.page-header p {
  color: #6b7280;
  margin: 0;
  max-width: 560px;
  line-height: 1.5;
}

.summary-stats {
  display: flex;
  align-items: center;
  gap: 18px;
  background: #ffffff;
  border: 1px solid #e5ece8;
  border-radius: 14px;
  padding: 14px 20px;
  box-shadow: 0 4px 14px rgba(23, 75, 57, 0.04);
}

.stat-box {
  display: flex;
  flex-direction: column;
}

.stat-label {
  font-size: 12px;
  color: #6b7280;
}

.stat-value {
  font-size: 20px;
  font-weight: 800;
  color: #111827;
}

.stat-value.emerald {
  color: #087653;
}

.stat-divider {
  width: 1px;
  height: 30px;
  background: #e5e7eb;
}

.filter-bar {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: 22px;
}

.filter-pill {
  background: #ffffff;
  border: 1px solid #dce6e0;
  color: #4b5563;
  padding: 8px 14px;
  border-radius: 10px;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.15s ease;
}

.filter-pill:hover,
.filter-pill.active {
  background: #ecfdf5;
  border-color: #087653;
  color: #087653;
}

.state-card {
  background: #ffffff;
  border: 1px solid #e5ece8;
  border-radius: 14px;
  padding: 48px 24px;
  text-align: center;
  color: #6b7280;
}

.state-card.error {
  color: #b42318;
  border-color: #fecaca;
  background: #fef2f2;
}

.btn-retry {
  margin-top: 12px;
  background: #087653;
  color: #ffffff;
  border: none;
  border-radius: 8px;
  padding: 9px 16px;
  font-weight: 600;
  cursor: pointer;
}

.empty-icon {
  font-size: 40px;
  margin-bottom: 10px;
}

.state-card.empty h2 {
  color: #174b39;
  margin: 0 0 8px;
}

.project-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(340px, 1fr));
  gap: 20px;
}

.project-card {
  background: #ffffff;
  border: 1px solid #e5ece8;
  border-radius: 16px;
  padding: 22px;
  display: flex;
  flex-direction: column;
  gap: 16px;
  box-shadow: 0 4px 16px rgba(23, 75, 57, 0.04);
}

.card-top {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
}

.project-code {
  font-size: 11px;
  font-weight: 800;
  letter-spacing: 0.8px;
  color: #087653;
}

.card-top h2 {
  margin: 4px 0 6px;
  font-size: 18px;
  color: #174b39;
}

.category-chip {
  display: inline-block;
  font-size: 12px;
  background: #f3f4f6;
  color: #374151;
  padding: 3px 9px;
  border-radius: 6px;
  font-weight: 500;
}

.status-badge {
  font-size: 12px;
  font-weight: 700;
  padding: 5px 11px;
  border-radius: 999px;
  white-space: nowrap;
}

.status-waiting {
  background: #fef3c7;
  color: #92400e;
}

.status-running {
  background: #d1fae5;
  color: #065f46;
}

.status-done {
  background: #dbeafe;
  color: #1e40af;
}

.status-cancelled {
  background: #fee2e2;
  color: #b91c1c;
}

.meta-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
  padding: 12px 0;
  border-top: 1px solid #f0f4f2;
  border-bottom: 1px solid #f0f4f2;
}

.meta-label {
  display: block;
  font-size: 11.5px;
  color: #6b7280;
  margin-bottom: 3px;
}

.price-text {
  color: #087653;
}

.order-notes p {
  margin: 0;
  font-size: 13.5px;
  color: #4b5563;
  line-height: 1.5;
}

.progress-summary {
  background: #f8faf9;
  border: 1px solid #e5ece8;
  border-radius: 12px;
  padding: 12px 14px;
}

.progress-header {
  display: flex;
  justify-content: space-between;
  font-size: 13px;
  color: #374151;
  margin-bottom: 8px;
}

.progress-track {
  width: 100%;
  height: 8px;
  background: #e5e7eb;
  border-radius: 999px;
  overflow: hidden;
}

.progress-fill {
  height: 100%;
  background: linear-gradient(90deg, #10b981, #087653);
  border-radius: 999px;
  transition: width 0.25s ease;
}

.latest-note {
  margin: 8px 0 0;
  font-size: 12px;
  color: #4b5563;
}

.latest-note.muted {
  color: #9ca3af;
}

.card-footer {
  margin-top: auto;
}

.btn-manage {
  display: block;
  text-align: center;
  text-decoration: none;
  background: #087653;
  color: #ffffff;
  font-weight: 700;
  font-size: 13.5px;
  padding: 11px 16px;
  border-radius: 10px;
  transition: background-color 0.15s ease;
}

.btn-manage:hover {
  background: #065f46;
}
</style>
