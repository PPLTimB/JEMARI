<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import WorkApprovalPanel from '@/components/WorkApprovalPanel.vue'
import { projectProgressService } from '../services/projectProgressService'

const route = useRoute()
const projectId = computed(() => Number(route.params.id))

const project = ref(null)
const notes = ref([])
const isLoading = ref(true)
const errorMessage = ref('')
const successMessage = ref('')

// Form modal state (Freelancer only)
const showFormModal = ref(false)
const isEditing = ref(false)
const editingNoteId = ref(null)
const isSaving = ref(false)
const modalError = ref('')

const form = ref({
  title: '',
  description: '',
  progressPercentage: 0,
  attachmentUrl: '',
})

// Delete confirmation modal state
const showDeleteModal = ref(false)
const noteToDelete = ref(null)
const isDeleting = ref(false)

const detectedRole = computed(() => {
  const rawUser = localStorage.getItem('user') || localStorage.getItem('jemari_user')
  if (rawUser) {
    try {
      const parsed = JSON.parse(rawUser)
      if (parsed?.role) {
        return String(parsed.role).replace(/^ROLE_/i, '').toUpperCase()
      }
    } catch (_) {}
  }

  const token =
    localStorage.getItem('jemari_token') ||
    localStorage.getItem('token') ||
    localStorage.getItem('accessToken')
  if (token && token.includes('.')) {
    try {
      const base64Url = token.split('.')[1]
      const base64 = base64Url.replace(/-/g, '+').replace(/_/g, '/')
      const payload = JSON.parse(window.atob(base64))
      const rawRole =
        payload.role ||
        (Array.isArray(payload.roles) ? payload.roles[0] : null) ||
        (Array.isArray(payload.authorities) ? payload.authorities[0] : null)
      if (rawRole) return String(rawRole).replace(/^ROLE_/i, '').toUpperCase()
    } catch (_) {}
  }

  return route.path.startsWith('/umkm/') ? 'UMKM' : 'FREELANCER'
})

const isFreelancer = computed(() => detectedRole.value === 'FREELANCER')
const backRoute = computed(() =>
  isFreelancer.value ? '/freelancer/projects' : '/umkm/projects',
)
const isProjectEditable = computed(
  () => !['DIBATALKAN', 'SELESAI'].includes(project.value?.status),
)
const latestPercentage = computed(() => {
  if (notes.value.length > 0) {
    return notes.value[0].progressPercentage ?? 0
  }
  return project.value?.latestProgressPercentage ?? 0
})

const formatRupiah = (value) =>
  new Intl.NumberFormat('id-ID', {
    style: 'currency',
    currency: 'IDR',
    maximumFractionDigits: 0,
  }).format(Number(value) || 0)

const formatDateTime = (value) => {
  if (!value) return '-'
  return new Date(value).toLocaleDateString('id-ID', {
    day: 'numeric',
    month: 'long',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  })
}

const isEdited = (note) => {
  if (!note?.createdAt || !note?.updatedAt) return false
  return new Date(note.updatedAt).getTime() - new Date(note.createdAt).getTime() > 2000
}

const isSafeUrl = (url) => {
  if (!url || typeof url !== 'string') return false
  const trimmed = url.trim().toLowerCase()
  return trimmed.startsWith('http://') || trimmed.startsWith('https://') || trimmed.startsWith('/')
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

const loadProjectAndNotes = async () => {
  isLoading.value = true
  errorMessage.value = ''
  try {
    const [projectRes, notesRes] = await Promise.all([
      isFreelancer.value
        ? projectProgressService.getFreelancerProjectById(projectId.value)
        : projectProgressService.getUmkmProjectById(projectId.value),
      projectProgressService.getProgressNotes(projectId.value),
    ])
    project.value = projectRes?.data || null
    notes.value = Array.isArray(notesRes?.data) ? notesRes.data : []
  } catch (err) {
    errorMessage.value = err.message || 'Gagal memuat detail progres proyek.'
  } finally {
    isLoading.value = false
  }
}

const openCreateModal = () => {
  isEditing.value = false
  editingNoteId.value = null
  modalError.value = ''
  form.value = {
    title: '',
    description: '',
    progressPercentage: latestPercentage.value,
    attachmentUrl: '',
  }
  showFormModal.value = true
}

const openEditModal = (note) => {
  isEditing.value = true
  editingNoteId.value = note.id
  modalError.value = ''
  form.value = {
    title: note.title || '',
    description: note.description || '',
    progressPercentage: note.progressPercentage ?? 0,
    attachmentUrl: note.attachmentUrl || '',
  }
  showFormModal.value = true
}

const closeFormModal = () => {
  showFormModal.value = false
  modalError.value = ''
}

const submitForm = async () => {
  modalError.value = ''
  successMessage.value = ''

  if (!form.value.title.trim()) {
    modalError.value = 'Judul catatan progres wajib diisi.'
    return
  }
  if (!form.value.description.trim()) {
    modalError.value = 'Deskripsi catatan progres wajib diisi.'
    return
  }
  const pct = Number(form.value.progressPercentage)
  if (Number.isNaN(pct) || pct < 0 || pct > 100) {
    modalError.value = 'Persentase progres harus antara 0% hingga 100%.'
    return
  }
  if (form.value.attachmentUrl.trim() && !isSafeUrl(form.value.attachmentUrl)) {
    modalError.value = 'Tautan lampiran harus diawali http://, https://, atau /.'
    return
  }

  const payload = {
    title: form.value.title.trim(),
    description: form.value.description.trim(),
    progressPercentage: Math.round(pct),
    attachmentUrl: form.value.attachmentUrl.trim() || null,
  }

  isSaving.value = true
  try {
    if (isEditing.value) {
      await projectProgressService.updateProgressNote(
        projectId.value,
        editingNoteId.value,
        payload,
      )
      successMessage.value = 'Catatan progres berhasil diperbarui.'
    } else {
      await projectProgressService.createProgressNote(projectId.value, payload)
      successMessage.value = 'Catatan progres baru berhasil ditambahkan.'
    }
    showFormModal.value = false
    await loadProjectAndNotes()
  } catch (err) {
    modalError.value = err.message || 'Gagal menyimpan catatan progres.'
  } finally {
    isSaving.value = false
  }
}

const confirmDelete = (note) => {
  noteToDelete.value = note
  showDeleteModal.value = true
}

const handleDelete = async () => {
  if (!noteToDelete.value) return
  isDeleting.value = true
  errorMessage.value = ''
  successMessage.value = ''
  try {
    await projectProgressService.deleteProgressNote(projectId.value, noteToDelete.value.id)
    showDeleteModal.value = false
    noteToDelete.value = null
    successMessage.value = 'Catatan progres berhasil dihapus.'
    await loadProjectAndNotes()
  } catch (err) {
    errorMessage.value = err.message || 'Gagal menghapus catatan progres.'
    showDeleteModal.value = false
  } finally {
    isDeleting.value = false
  }
}

onMounted(loadProjectAndNotes)
</script>

<template>
  <main class="progress-page">
    <div class="page-container">
      <div class="top-nav-row">
        <router-link :to="backRoute" class="back-link">
          ← Kembali ke Daftar Proyek
        </router-link>
        <button type="button" class="btn-refresh" @click="loadProjectAndNotes" :disabled="isLoading">
          ↻ Muat Ulang
        </button>
      </div>

      <div v-if="successMessage" class="alert alert-success">
        <span>✅ {{ successMessage }}</span>
        <button type="button" class="alert-close" @click="successMessage = ''">×</button>
      </div>

      <div v-if="errorMessage" class="alert alert-error">
        <span>⚠️ {{ errorMessage }}</span>
      </div>

      <div v-if="isLoading" class="state-card">
        Memuat detail proyek dan catatan progres...
      </div>

      <template v-else-if="project">
        <!-- Project Overview Card -->
        <section class="project-overview-card">
          <div class="overview-header">
            <div>
              <span class="project-code">PROYEK #{{ project.id }}</span>
              <h1>
                {{ project.servicePackageTitle || `Paket Jasa #${project.servicePackageId}` }}
              </h1>
              <p class="subtitle">
                <template v-if="isFreelancer">
                  Klien UMKM: <strong>{{ project.umkmBusinessName || 'UMKM JEMARI' }}</strong>
                </template>
                <template v-else>
                  Pantau catatan perkembangan pekerjaan langsung dari freelancer Anda.
                </template>
              </p>
            </div>
            <span :class="['status-badge', statusClass(project.status)]">
              {{ statusLabel(project.status) }}
            </span>
          </div>

          <div class="overview-meta">
            <div class="meta-item">
              <span>Kategori</span>
              <strong>{{ project.servicePackageCategory || 'Jasa Digital' }}</strong>
            </div>
            <div class="meta-item">
              <span>Nilai Kesepakatan</span>
              <strong class="emerald">{{ formatRupiah(project.price) }}</strong>
            </div>
            <div class="meta-item">
              <span>Total Catatan Progres</span>
              <strong>{{ notes.length }} Catatan</strong>
            </div>
            <div class="meta-item">
              <span>Progres Keseluruhan</span>
              <strong class="emerald">{{ latestPercentage }}%</strong>
            </div>
          </div>

          <div class="overall-progress-wrap">
            <div class="progress-bar-bg">
              <div class="progress-bar-fill" :style="{ width: `${latestPercentage}%` }"></div>
            </div>
          </div>

          <div v-if="project.notes" class="order-notes-box">
            <span>Catatan Awal Pesanan</span>
            <p>{{ project.notes }}</p>
          </div>
        </section>

        <WorkApprovalPanel :projectId="projectId" :projectStatus="project.status" />

        <div v-if="isFreelancer && !isProjectEditable" class="alert alert-warning">
          Proyek ini berstatus <strong>{{ statusLabel(project.status) }}</strong>.
          Catatan progres tidak dapat ditambahkan, diubah, atau dihapus.
        </div>

        <!-- Progress Timeline Section -->
        <section class="timeline-section">
          <div class="section-header">
            <div>
              <h2>Catatan Progres Pekerjaan</h2>
              <p>
                {{
                  isFreelancer
                    ? 'Catat setiap pencapaian pekerjaan agar UMKM mendapatkan informasi perkembangan yang transparan.'
                    : 'Riwayat pembaruan progres pekerjaan dari freelancer (terbaru di atas).'
                }}
              </p>
            </div>

            <button
              v-if="isFreelancer && isProjectEditable"
              type="button"
              class="btn-add"
              @click="openCreateModal"
            >
              + Tambah Catatan Progres
            </button>
          </div>

          <div v-if="notes.length === 0" class="empty-timeline">
            <div class="empty-icon">📝</div>
            <h3>Belum Ada Catatan Progres</h3>
            <p>
              {{
                isFreelancer
                  ? isProjectEditable
                    ? 'Tambahkan catatan progres pertama Anda untuk memberi tahu UMKM mengenai tahapan awal pengerjaan.'
                    : 'Tidak ada catatan progres pada proyek yang sudah selesai atau dibatalkan.'
                  : 'Freelancer belum menambahkan catatan progres untuk proyek ini.'
              }}
            </p>
            <button
              v-if="isFreelancer && isProjectEditable"
              type="button"
              class="btn-add"
              @click="openCreateModal"
            >
              + Buat Catatan Pertama
            </button>
          </div>

          <div v-else class="timeline-list">
            <article v-for="note in notes" :key="note.id" class="timeline-card">
              <div class="timeline-marker">
                <span class="pct-pill">{{ note.progressPercentage }}%</span>
              </div>

              <div class="timeline-body">
                <div class="note-header">
                  <div>
                    <h3>{{ note.title }}</h3>
                    <p class="note-meta">
                      Oleh <strong>{{ note.freelancerName || 'Freelancer' }}</strong>
                      • {{ formatDateTime(note.createdAt) }}
                      <span v-if="isEdited(note)" class="edited-tag">
                        (Diperbarui {{ formatDateTime(note.updatedAt) }})
                      </span>
                    </p>
                  </div>

                  <div v-if="isFreelancer && isProjectEditable" class="note-actions">
                    <button type="button" class="btn-edit" @click="openEditModal(note)">
                      Ubah
                    </button>
                    <button type="button" class="btn-delete" @click="confirmDelete(note)">
                      Hapus
                    </button>
                  </div>
                </div>

                <p class="note-description">{{ note.description }}</p>

                <div v-if="note.attachmentUrl && isSafeUrl(note.attachmentUrl)" class="note-attachment">
                  <a
                    :href="note.attachmentUrl"
                    target="_blank"
                    rel="noopener noreferrer"
                    class="attachment-link"
                  >
                    📎 Buka Lampiran / Preview Hasil
                  </a>
                </div>
              </div>
            </article>
          </div>
        </section>
      </template>
    </div>

    <!-- Modal Tambah / Ubah Catatan Progres -->
    <div v-if="showFormModal" class="modal-overlay" @click.self="closeFormModal">
      <section class="modal-box">
        <div class="modal-header">
          <div>
            <h3>{{ isEditing ? 'Ubah Catatan Progres' : 'Tambah Catatan Progres' }}</h3>
            <p>Sampaikan perkembangan terbaru pekerjaan secara jelas kepada UMKM.</p>
          </div>
          <button type="button" class="btn-close" @click="closeFormModal">×</button>
        </div>

        <form @submit.prevent="submitForm" class="modal-form">
          <div v-if="modalError" class="alert alert-error">
            {{ modalError }}
          </div>

          <div class="form-group">
            <label for="progress-title">Judul Tahapan / Progres <span class="req">*</span></label>
            <input
              id="progress-title"
              v-model="form.title"
              type="text"
              maxlength="150"
              placeholder="Contoh: Sketsa Awal Logo & Palet Warna"
              required
            />
          </div>

          <div class="form-group">
            <label for="progress-pct">
              Persentase Progres Keseluruhan: <strong>{{ form.progressPercentage }}%</strong>
            </label>
            <div class="pct-controls">
              <input
                id="progress-pct"
                v-model.number="form.progressPercentage"
                type="range"
                min="0"
                max="100"
                step="5"
                class="range-input"
              />
              <input
                v-model.number="form.progressPercentage"
                type="number"
                min="0"
                max="100"
                class="number-input"
                required
              />
            </div>
            <div class="preset-row">
              <button
                v-for="preset in [25, 50, 75, 100]"
                :key="preset"
                type="button"
                :class="['preset-btn', { active: form.progressPercentage === preset }]"
                @click="form.progressPercentage = preset"
              >
                {{ preset }}%
              </button>
            </div>
          </div>

          <div class="form-group">
            <label for="progress-desc">Catatan Perkembangan Pekerjaan <span class="req">*</span></label>
            <textarea
              id="progress-desc"
              v-model="form.description"
              rows="5"
              maxlength="5000"
              placeholder="Jelaskan apa yang sudah dikerjakan, hasil sementara, atau hal yang perlu dikonfirmasi UMKM..."
              required
            ></textarea>
          </div>

          <div class="form-group">
            <label for="progress-attachment">Tautan Lampiran / Preview (Opsional)</label>
            <input
              id="progress-attachment"
              v-model="form.attachmentUrl"
              type="text"
              maxlength="500"
              placeholder="https://drive.google.com/... atau https://figma.com/..."
            />
          </div>

          <div class="modal-actions">
            <button type="button" class="btn-cancel" @click="closeFormModal">Batal</button>
            <button type="submit" class="btn-add" :disabled="isSaving">
              {{ isSaving ? 'Menyimpan...' : isEditing ? 'Simpan Perubahan' : 'Simpan Catatan' }}
            </button>
          </div>
        </form>
      </section>
    </div>

    <!-- Modal Konfirmasi Hapus -->
    <div v-if="showDeleteModal" class="modal-overlay" @click.self="showDeleteModal = false">
      <section class="modal-box modal-sm">
        <h3>Hapus Catatan Progres?</h3>
        <p>
          Catatan <strong>"{{ noteToDelete?.title }}"</strong> akan dihapus permanen dan tidak lagi tampil di lini masa UMKM.
        </p>
        <div class="modal-actions">
          <button type="button" class="btn-cancel" @click="showDeleteModal = false">Batal</button>
          <button
            type="button"
            class="btn-danger"
            :disabled="isDeleting"
            @click="handleDelete"
          >
            {{ isDeleting ? 'Menghapus...' : 'Ya, Hapus' }}
          </button>
        </div>
      </section>
    </div>
  </main>
</template>

<style scoped>
.progress-page {
  min-height: calc(100vh - 64px);
  background: #f5f7f6;
  padding: 32px 20px 64px;
  color: #1f2937;
}

.page-container {
  max-width: 960px;
  margin: 0 auto;
}

.top-nav-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 18px;
}

.back-link {
  text-decoration: none;
  color: #087653;
  font-weight: 700;
  font-size: 14px;
}

.back-link:hover {
  text-decoration: underline;
}

.btn-refresh {
  background: #ffffff;
  border: 1px solid #d1d5db;
  border-radius: 8px;
  padding: 7px 13px;
  font-size: 13px;
  font-weight: 600;
  color: #374151;
  cursor: pointer;
}

.btn-refresh:hover {
  background: #f9fafb;
}

.alert {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 16px;
  border-radius: 10px;
  margin-bottom: 18px;
  font-size: 13.5px;
  font-weight: 500;
}

.alert-success {
  background: #ecfdf5;
  border: 1px solid #a7f3d0;
  color: #065f46;
}

.alert-error {
  background: #fef2f2;
  border: 1px solid #fecaca;
  color: #b42318;
}

.alert-warning {
  background: #fffbeb;
  border: 1px solid #fde68a;
  color: #92400e;
}

.alert-close {
  background: none;
  border: none;
  font-size: 18px;
  cursor: pointer;
  color: inherit;
}

.state-card {
  background: #ffffff;
  border: 1px solid #e5ece8;
  border-radius: 14px;
  padding: 48px 24px;
  text-align: center;
  color: #6b7280;
}

.project-overview-card {
  background: #ffffff;
  border: 1px solid #e5ece8;
  border-radius: 16px;
  padding: 24px;
  margin-bottom: 24px;
  box-shadow: 0 4px 16px rgba(23, 75, 57, 0.04);
}

.overview-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16px;
  flex-wrap: wrap;
}

.project-code {
  font-size: 11px;
  font-weight: 800;
  letter-spacing: 0.9px;
  color: #087653;
}

.overview-header h1 {
  margin: 4px 0 6px;
  font-size: 24px;
  color: #174b39;
}

.subtitle {
  margin: 0;
  color: #6b7280;
  font-size: 14px;
}

.status-badge {
  font-size: 12.5px;
  font-weight: 700;
  padding: 6px 13px;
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

.overview-meta {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;
  margin: 20px 0 14px;
  padding: 16px 0;
  border-top: 1px solid #f0f4f2;
  border-bottom: 1px solid #f0f4f2;
}

.meta-item span {
  display: block;
  font-size: 12px;
  color: #6b7280;
  margin-bottom: 4px;
}

.meta-item strong {
  font-size: 15px;
  color: #111827;
}

.meta-item strong.emerald {
  color: #087653;
}

.overall-progress-wrap {
  margin-bottom: 14px;
}

.progress-bar-bg {
  width: 100%;
  height: 10px;
  background: #e5e7eb;
  border-radius: 999px;
  overflow: hidden;
}

.progress-bar-fill {
  height: 100%;
  background: linear-gradient(90deg, #10b981, #087653);
  border-radius: 999px;
  transition: width 0.3s ease;
}

.order-notes-box {
  background: #f8faf9;
  border: 1px solid #e5ece8;
  border-radius: 10px;
  padding: 12px 14px;
}

.order-notes-box span {
  display: block;
  font-size: 11.5px;
  font-weight: 700;
  color: #6b7280;
  margin-bottom: 4px;
}

.order-notes-box p {
  margin: 0;
  font-size: 13.5px;
  color: #374151;
}

.timeline-section {
  background: #ffffff;
  border: 1px solid #e5ece8;
  border-radius: 16px;
  padding: 24px;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
  margin-bottom: 22px;
}

.section-header h2 {
  margin: 0 0 4px;
  font-size: 20px;
  color: #174b39;
}

.section-header p {
  margin: 0;
  font-size: 13.5px;
  color: #6b7280;
}

.btn-add {
  background: #087653;
  color: #ffffff;
  border: none;
  border-radius: 10px;
  padding: 10px 18px;
  font-size: 13.5px;
  font-weight: 700;
  cursor: pointer;
}

.btn-add:hover {
  background: #065f46;
}

.btn-add:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.empty-timeline {
  text-align: center;
  padding: 44px 20px;
  background: #f8faf9;
  border: 1px dashed #cbd5e1;
  border-radius: 14px;
}

.empty-icon {
  font-size: 38px;
  margin-bottom: 8px;
}

.empty-timeline h3 {
  margin: 0 0 6px;
  color: #174b39;
}

.empty-timeline p {
  margin: 0 0 18px;
  color: #6b7280;
  font-size: 14px;
}

.timeline-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.timeline-card {
  display: flex;
  gap: 16px;
  border: 1px solid #e5ece8;
  border-radius: 14px;
  padding: 18px;
  background: #fcfdfd;
}

.timeline-marker {
  flex-shrink: 0;
}

.pct-pill {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 54px;
  height: 36px;
  border-radius: 10px;
  background: #ecfdf5;
  border: 1px solid #a7f3d0;
  color: #087653;
  font-weight: 800;
  font-size: 13.5px;
}

.timeline-body {
  flex: 1;
  min-width: 0;
}

.note-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
  flex-wrap: wrap;
}

.note-header h3 {
  margin: 0 0 4px;
  font-size: 16.5px;
  color: #111827;
}

.note-meta {
  margin: 0;
  font-size: 12px;
  color: #6b7280;
}

.edited-tag {
  color: #9ca3af;
}

.note-actions {
  display: flex;
  gap: 8px;
}

.btn-edit {
  background: #eff6ff;
  color: #1d4ed8;
  border: 1px solid #bfdbfe;
  border-radius: 8px;
  padding: 6px 12px;
  font-size: 12.5px;
  font-weight: 700;
  cursor: pointer;
}

.btn-delete {
  background: #fef2f2;
  color: #b91c1c;
  border: 1px solid #fecaca;
  border-radius: 8px;
  padding: 6px 12px;
  font-size: 12.5px;
  font-weight: 700;
  cursor: pointer;
}

.note-description {
  margin: 12px 0 0;
  color: #374151;
  font-size: 14px;
  line-height: 1.65;
  white-space: pre-line;
}

.note-attachment {
  margin-top: 12px;
}

.attachment-link {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  text-decoration: none;
  background: #f0fdf4;
  border: 1px solid #bbf7d0;
  color: #15803d;
  font-size: 13px;
  font-weight: 600;
  padding: 7px 12px;
  border-radius: 8px;
}

.attachment-link:hover {
  background: #dcfce7;
}

/* Modal */
.modal-overlay {
  position: fixed;
  inset: 0;
  background: rgba(15, 35, 25, 0.55);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
  z-index: 1000;
}

.modal-box {
  background: #ffffff;
  border-radius: 16px;
  padding: 26px;
  width: 100%;
  max-width: 560px;
  max-height: 90vh;
  overflow-y: auto;
  box-shadow: 0 20px 45px rgba(0, 0, 0, 0.2);
}

.modal-sm {
  max-width: 440px;
}

.modal-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 18px;
}

.modal-header h3,
.modal-sm h3 {
  margin: 0 0 4px;
  color: #174b39;
  font-size: 20px;
}

.modal-header p,
.modal-sm p {
  margin: 0;
  font-size: 13.5px;
  color: #6b7280;
  line-height: 1.5;
}

.btn-close {
  background: #f3f4f6;
  border: none;
  border-radius: 8px;
  width: 32px;
  height: 32px;
  font-size: 18px;
  cursor: pointer;
}

.form-group {
  margin-bottom: 16px;
}

.form-group label {
  display: block;
  font-size: 13px;
  font-weight: 700;
  color: #1f2937;
  margin-bottom: 6px;
}

.req {
  color: #dc2626;
}

.form-group input[type='text'],
.form-group textarea {
  width: 100%;
  box-sizing: border-box;
  border: 1px solid #d1d5db;
  border-radius: 8px;
  padding: 10px 12px;
  font: inherit;
  font-size: 14px;
}

.pct-controls {
  display: flex;
  align-items: center;
  gap: 12px;
}

.range-input {
  flex: 1;
  accent-color: #087653;
}

.number-input {
  width: 76px;
  border: 1px solid #d1d5db;
  border-radius: 8px;
  padding: 8px;
  text-align: center;
  font-weight: 700;
}

.preset-row {
  display: flex;
  gap: 8px;
  margin-top: 8px;
}

.preset-btn {
  background: #f3f4f6;
  border: 1px solid #e5e7eb;
  border-radius: 6px;
  padding: 4px 10px;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
}

.preset-btn.active {
  background: #ecfdf5;
  border-color: #087653;
  color: #087653;
}

.modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 20px;
}

.btn-cancel {
  background: #f3f4f6;
  color: #374151;
  border: none;
  border-radius: 10px;
  padding: 10px 16px;
  font-weight: 700;
  cursor: pointer;
}

.btn-danger {
  background: #dc2626;
  color: #ffffff;
  border: none;
  border-radius: 10px;
  padding: 10px 16px;
  font-weight: 700;
  cursor: pointer;
}

@media (max-width: 700px) {
  .overview-meta {
    grid-template-columns: repeat(2, 1fr);
  }
  .timeline-card {
    flex-direction: column;
  }
}
</style>
