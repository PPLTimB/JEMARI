
<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import workResultService from '../../services/workResultService'

const projects = ref([])
const selectedProjectId = ref('')
const workResults = ref([])

const isLoading = ref(true)
const isLoadingFiles = ref(false)
const isUploading = ref(false)
const errorMessage = ref('')
const successMessage = ref('')

const selectedFile = ref(null)
const replacingFileId = ref(null)
const fileInput = ref(null)

const MAX_FILE_SIZE = 10 * 1024 * 1024

const selectedProject = computed(() =>
  projects.value.find(
    project => String(project.id) === String(selectedProjectId.value)
  )
)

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
    PENDING: 'Menunggu Persetujuan',
    APPROVED: 'Disetujui'
  }

  return labels[status] || status || '-'
}

const fetchProjects = async () => {
  isLoading.value = true
  errorMessage.value = ''

  try {
    const response = await workResultService.getMyProjects()
    projects.value = response.data?.data || []

    if (projects.value.length > 0) {
      selectedProjectId.value = String(projects.value[0].id)
    }
  } catch (error) {
    console.error('Gagal mengambil proyek:', error)
    errorMessage.value =
      error.response?.data?.message ||
      'Gagal memuat daftar proyek.'
  } finally {
    isLoading.value = false
  }
}

const fetchWorkResults = async () => {
  if (!selectedProjectId.value) {
    workResults.value = []
    return
  }

  isLoadingFiles.value = true
  errorMessage.value = ''

  try {
    const response = await workResultService.getWorkResults(
      selectedProjectId.value
    )

    workResults.value = response.data?.data || []
  } catch (error) {
    console.error('Gagal mengambil berkas:', error)
    errorMessage.value =
      error.response?.data?.message ||
      'Gagal memuat berkas hasil pekerjaan.'
  } finally {
    isLoadingFiles.value = false
  }
}

watch(selectedProjectId, fetchWorkResults)

const handleFileChange = (event) => {
  selectedFile.value = event.target.files?.[0] || null
}

const resetFileInput = () => {
  selectedFile.value = null
  replacingFileId.value = null

  if (fileInput.value) {
    fileInput.value.value = ''
  }
}

const submitFile = async () => {
  if (!selectedFile.value) {
    errorMessage.value = 'Pilih berkas terlebih dahulu.'
    return
  }

  if (selectedFile.value.size > MAX_FILE_SIZE) {
    errorMessage.value = 'Ukuran berkas maksimal 10 MB.'
    return
  }

  const formData = new FormData()
  formData.append('file', selectedFile.value)

  isUploading.value = true
  errorMessage.value = ''
  successMessage.value = ''

  try {
    if (replacingFileId.value) {
      await workResultService.replaceWorkResult(
        replacingFileId.value,
        formData
      )

      successMessage.value = 'Berkas berhasil diganti.'
    } else {
      await workResultService.uploadWorkResult(
        selectedProjectId.value,
        formData
      )

      successMessage.value = 'Berkas berhasil diunggah.'
    }

    resetFileInput()
    await fetchWorkResults()
  } catch (error) {
    console.error('Gagal mengunggah berkas:', error)
    errorMessage.value =
      error.response?.data?.message ||
      'Gagal menyimpan berkas hasil pekerjaan.'
  } finally {
    isUploading.value = false
  }
}

const startReplace = (item) => {
  if (item.approvalStatus === 'APPROVED') return

  replacingFileId.value = item.id
  selectedFile.value = null

  if (fileInput.value) {
    fileInput.value.value = ''
    fileInput.value.click()
  }
}

watch(selectedFile, (file) => {
  if (file && replacingFileId.value) {
    submitFile()
  }
})

const downloadFile = async (item) => {
  errorMessage.value = ''

  try {
    const response = await workResultService.downloadWorkResult(item.id)

    const url = window.URL.createObjectURL(response.data)
    const link = document.createElement('a')

    link.href = url
    link.download = item.fileName || `berkas-${item.id}`

    document.body.appendChild(link)
    link.click()
    link.remove()

    window.URL.revokeObjectURL(url)
  } catch (error) {
    console.error('Gagal mengunduh berkas:', error)
    errorMessage.value =
      error.response?.data?.message ||
      'Gagal mengunduh berkas.'
  }
}

const deleteFile = async (item) => {
  if (item.approvalStatus === 'APPROVED') return

  const confirmed = window.confirm(
    `Yakin ingin menghapus berkas "${item.fileName}"?`
  )

  if (!confirmed) return

  errorMessage.value = ''
  successMessage.value = ''

  try {
    await workResultService.deleteWorkResult(item.id)

    successMessage.value = 'Berkas berhasil dihapus.'
    await fetchWorkResults()
  } catch (error) {
    console.error('Gagal menghapus berkas:', error)
    errorMessage.value =
      error.response?.data?.message ||
      'Gagal menghapus berkas.'
  }
}

onMounted(fetchProjects)
</script>

<template>
  <main class="work-results-page">
    <div class="page-container">
      <section class="page-heading">
        <span class="eyebrow">FREELANCER WORKSPACE</span>
        <h1>Hasil Pekerjaan</h1>
        <p>
          Unggah dan kelola berkas hasil pekerjaan untuk ditinjau oleh UMKM.
        </p>
      </section>

      <div v-if="successMessage" class="message success-message">
        {{ successMessage }}
      </div>

      <div v-if="errorMessage" class="message error-message">
        {{ errorMessage }}
      </div>

      <div v-if="isLoading" class="state-card">
        Memuat daftar proyek...
      </div>

      <div v-else-if="projects.length === 0" class="empty-state">
        <div class="empty-icon">📁</div>
        <h2>Belum Ada Proyek</h2>
        <p>
          Kamu belum memiliki proyek yang dapat dikelola hasil pekerjaannya.
        </p>
      </div>

      <template v-else>
        <section class="project-selector">
          <label for="projectSelect">Pilih Proyek</label>

          <select id="projectSelect" v-model="selectedProjectId">
            <option
              v-for="project in projects"
              :key="project.id"
              :value="String(project.id)"
            >
              Proyek #{{ project.id }} - {{ project.notes || 'Tanpa keterangan' }}
            </option>
          </select>

          <div v-if="selectedProject" class="project-detail">
            <span>Status Proyek</span>
            <strong>{{ selectedProject.status }}</strong>
          </div>
        </section>

        <section class="upload-card">
          <div>
            <h2>Unggah Hasil Pekerjaan</h2>
            <p>Pilih berkas yang ingin dikirimkan kepada UMKM.</p>
          </div>

          <form @submit.prevent="submitFile">
            <div class="form-group">
              <label for="workFile">Pilih Berkas</label>

              <input
                id="workFile"
                ref="fileInput"
                type="file"
                @change="handleFileChange"
                required
              />

              <small>Ukuran maksimal 10 MB.</small>
            </div>

            <p v-if="selectedFile" class="selected-file">
              Berkas dipilih: {{ selectedFile.name }}
            </p>

            <div class="upload-actions">
              <button
                v-if="replacingFileId"
                type="button"
                class="cancel-button"
                @click="resetFileInput"
              >
                Batal Ganti
              </button>

              <button
                type="submit"
                class="primary-button"
                :disabled="isUploading || !selectedFile"
              >
                {{ isUploading
                  ? 'Menyimpan...'
                  : replacingFileId
                    ? 'Simpan Berkas Pengganti'
                    : 'Unggah Berkas'
                }}
              </button>
            </div>
          </form>
        </section>

        <section class="results-section">
          <div class="section-heading">
            <div>
              <h2>Daftar Berkas</h2>
              <p>Berkas hasil pekerjaan pada proyek yang dipilih.</p>
            </div>

            <span class="file-count">
              {{ workResults.length }} Berkas
            </span>
          </div>

          <div v-if="isLoadingFiles" class="state-card">
            Memuat daftar berkas...
          </div>

          <div v-else-if="workResults.length === 0" class="empty-state">
            <div class="empty-icon">📄</div>
            <h2>Belum Ada Berkas</h2>
            <p>Unggah hasil pekerjaan pertamamu untuk proyek ini.</p>
          </div>

          <div v-else class="results-list">
            <article
              v-for="item in workResults"
              :key="item.id"
              class="result-card"
            >
              <div class="file-icon">📎</div>

              <div class="file-information">
                <h3>{{ item.fileName || `Berkas #${item.id}` }}</h3>

                <p>
                  Diunggah {{ formatDate(item.createdAt) }}
                </p>

                <span
                  class="status-badge"
                  :class="String(item.approvalStatus).toLowerCase()"
                >
                  {{ statusLabel(item.approvalStatus) }}
                </span>
              </div>

              <div class="file-actions">
                <button
                  type="button"
                  class="download-button"
                  @click="downloadFile(item)"
                >
                  Unduh
                </button>

                <template v-if="item.approvalStatus !== 'APPROVED'">
                  <button
                    type="button"
                    class="edit-button"
                    @click="startReplace(item)"
                  >
                    Ganti
                  </button>

                  <button
                    type="button"
                    class="delete-button"
                    @click="deleteFile(item)"
                  >
                    Hapus
                  </button>
                </template>
              </div>
            </article>
          </div>
        </section>
      </template>
    </div>
  </main>
</template>

<style scoped>
.work-results-page {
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
.upload-card p,
.section-heading p {
  color: #718078;
  line-height: 1.6;
}

.project-selector,
.upload-card,
.result-card,
.empty-state,
.state-card {
  background: white;
  border: 1px solid #e5ece8;
  border-radius: 15px;
  padding: 24px;
  box-shadow: 0 5px 20px rgba(25, 70, 50, 0.04);
}

.project-selector {
  margin-bottom: 22px;
}

.project-selector label,
.form-group label {
  display: block;
  color: #174b39;
  font-size: 13px;
  font-weight: 700;
  margin-bottom: 10px;
}

.project-selector select,
.form-group input {
  width: 100%;
  box-sizing: border-box;
  border: 1px solid #dce6e0;
  border-radius: 8px;
  padding: 12px;
  font: inherit;
  background: white;
}

.project-detail {
  display: flex;
  justify-content: space-between;
  margin-top: 15px;
  padding-top: 15px;
  border-top: 1px solid #edf1ef;
  font-size: 13px;
}

.project-detail span {
  color: #829088;
}

.project-detail strong {
  color: #174b39;
}

.upload-card {
  margin-bottom: 30px;
}

.upload-card h2,
.section-heading h2 {
  color: #174b39;
  margin-top: 0;
}

.form-group {
  margin-top: 20px;
}

.form-group small {
  display: block;
  color: #829088;
  margin-top: 8px;
}

.selected-file {
  color: #087653 !important;
  font-size: 13px;
}

.upload-actions,
.file-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 9px;
  margin-top: 15px;
}

.primary-button,
.cancel-button,
.download-button,
.edit-button,
.delete-button {
  border: none;
  border-radius: 8px;
  padding: 10px 15px;
  font-weight: 700;
  cursor: pointer;
  font-size: 12px;
}

.primary-button {
  background: #087653;
  color: white;
}

.cancel-button {
  background: #edf1ef;
  color: #526159;
}

.primary-button:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.section-heading {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 18px;
}

.file-count {
  color: #087653;
  background: #e8f5ef;
  border-radius: 20px;
  padding: 7px 12px;
  font-size: 12px;
  font-weight: 700;
}

.results-list {
  display: grid;
  gap: 14px;
}

.result-card {
  display: flex;
  align-items: center;
  gap: 16px;
}

.file-icon {
  font-size: 28px;
}

.file-information {
  flex: 1;
  min-width: 0;
}

.file-information h3 {
  color: #174b39;
  margin: 0 0 7px;
  overflow-wrap: anywhere;
}

.file-information p {
  color: #829088;
  font-size: 12px;
}

.status-badge {
  display: inline-block;
  border-radius: 20px;
  padding: 6px 10px;
  font-size: 11px;
  font-weight: 700;
}

.pending {
  background: #fff4d9;
  color: #946200;
}

.approved {
  background: #e5f5eb;
  color: #087653;
}

.download-button {
  background: #e8f5ef;
  color: #087653;
}

.edit-button {
  background: #edf1ef;
  color: #526159;
}

.delete-button {
  background: #fff0ef;
  color: #b42318;
}

.empty-state,
.state-card {
  text-align: center;
  padding: 45px 20px;
}

.empty-icon {
  font-size: 38px;
}

.empty-state h2 {
  color: #174b39;
}

.empty-state p {
  color: #718078;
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

@media (max-width: 650px) {
  .result-card {
    align-items: flex-start;
    flex-wrap: wrap;
  }

  .file-information {
    flex-basis: calc(100% - 55px);
  }

  .file-actions {
    width: 100%;
  }

  .section-heading {
    align-items: flex-start;
    gap: 10px;
  }
}
</style>
