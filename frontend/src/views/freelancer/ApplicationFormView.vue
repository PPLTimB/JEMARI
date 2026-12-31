
<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { requestService } from '../../services/requestService'
import applicationService from '../../services/applicationService'

const offeredPriceDisplay = ref('')

const handlePriceInput = (event) => {
  const digits = event.target.value.replace(/\D/g, '')

  form.value.offeredPrice = digits ? Number(digits) : ''

  offeredPriceDisplay.value = digits
    ? new Intl.NumberFormat('id-ID').format(Number(digits))
    : ''
}
const route = useRoute()
const router = useRouter()

const request = ref(null)
const isLoading = ref(true)
const isSubmitting = ref(false)
const errorMessage = ref('')
const successMessage = ref('')

const form = ref({
  coverLetter: '',
  offeredPrice: '',
  estimatedDuration: 1
})

const requestTitle = computed(() =>
  request.value?.title || request.value?.judul || 'Pekerjaan'
)

const requestCategory = computed(() =>
  request.value?.category || request.value?.kategori || 'Tidak disebutkan'
)

const requestDescription = computed(() =>
  request.value?.description || request.value?.deskripsi || '-'
)

const requestBudget = computed(() =>
  request.value?.budget || request.value?.harga || 0
)

const formatRupiah = (value) => {
  return new Intl.NumberFormat('id-ID', {
    style: 'currency',
    currency: 'IDR',
    maximumFractionDigits: 0
  }).format(Number(value) || 0)
}

const fetchRequest = async () => {
  isLoading.value = true
  errorMessage.value = ''

  try {
    request.value = await requestService.getRequestById(route.params.id)
  } catch (error) {
    console.error('Gagal mengambil detail pekerjaan:', error)
    errorMessage.value = 'Detail pekerjaan gagal dimuat. Silakan coba kembali.'
  } finally {
    isLoading.value = false
  }
}

const submitApplication = async () => {
  errorMessage.value = ''
  successMessage.value = ''

  if (!form.value.coverLetter.trim()) {
    errorMessage.value = 'Surat penawaran wajib diisi.'
    return
  }

  if (form.value.coverLetter.length > 5000) {
    errorMessage.value = 'Surat penawaran maksimal 5000 karakter.'
    return
  }

  if (Number(form.value.offeredPrice) <= 0) {
    errorMessage.value = 'Harga penawaran harus lebih besar dari 0.'
    return
  }

  if (Number(form.value.estimatedDuration) < 1) {
    errorMessage.value = 'Estimasi durasi minimal 1 hari.'
    return
  }

  isSubmitting.value = true

  try {
    const payload = {
      requestId: Number(route.params.id),
      coverLetter: form.value.coverLetter.trim(),
      offeredPrice: Number(form.value.offeredPrice),
      estimatedDuration: Number(form.value.estimatedDuration)
    }

    await applicationService.createApplication(payload)

    successMessage.value = 'Lamaran berhasil dikirim!'

    setTimeout(() => {
      router.push('/freelancer/applications')
    }, 1000)
  } catch (error) {
    console.error('Gagal mengirim lamaran:', error)

    errorMessage.value =
      error.response?.data?.message ||
      error.response?.data?.error ||
      'Lamaran gagal dikirim. Periksa koneksi atau coba kembali.'
  } finally {
    isSubmitting.value = false
  }
}

onMounted(fetchRequest)
</script>

<template>
  <main class="application-page">
    <div class="page-container">
      <button class="back-button" @click="router.push('/freelancer/requests')">
        ← Kembali ke daftar pekerjaan
      </button>

      <div v-if="isLoading" class="state-card">
        Memuat detail pekerjaan...
      </div>

      <div v-else-if="errorMessage && !request" class="state-card error-text">
        {{ errorMessage }}
        <button class="secondary-button" @click="fetchRequest">
          Coba Lagi
        </button>
      </div>

      <template v-else-if="request">
        <section class="page-heading">
          <span class="eyebrow">FREELANCER WORKSPACE</span>
          <h1>Ajukan Lamaran</h1>
          <p>
            Tunjukkan kemampuan dan penawaran terbaikmu untuk proyek ini.
          </p>
        </section>

        <div class="application-layout">
          <section class="request-card">
            <span class="section-label">DETAIL PEKERJAAN</span>

            <h2>{{ requestTitle }}</h2>

            <span class="category-tag">
              {{ requestCategory }}
            </span>

            <div class="detail-item">
              <span>Deskripsi pekerjaan</span>
              <p>{{ requestDescription }}</p>
            </div>

            <div class="detail-item">
              <span>Budget dari UMKM</span>
              <strong>{{ formatRupiah(requestBudget) }}</strong>
            </div>

            <div class="detail-item">
              <span>Deadline</span>
              <strong>
                {{ request.deadline || 'Tidak disebutkan' }}
              </strong>
            </div>
          </section>

          <section class="form-card">
            <div class="form-heading">
              <h2>Formulir Penawaran</h2>
              <p>Lengkapi informasi berikut untuk mengirim lamaran.</p>
            </div>

            <form @submit.prevent="submitApplication">
              <div class="form-group">
                <label for="coverLetter">Surat Penawaran</label>
                <textarea
                  id="coverLetter"
                  v-model="form.coverLetter"
                  rows="6"
                  maxlength="5000"
                  placeholder="Perkenalkan diri dan jelaskan mengapa kamu cocok untuk mengerjakan proyek ini..."
                  required
                ></textarea>
                <small>{{ form.coverLetter.length }}/5000 karakter</small>
              </div>

              <div class="form-group">
            <label for="offeredPrice">Harga Penawaran (Rp)</label>
            <input
                id="offeredPrice"
                :value="offeredPriceDisplay"
                @input="handlePriceInput"
                type="text"
                inputmode="numeric"
                placeholder="Contoh: 1.500.000"
                required
            />
            </div>

              <div class="form-group">
                <label for="estimatedDuration">
                  Estimasi Pengerjaan (Hari)
                </label>
                <input
                  id="estimatedDuration"
                  v-model.number="form.estimatedDuration"
                  type="number"
                  min="1"
                  step="1"
                  placeholder="Contoh: 14"
                  required
                />
              </div>

              <div v-if="errorMessage" class="message error-message">
                {{ errorMessage }}
              </div>

              <div v-if="successMessage" class="message success-message">
                {{ successMessage }}
              </div>

              <button
                type="submit"
                class="submit-button"
                :disabled="isSubmitting"
              >
                {{ isSubmitting ? 'Mengirim Lamaran...' : 'Kirim Lamaran' }}
              </button>
            </form>
          </section>
        </div>
      </template>
    </div>
  </main>
</template>

<style scoped>
.application-page {
  min-height: 100vh;
  background: #f5f7f6;
  padding: 36px 20px 60px;
  color: #26352f;
}

.page-container {
  max-width: 1100px;
  margin: 0 auto;
}

.back-button {
  border: none;
  background: transparent;
  color: #087653;
  font-weight: 600;
  cursor: pointer;
  margin-bottom: 28px;
  font-size: 14px;
}

.page-heading {
  margin-bottom: 30px;
}

.eyebrow,
.section-label {
  color: #087653;
  font-size: 11px;
  font-weight: 800;
  letter-spacing: 1.5px;
}

.page-heading h1 {
  font-size: 32px;
  margin: 8px 0;
  color: #174b39;
}

.page-heading p,
.form-heading p {
  color: #718078;
  margin: 0;
  line-height: 1.6;
}

.application-layout {
  display: grid;
  grid-template-columns: 0.9fr 1.1fr;
  gap: 24px;
  align-items: start;
}

.request-card,
.form-card,
.state-card {
  background: white;
  border: 1px solid #e5ece8;
  border-radius: 16px;
  padding: 28px;
  box-shadow: 0 5px 20px rgba(25, 70, 50, 0.04);
}

.request-card h2 {
  color: #174b39;
  font-size: 22px;
  line-height: 1.4;
  margin: 14px 0;
}

.category-tag {
  display: inline-block;
  background: #e8f5ef;
  color: #087653;
  padding: 7px 12px;
  border-radius: 20px;
  font-size: 12px;
  font-weight: 700;
}

.detail-item {
  border-top: 1px solid #edf1ef;
  margin-top: 22px;
  padding-top: 18px;
}

.detail-item span {
  display: block;
  color: #829088;
  font-size: 13px;
  margin-bottom: 9px;
}

.detail-item p {
  color: #526159;
  line-height: 1.7;
  margin: 0;
  white-space: pre-line;
}

.detail-item strong {
  color: #174b39;
  font-size: 16px;
}

.form-heading {
  margin-bottom: 26px;
}

.form-heading h2 {
  margin: 0 0 8px;
  color: #174b39;
  font-size: 22px;
}

.form-group {
  margin-bottom: 22px;
}

.form-group label {
  display: block;
  font-weight: 700;
  color: #35483e;
  font-size: 14px;
  margin-bottom: 9px;
}

.form-group input,
.form-group textarea {
  width: 100%;
  box-sizing: border-box;
  border: 1px solid #dce6e0;
  border-radius: 9px;
  padding: 13px 14px;
  font-family: inherit;
  font-size: 14px;
  outline: none;
  color: #26352f;
  background: #fff;
}

.form-group input:focus,
.form-group textarea:focus {
  border-color: #07845b;
  box-shadow: 0 0 0 3px rgba(8, 118, 83, 0.09);
}

.form-group textarea {
  resize: vertical;
  line-height: 1.6;
}

.form-group small {
  display: block;
  text-align: right;
  color: #89968f;
  margin-top: 6px;
}

.submit-button,
.secondary-button {
  border: none;
  border-radius: 9px;
  background: #087653;
  color: white;
  padding: 14px 20px;
  font-weight: 700;
  cursor: pointer;
  width: 100%;
}

.submit-button:hover,
.secondary-button:hover {
  background: #065c40;
}

.submit-button:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.message {
  padding: 12px 14px;
  border-radius: 8px;
  font-size: 13px;
  margin-bottom: 18px;
}

.error-message,
.error-text {
  color: #b42318;
  background: #fff1f0;
}

.success-message {
  color: #087653;
  background: #e8f5ef;
}

.state-card {
  text-align: center;
  line-height: 1.7;
}

.secondary-button {
  margin-top: 15px;
}

@media (max-width: 750px) {
  .application-layout {
    grid-template-columns: 1fr;
  }

  .page-heading h1 {
    font-size: 26px;
  }

  .request-card,
  .form-card {
    padding: 22px;
  }
}
</style>
