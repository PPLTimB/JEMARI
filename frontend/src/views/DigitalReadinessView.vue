
<template>
  <div class="readiness-page">
    <div class="page-container">
      <!-- Header -->
      <section class="page-header">
        <div>
          <span class="eyebrow">JEMARI UMKM</span>
          <h1>Penilaian Kesiapan Digital</h1>
          <p>
            Kenali sejauh mana usaha Anda telah memanfaatkan teknologi digital
            dan temukan langkah selanjutnya untuk mengembangkan usaha.
          </p>
        </div>
      </section>

      <!-- Loading -->
      <div v-if="loading" class="state-card">
        <div class="loader"></div>
        <p>Memuat data penilaian...</p>
      </div>

      <!-- Error -->
      <div v-else-if="errorMessage" class="alert alert-error">
        {{ errorMessage }}
        <button class="btn-secondary" @click="loadPage">
          Coba Lagi
        </button>
      </div>

      <template v-else>
        <!-- Hasil Penilaian -->
        <section v-if="hasAssessment && !isEditing" class="result-section">
          <div class="result-card">
            <div class="result-heading">
              <div>
                <span class="eyebrow">HASIL PENILAIAN</span>
                <h2>Kesiapan Digital Usaha Anda</h2>
              </div>
              <span class="status-pill">Sudah Dinilai</span>
            </div>

            <div class="score-area">
              <div class="score-circle">
                <strong>{{ formatScore(assessment.totalScore) }}</strong>
                <span>/ 100</span>
              </div>

              <div class="score-description">
                <span class="eyebrow">TINGKAT KESIAPAN DIGITAL</span>
                <h3>{{ assessment.readinessLevel }}</h3>
                <p>
                  Hasil ini menunjukkan tingkat pemanfaatan teknologi digital
                  dalam kegiatan usaha Anda.
                </p>
              </div>
            </div>

            <div class="result-details">
              <div class="detail-item">
                <span>Status</span>
                <strong>{{ assessment.status }}</strong>
              </div>
              <div class="detail-item">
                <span>Tanggal Penilaian</span>
                <strong>{{ formatDate(assessment.assessedAt) }}</strong>
              </div>
              <div class="detail-item">
                <span>Jumlah Jawaban</span>
                <strong>{{ assessment.answers?.length || 0 }} / 15</strong>
              </div>
            </div>
          </div>

          <div class="action-card">
            <div>
              <h3>Ingin memperbarui penilaian?</h3>
              <p>
                Anda dapat mengubah jawaban sesuai kondisi terbaru usaha Anda.
              </p>
            </div>
            <div class="action-buttons">
              <button class="btn-primary" @click="startEditing">
                Ubah Penilaian
              </button>
              <button class="btn-danger" @click="resetAssessment">
                Reset Penilaian
              </button>
            </div>
          </div>
        </section>

        <!-- Form Penilaian -->
        <section v-else class="form-section">
          <div class="info-card">
            <div class="info-icon">i</div>
            <div>
              <h3>
                {{ isEditing ? 'Perbarui Penilaian' : 'Mulai Penilaian' }}
              </h3>
              <p>
                Jawablah seluruh pertanyaan berdasarkan kondisi usaha Anda
                saat ini. Terdapat 15 pertanyaan dalam 5 aspek penilaian.
              </p>
            </div>
          </div>

          <!-- Progress -->
          <div class="progress-card">
            <div class="progress-heading">
              <strong>Progres Pengisian</strong>
              <span>{{ answeredCount }} dari {{ questions.length }} pertanyaan</span>
            </div>
            <div class="progress-track">
              <div
                class="progress-fill"
                :style="{ width: progressPercentage + '%' }"
              ></div>
            </div>
            <p>{{ progressPercentage }}% selesai</p>
          </div>

          <!-- Questions -->
          <div
            v-for="(group, groupIndex) in groupedQuestions"
            :key="group.aspect"
            class="aspect-card"
          >
            <div class="aspect-heading">
              <span class="aspect-number">
                {{ String(groupIndex + 1).padStart(2, '0') }}
              </span>
              <div>
                <h2>{{ group.aspect }}</h2>
                <span>{{ group.questions.length }} pertanyaan</span>
              </div>
            </div>

            <div
              v-for="(question, questionIndex) in group.questions"
              :key="question.questionCode"
              class="question-item"
            >
              <div class="question-title">
                <span class="question-code">{{ question.questionCode }}</span>
                <p>
                  {{ question.question }}
                  <span class="required">*</span>
                </p>
              </div>

              <div class="options-list">
                <label
                  v-for="option in question.options"
                  :key="option.answerValue"
                  class="option-item"
                  :class="{
                    selected:
                      answers[question.questionCode] === option.answerValue,
                  }"
                >
                  <input
                    type="radio"
                    :name="question.questionCode"
                    :value="option.answerValue"
                    v-model="answers[question.questionCode]"
                  />
                  <span class="radio-custom"></span>
                  <span class="option-text">{{ option.answerValue }}</span>
                  <span class="option-score">{{ option.score }} poin</span>
                </label>
              </div>
            </div>
          </div>

          <!-- Form Actions -->
          <div class="form-actions">
            <p v-if="!allAnswered" class="validation-hint">
              Lengkapi semua pertanyaan sebelum menyimpan penilaian.
            </p>

            <div class="action-buttons">
              <button
                v-if="isEditing"
                class="btn-secondary"
                @click="cancelEditing"
                :disabled="saving"
              >
                Batal
              </button>

              <button
                class="btn-primary"
                @click="submitAssessment"
                :disabled="!allAnswered || saving"
              >
                {{ saving ? 'Menyimpan...' : isEditing ? 'Simpan Perubahan' : 'Simpan Penilaian' }}
              </button>
            </div>
          </div>
        </section>
      </template>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { digitalReadinessService } from '../services/digitalReadinessService'

const questions = ref([])
const answers = ref({})
const assessment = ref({
  id: null,
  totalScore: null,
  readinessLevel: null,
  status: 'NOT_STARTED',
  assessedAt: null,
  answers: [],
})

const loading = ref(true)
const saving = ref(false)
const isEditing = ref(false)
const errorMessage = ref('')

const hasAssessment = computed(() => {
  return assessment.value.status === 'SUBMITTED'
})

const answeredCount = computed(() => {
  return Object.values(answers.value).filter(
    (value) => value !== undefined && value !== null && value !== '',
  ).length
})

const progressPercentage = computed(() => {
  if (questions.value.length === 0) return 0

  return Math.round((answeredCount.value / questions.value.length) * 100)
})

const allAnswered = computed(() => {
  return (
    questions.value.length === 15 &&
    answeredCount.value === 15
  )
})

const groupedQuestions = computed(() => {
  const groups = {}

  questions.value.forEach((question) => {
    if (!groups[question.aspect]) {
      groups[question.aspect] = {
        aspect: question.aspect,
        questions: [],
      }
    }

    groups[question.aspect].questions.push(question)
  })

  return Object.values(groups)
})

const unwrapResponse = (response) => {
  return response?.data ?? response
}

const loadPage = async () => {
  loading.value = true
  errorMessage.value = ''

  try {
    // Mengambil daftar pertanyaan
    const questionResponse =
      await digitalReadinessService.getQuestions()

    questions.value = unwrapResponse(questionResponse) || []

    // Mengambil penilaian milik UMKM
    try {
      const assessmentResponse =
        await digitalReadinessService.getMyAssessment()

      const data = unwrapResponse(assessmentResponse)

      assessment.value = data

      // Mengisi kembali jawaban yang sudah tersimpan
      answers.value = {}

      if (data.answers) {
        data.answers.forEach((answer) => {
          answers.value[answer.questionCode] = answer.answerValue
        })
      }
    } catch (error) {
      // Jika belum memiliki penilaian, tampilkan formulir kosong
      if (error.status === 404) {
        assessment.value = {
          id: null,
          totalScore: null,
          readinessLevel: null,
          status: 'NOT_STARTED',
          assessedAt: null,
          answers: [],
        }

        answers.value = {}
      } else {
        throw error
      }
    }

    isEditing.value = false
  } catch (error) {
    console.error('Gagal memuat penilaian:', error)

    errorMessage.value =
      error.message || 'Gagal memuat data penilaian.'
  } finally {
    loading.value = false
  }
}

const startEditing = () => {
  isEditing.value = true
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

const cancelEditing = () => {
  if (confirm('Batalkan perubahan penilaian?')) {
    loadPage()
  }
}

const submitAssessment = async () => {
  if (!allAnswered.value) {
    alert('Silakan jawab seluruh 15 pertanyaan terlebih dahulu.')
    return
  }

  const payload = {
    answers: questions.value.map((question) => ({
      questionCode: question.questionCode,
      answerValue: answers.value[question.questionCode],
    })),
  }

  saving.value = true
  errorMessage.value = ''

  try {
    let response

    if (isEditing.value || hasAssessment.value) {
      response = await digitalReadinessService.updateAssessment(
        payload.answers,
      )
    } else {
      response = await digitalReadinessService.submitAssessment(
        payload.answers,
      )
    }

    assessment.value = unwrapResponse(response)
    isEditing.value = false

    // Memuat ulang hasil penilaian dari backend
    await loadPage()

    alert('Penilaian kesiapan digital berhasil disimpan.')

    window.scrollTo({ top: 0, behavior: 'smooth' })
  } catch (error) {
    console.error('Gagal menyimpan penilaian:', error)

    alert(
      error.message || 'Gagal menyimpan penilaian. Silakan coba lagi.',
    )
  } finally {
    saving.value = false
  }
}

const resetAssessment = async () => {
  const confirmed = confirm(
    'Apakah Anda yakin ingin mereset penilaian? Seluruh jawaban dan hasil penilaian akan dihapus.',
  )

  if (!confirmed) return

  saving.value = true

  try {
    await digitalReadinessService.resetAssessment()

    assessment.value = {
      id: assessment.value.id,
      totalScore: null,
      readinessLevel: null,
      status: 'NOT_STARTED',
      assessedAt: null,
      answers: [],
    }

    answers.value = {}
    isEditing.value = false

    alert('Penilaian berhasil direset.')

    window.scrollTo({ top: 0, behavior: 'smooth' })
  } catch (error) {
    console.error('Gagal mereset penilaian:', error)

    alert(
      error.message || 'Gagal mereset penilaian.',
    )
  } finally {
    saving.value = false
  }
}

const formatScore = (score) => {
  if (score === null || score === undefined) return '0'

  return Number(score).toFixed(2).replace(/\.00$/, '')
}

const formatDate = (date) => {
  if (!date) return '-'

  return new Date(date).toLocaleString('id-ID', {
    dateStyle: 'long',
    timeStyle: 'short',
  })
}

onMounted(() => {
  loadPage()
})
</script>

<style scoped>
.readiness-page {
  min-height: 100vh;
  background: #f8fafb;
  padding: 40px 20px 70px;
  color: #1f2937;
}

.page-container {
  max-width: 1000px;
  margin: 0 auto;
}

.page-header {
  margin-bottom: 30px;
}

.eyebrow {
  display: inline-block;
  color: #15803d;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 1px;
  margin-bottom: 10px;
}

.page-header h1 {
  font-size: 30px;
  font-weight: 750;
  margin: 0 0 12px;
  color: #172b21;
}

.page-header p {
  color: #64748b;
  line-height: 1.7;
  max-width: 700px;
  margin: 0;
  font-size: 14px;
}

.info-card,
.progress-card,
.aspect-card,
.result-card,
.action-card,
.state-card {
  background: white;
  border: 1px solid #e5e7eb;
  border-radius: 14px;
  padding: 24px;
  margin-bottom: 20px;
}

.info-card {
  display: flex;
  align-items: flex-start;
  gap: 15px;
  background: #f0fdf4;
  border-color: #bbf7d0;
}

.info-icon {
  width: 30px;
  height: 30px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  background: #dcfce7;
  color: #15803d;
  font-weight: 700;
}

.info-card h3 {
  margin: 0 0 7px;
  font-size: 16px;
}

.info-card p {
  color: #64748b;
  font-size: 13px;
  line-height: 1.6;
  margin: 0;
}

.progress-heading {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
  font-size: 14px;
}

.progress-heading span,
.progress-card p {
  color: #64748b;
  font-size: 12px;
}

.progress-track {
  height: 9px;
  background: #e5e7eb;
  border-radius: 20px;
  overflow: hidden;
}

.progress-fill {
  height: 100%;
  background: #16a34a;
  border-radius: 20px;
  transition: width 0.2s ease;
}

.progress-card p {
  margin: 9px 0 0;
  text-align: right;
}

.aspect-heading {
  display: flex;
  align-items: center;
  gap: 14px;
  padding-bottom: 20px;
  border-bottom: 1px solid #eef0f3;
}

.aspect-number {
  width: 40px;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #dcfce7;
  color: #15803d;
  border-radius: 10px;
  font-weight: 750;
  font-size: 14px;
}

.aspect-heading h2 {
  font-size: 17px;
  margin: 0 0 5px;
}

.aspect-heading span:not(.aspect-number) {
  font-size: 12px;
  color: #64748b;
}

.question-item {
  padding: 22px 0;
  border-bottom: 1px solid #eef0f3;
}

.question-item:last-child {
  border-bottom: none;
  padding-bottom: 0;
}

.question-title {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  margin-bottom: 15px;
}

.question-code {
  background: #f1f5f9;
  color: #475569;
  border-radius: 5px;
  padding: 4px 7px;
  font-size: 11px;
  font-weight: 700;
  flex-shrink: 0;
}

.question-title p {
  font-size: 14px;
  font-weight: 600;
  line-height: 1.6;
  margin: 0;
}

.required {
  color: #dc2626;
}

.options-list {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}

.option-item {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 13px;
  border: 1px solid #e5e7eb;
  border-radius: 9px;
  cursor: pointer;
  transition: 0.15s ease;
}

.option-item:hover {
  border-color: #86efac;
  background: #f7fef9;
}

.option-item.selected {
  border-color: #16a34a;
  background: #f0fdf4;
}

.option-item input {
  display: none;
}

.radio-custom {
  width: 17px;
  height: 17px;
  border: 1.5px solid #cbd5e1;
  border-radius: 50%;
  flex-shrink: 0;
  position: relative;
}

.option-item.selected .radio-custom {
  border-color: #16a34a;
}

.option-item.selected .radio-custom::after {
  content: '';
  position: absolute;
  inset: 3px;
  background: #16a34a;
  border-radius: 50%;
}

.option-text {
  flex: 1;
  font-size: 12px;
  line-height: 1.5;
}

.option-score {
  font-size: 10px;
  color: #64748b;
  white-space: nowrap;
}

.form-actions {
  background: white;
  border: 1px solid #e5e7eb;
  border-radius: 14px;
  padding: 22px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 15px;
}

.validation-hint {
  font-size: 12px;
  color: #b45309;
  margin: 0;
}

.action-buttons {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.btn-primary,
.btn-secondary,
.btn-danger {
  padding: 11px 17px;
  border-radius: 8px;
  font-size: 13px;
  font-weight: 650;
  cursor: pointer;
  transition: 0.2s ease;
}

.btn-primary {
  color: white;
  background: #15803d;
  border: 1px solid #15803d;
}

.btn-primary:hover:not(:disabled) {
  background: #166534;
}

.btn-primary:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.btn-secondary {
  background: white;
  border: 1px solid #d1d5db;
  color: #374151;
}

.btn-secondary:hover {
  background: #f9fafb;
}

.btn-danger {
  color: #dc2626;
  background: #fff;
  border: 1px solid #fecaca;
}

.btn-danger:hover {
  background: #fef2f2;
}

.result-heading {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 15px;
  padding-bottom: 22px;
  border-bottom: 1px solid #eef0f3;
}

.result-heading h2 {
  margin: 0;
  font-size: 20px;
}

.status-pill {
  color: #15803d;
  background: #dcfce7;
  padding: 7px 12px;
  border-radius: 20px;
  font-size: 11px;
  font-weight: 700;
}

.score-area {
  display: flex;
  align-items: center;
  gap: 30px;
  padding: 30px 0;
}

.score-circle {
  width: 145px;
  height: 145px;
  flex-shrink: 0;
  border-radius: 50%;
  border: 10px solid #bbf7d0;
  background: #f0fdf4;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
}

.score-circle strong {
  font-size: 33px;
  color: #15803d;
}

.score-circle span {
  font-size: 12px;
  color: #64748b;
}

.score-description h3 {
  font-size: 25px;
  color: #15803d;
  margin: 0 0 9px;
}

.score-description p {
  font-size: 13px;
  color: #64748b;
  line-height: 1.6;
  max-width: 450px;
}

.result-details {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 15px;
  padding-top: 20px;
  border-top: 1px solid #eef0f3;
}

.detail-item {
  display: flex;
  flex-direction: column;
  gap: 7px;
}

.detail-item span {
  color: #64748b;
  font-size: 11px;
}

.detail-item strong {
  font-size: 13px;
  overflow-wrap: anywhere;
}

.action-card {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 20px;
}

.action-card h3 {
  margin: 0 0 7px;
  font-size: 15px;
}

.action-card p {
  color: #64748b;
  font-size: 12px;
  margin: 0;
  line-height: 1.6;
}

.state-card {
  text-align: center;
  color: #64748b;
}

.loader {
  width: 30px;
  height: 30px;
  margin: 0 auto 12px;
  border: 3px solid #dcfce7;
  border-top-color: #16a34a;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

.alert {
  padding: 18px;
  border-radius: 10px;
  margin-bottom: 20px;
  display: flex;
  flex-direction: column;
  gap: 12px;
  align-items: flex-start;
}

.alert-error {
  background: #fef2f2;
  color: #b91c1c;
  border: 1px solid #fecaca;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

@media (max-width: 700px) {
  .readiness-page {
    padding: 25px 14px 50px;
  }

  .page-header h1 {
    font-size: 24px;
  }

  .options-list {
    grid-template-columns: 1fr;
  }

  .form-actions,
  .action-card {
    flex-direction: column;
    align-items: stretch;
  }

  .action-buttons {
    flex-direction: column;
  }

  .action-buttons button {
    width: 100%;
  }

  .score-area {
    flex-direction: column;
    text-align: center;
  }

  .result-details {
    grid-template-columns: 1fr;
  }

  .result-heading {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
