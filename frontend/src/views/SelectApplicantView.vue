<template>
  <div class="select-applicant-page">
    <div class="page-header">
      <div>
        <h1>Pilih Pelamar</h1>
        <p>Pilih salah satu pelamar untuk dibuatkan proyek</p>
      </div>
    </div>

    <div v-if="loading" class="state-message">
      Memproses pemilihan pelamar...
    </div>

    <div v-else-if="applicationIdError" class="state-message error">
      {{ applicationIdError }}
      <button @click="checkApplicationId" class="back-button">Coba Lagi</button>
      <router-link to="/umkm/shortlist" class="back-button">Kembali ke Shortlist</router-link>
    </div>

    <div v-else-if="!isValidApplicationId" class="state-message error">
      ID pelamar tidak valid: "{{ applicationIdParam }}".
      <router-link to="/umkm/shortlist" class="back-button">Kembali ke Shortlist</router-link>
    </div>

    <form v-else @submit.prevent="handleSelect" class="select-form">
      <div class="form-group">
        <label for="application-id">ID Pelamar</label>
        <p class="form-value">#{{ applicationId }}</p>
      </div>

      <div class="form-group">
        <label for="notes">Catatan Awal untuk Proyek (opsional)</label>
        <textarea
          id="notes"
          v-model="notes"
          rows="4"
          placeholder="Tulis catatan tambahan untuk freelancer ini..."
        ></textarea>
      </div>

      <button
        type="submit"
        class="btn-primary"
        :disabled="isLoading || isSuccess"
        data-testid="select-applicant-button"
      >
        <span v-if="isLoading">Memproses...</span>
        <span v-else-if="isSuccess">Sudah Dipilih</span>
        <span v-else>Pilih Pelamar</span>
      </button>
    </form>

    <div v-if="errorMessage" class="state-message error" data-testid="select-applicant-error">
      <p>{{ errorMessage }}</p>
    </div>

    <div v-if="isSuccess && selected" class="success-card" data-testid="select-applicant-success">
      <h2>Pelamar Berhasil Dipilih</h2>
      <div class="info-group">
        <label>ID Proyek</label>
        <p>#{{ selected.projectId }}</p>
      </div>
      <div class="info-group">
        <label>ID Lamaran</label>
        <p>#{{ selected.applicationId }}</p>
      </div>
      <div class="info-group">
        <label>ID Request</label>
        <p>#{{ selected.requestId }}</p>
      </div>
      <div class="info-group">
        <label>Status Proyek</label>
        <p>{{ selected.projectStatus }}</p>
      </div>
      <div class="info-group">
        <label>Status Lamaran</label>
        <p>{{ selected.applicationStatus }}</p>
      </div>
      <div class="info-group">
        <label>Status Request</label>
        <p>{{ selected.requestStatus }}</p>
      </div>
      <router-link to="/umkm/pesanan" class="btn-primary">Lihat Pesanan Saya</router-link>
    </div>
  </div>
</template>
<script setup>
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { selectApplicant } from '../services/projectSelectionService'

const route = useRoute()
const router = useRouter()

const applicationIdParam = route.params.applicationId
const applicationId = ref(null)
const isValidApplicationId = ref(false)
const applicationIdError = ref('')

const notes = ref('')
const isLoading = ref(false)
const isSuccess = ref(false)
const errorMessage = ref('')
const selected = ref(null)

function checkApplicationId() {
  const id = Number(applicationIdParam)
  if (Number.isInteger(id) && id > 0) {
    applicationId.value = id
    isValidApplicationId.value = true
    applicationIdError.value = ''
  } else {
    isValidApplicationId.value = false
    applicationIdError.value = `ID pelamar "${applicationIdParam}" tidak valid.`
  }
}

checkApplicationId()

async function handleSelect() {
  isLoading.value = true
  errorMessage.value = ''
  try {
    const data = await selectApplicant({
      applicationId: applicationId.value,
      notes: notes.value || undefined,
    })
    selected.value = data
    isSuccess.value = true
  } catch (err) {
    errorMessage.value = err.message || 'Gagal memilih pelamar.'
  } finally {
    isLoading.value = false
  }
}
</script>
<style scoped>
.select-applicant-page {
  max-width: 640px;
  margin: 40px auto;
  padding: 0 24px;
  color: #243247;
  font-family: Arial, sans-serif;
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

.state-message,
.empty-state {
  padding: 40px 20px;
  text-align: center;
  background: white;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
}

.error {
  color: #dc2626;
  border-color: #fecaca;
  background: #fef2f2;
}

.back-button {
  border: none;
  border-radius: 7px;
  padding: 8px 14px;
  cursor: pointer;
  font-weight: 600;
  font-size: 13px;
  background: #2563eb;
  color: white;
  text-decoration: none;
  margin-left: 8px;
  display: inline-block;
}

.select-form {
  background: white;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  padding: 24px;
  margin-bottom: 20px;
  box-shadow: 0 3px 12px rgba(0, 0, 0, 0.04);
}

.form-group {
  margin-bottom: 18px;
}

.form-group label {
  display: block;
  color: #718096;
  font-size: 13px;
  font-weight: 600;
  margin-bottom: 6px;
}

.form-value {
  margin: 0;
  font-size: 16px;
  color: #1f2937;
}

textarea {
  width: 100%;
  box-sizing: border-box;
  padding: 12px;
  border: 1px solid #cbd5e1;
  border-radius: 8px;
  font: inherit;
  font-size: 14px;
  resize: vertical;
}

.btn-primary {
  border: none;
  border-radius: 7px;
  padding: 10px 20px;
  cursor: pointer;
  font-weight: 600;
  font-size: 14px;
  background: #2563eb;
  color: white;
  width: 100%;
}

.btn-primary:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.success-card {
  background: #dcfce7;
  border: 1px solid #a7f3d0;
  border-radius: 12px;
  padding: 24px;
  color: #166534;
}

.success-card h2 {
  margin: 0 0 16px;
  font-size: 20px;
}

.info-group {
  margin-bottom: 14px;
}

.info-group label {
  display: block;
  color: #166534;
  font-size: 13px;
  font-weight: 600;
  margin-bottom: 4px;
}

.info-group p {
  margin: 0;
  font-size: 16px;
  color: #14532d;
}

@media (max-width: 600px) {
  .select-applicant-page {
    padding: 0 16px;
    margin: 20px auto;
  }

  .page-header {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>