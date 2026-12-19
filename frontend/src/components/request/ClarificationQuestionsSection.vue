<template>
  <section class="cq-section" aria-labelledby="cq-heading">
    <div class="cq-header">
      <div class="cq-title-wrap">
        <span class="cq-icon" aria-hidden="true">💬</span>
        <div>
          <h2 id="cq-heading" class="cq-title">Pertanyaan Klarifikasi</h2>
          <p class="cq-subtitle">
            Tanya jawab seputar detail kebutuhan antara Freelancer dan UMKM
          </p>
        </div>
      </div>
      <span class="cq-count-badge">
        {{ questions.length }} Pertanyaan
      </span>
    </div>

    <!-- Banner Status Non-OPEN -->
    <div v-if="!isRequestOpen" class="cq-status-notice">
      Request berstatus <strong>{{ requestStatusLabel }}</strong>. Pengajuan, pengubahan, dan jawaban pertanyaan klarifikasi hanya tersedia saat request berstatus <strong>Dibuka (OPEN)</strong>.
    </div>

    <!-- Notifikasi Sukses / Error -->
    <div
      v-if="feedbackMessage"
      :class="['cq-alert', feedbackType === 'error' ? 'cq-alert-error' : 'cq-alert-success']"
      role="status"
    >
      <span>{{ feedbackMessage }}</span>
      <button type="button" class="cq-alert-close" @click="feedbackMessage = ''">&times;</button>
    </div>

    <!-- Form Ajukan Pertanyaan (Khusus Freelancer saat OPEN) -->
    <form
      v-if="canAskQuestion"
      class="cq-ask-form"
      @submit.prevent="handleAskQuestion"
    >
      <label for="cq-new-question" class="cq-label">
        Ajukan Pertanyaan Klarifikasi
      </label>
      <textarea
        id="cq-new-question"
        v-model="newQuestion"
        rows="3"
        maxlength="2000"
        class="cq-textarea"
        placeholder="Tanyakan detail ruang lingkup, format file, atau referensi produk kepada UMKM..."
        :disabled="isSubmitting"
      ></textarea>
      <div class="cq-form-footer">
        <span class="cq-char-count">{{ newQuestion.length }}/2000 karakter</span>
        <button
          type="submit"
          class="cq-btn cq-btn-primary"
          :disabled="isSubmitting || !newQuestion.trim()"
        >
          {{ isSubmitting ? 'Mengirim...' : 'Kirim Pertanyaan' }}
        </button>
      </div>
    </form>

    <!-- Ajakan Login untuk Pengunjung -->
    <div v-else-if="!isAuthenticated && isRequestOpen" class="cq-guest-hint">
      Masuk sebagai <strong>Freelancer</strong> untuk mengajukan pertanyaan klarifikasi kepada UMKM.
    </div>

    <!-- Loading State -->
    <div v-if="isLoading" class="cq-state-box">
      <div class="cq-spinner"></div>
      <p>Memuat pertanyaan klarifikasi...</p>
    </div>

    <!-- Error State -->
    <div v-else-if="loadError" class="cq-state-box cq-state-error">
      <p>{{ loadError }}</p>
      <button type="button" class="cq-btn cq-btn-secondary cq-btn-sm" @click="fetchQuestions">
        Muat Ulang
      </button>
    </div>

    <!-- Empty State -->
    <div v-else-if="questions.length === 0" class="cq-empty">
      <p>Belum ada pertanyaan klarifikasi pada request ini.</p>
      <span v-if="canAskQuestion" class="cq-empty-hint">
        Jadilah yang pertama bertanya agar proposal Anda lebih tepat sasaran.
      </span>
    </div>

    <!-- Daftar Pertanyaan -->
    <div v-else class="cq-list">
      <article
        v-for="item in questions"
        :key="item.id"
        class="cq-card"
      >
        <div class="cq-question-header">
          <div class="cq-author">
            <div class="cq-avatar" aria-hidden="true">
              {{ getInitials(item.freelancerName) }}
            </div>
            <div>
              <span class="cq-author-name">{{ item.freelancerName || 'Freelancer' }}</span>
              <span class="cq-time">{{ formatDateTime(item.createdAt) }}</span>
            </div>
          </div>

          <span
            :class="['cq-badge', item.answered ? 'cq-badge-answered' : 'cq-badge-pending']"
          >
            {{ item.answered ? 'Sudah Dijawab' : 'Menunggu Jawaban' }}
          </span>
        </div>

        <!-- Mode Edit Pertanyaan (Freelancer pemilik sebelum dijawab) -->
        <div v-if="editingQuestionId === item.id" class="cq-inline-form">
          <textarea
            v-model="editingQuestionText"
            rows="3"
            maxlength="2000"
            class="cq-textarea"
            :disabled="busyQuestionId === item.id"
          ></textarea>
          <div class="cq-inline-actions">
            <button
              type="button"
              class="cq-btn cq-btn-secondary cq-btn-sm"
              :disabled="busyQuestionId === item.id"
              @click="cancelEditQuestion"
            >
              Batal
            </button>
            <button
              type="button"
              class="cq-btn cq-btn-primary cq-btn-sm"
              :disabled="busyQuestionId === item.id || !editingQuestionText.trim()"
              @click="handleUpdateQuestion(item.id)"
            >
              {{ busyQuestionId === item.id ? 'Menyimpan...' : 'Simpan Perubahan' }}
            </button>
          </div>
        </div>

        <!-- Teks Pertanyaan -->
        <p v-else class="cq-question-text">{{ item.question }}</p>

        <!-- Aksi Freelancer Pemilik Pertanyaan (Ubah & Hapus sebelum dijawab) -->
        <div
          v-if="canModifyQuestion(item) && editingQuestionId !== item.id"
          class="cq-owner-actions"
        >
          <button
            type="button"
            class="cq-link-btn"
            :disabled="busyQuestionId === item.id"
            @click="startEditQuestion(item)"
          >
            Ubah
          </button>
          <button
            type="button"
            class="cq-link-btn cq-link-danger"
            :disabled="busyQuestionId === item.id"
            @click="handleDeleteQuestion(item)"
          >
            {{ busyQuestionId === item.id ? 'Menghapus...' : 'Hapus' }}
          </button>
        </div>

        <!-- Jawaban UMKM -->
        <div v-if="item.answered && answeringQuestionId !== item.id" class="cq-answer-box">
          <div class="cq-answer-header">
            <span class="cq-answer-badge">Jawaban UMKM</span>
            <span v-if="item.answeredAt" class="cq-time">
              {{ formatDateTime(item.answeredAt) }}
            </span>
          </div>
          <p class="cq-answer-text">{{ item.answer }}</p>
          <div v-if="canAnswerQuestion" class="cq-answer-edit-wrap">
            <button
              type="button"
              class="cq-link-btn"
              @click="startAnswerQuestion(item)"
            >
              Ubah Jawaban
            </button>
          </div>
        </div>

        <!-- Form Jawab Pertanyaan (Khusus UMKM Pemilik Request saat OPEN) -->
        <div v-if="canAnswerQuestion && answeringQuestionId === item.id" class="cq-inline-form cq-answer-form">
          <label :for="`cq-answer-${item.id}`" class="cq-label">
            {{ item.answered ? 'Perbarui Jawaban UMKM' : 'Tulis Jawaban UMKM' }}
          </label>
          <textarea
            :id="`cq-answer-${item.id}`"
            v-model="answerText"
            rows="3"
            maxlength="2000"
            class="cq-textarea"
            placeholder="Berikan penjelasan yang jelas agar Freelancer memahami kebutuhan Anda..."
            :disabled="busyQuestionId === item.id"
          ></textarea>
          <div class="cq-inline-actions">
            <button
              type="button"
              class="cq-btn cq-btn-secondary cq-btn-sm"
              :disabled="busyQuestionId === item.id"
              @click="cancelAnswerQuestion"
            >
              Batal
            </button>
            <button
              type="button"
              class="cq-btn cq-btn-primary cq-btn-sm"
              :disabled="busyQuestionId === item.id || !answerText.trim()"
              @click="handleAnswerQuestion(item.id)"
            >
              {{ busyQuestionId === item.id ? 'Mengirim...' : 'Kirim Jawaban' }}
            </button>
          </div>
        </div>

        <div
          v-else-if="canAnswerQuestion && !item.answered"
          class="cq-umkm-action"
        >
          <button
            type="button"
            class="cq-btn cq-btn-outline cq-btn-sm"
            @click="startAnswerQuestion(item)"
          >
            Jawab Pertanyaan
          </button>
        </div>
      </article>
    </div>
  </section>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { clarificationQuestionService } from '../../services/clarificationQuestionService'

const props = defineProps({
  requestId: {
    type: [Number, String],
    required: true,
  },
  requestStatus: {
    type: String,
    default: 'OPEN',
  },
  requestOwnerUserId: {
    type: [Number, String],
    default: null,
  },
})

const questions = ref([])
const isLoading = ref(true)
const loadError = ref('')
const isSubmitting = ref(false)
const busyQuestionId = ref(null)

const newQuestion = ref('')
const editingQuestionId = ref(null)
const editingQuestionText = ref('')
const answeringQuestionId = ref(null)
const answerText = ref('')

const feedbackMessage = ref('')
const feedbackType = ref('success')

function getStoredToken() {
  return (
    localStorage.getItem('jemari_token') ||
    localStorage.getItem('jemari_jwt_token') ||
    localStorage.getItem('token') ||
    localStorage.getItem('accessToken')
  )
}

function decodeJwtPayload(token) {
  if (!token || !token.includes('.')) return null
  try {
    const base64Url = token.split('.')[1]
    const base64 = base64Url.replace(/-/g, '+').replace(/_/g, '/')
    return JSON.parse(window.atob(base64))
  } catch {
    return null
  }
}

const currentUser = computed(() => {
  let userObj = null
  const rawUser = localStorage.getItem('jemari_user') || localStorage.getItem('user')
  if (rawUser) {
    try {
      userObj = JSON.parse(rawUser)
    } catch {
      userObj = null
    }
  }

  const token = getStoredToken()
  const payload = decodeJwtPayload(token)

  const rawRole =
    userObj?.role ||
    localStorage.getItem('userRole') ||
    localStorage.getItem('role') ||
    payload?.role ||
    (Array.isArray(payload?.roles) ? payload.roles[0] : null) ||
    (Array.isArray(payload?.authorities) ? payload.authorities[0] : null)

  const role = rawRole ? String(rawRole).replace(/^ROLE_/i, '').toUpperCase() : null
  const rawId = userObj?.id ?? payload?.userId ?? payload?.id ?? null
  const id = rawId !== null && rawId !== undefined ? Number(rawId) : null

  return {
    authenticated: Boolean(token),
    id,
    role,
  }
})

const isAuthenticated = computed(() => currentUser.value.authenticated)
const isRequestOpen = computed(() => String(props.requestStatus || '').toUpperCase() === 'OPEN')

const requestStatusLabel = computed(() => {
  const s = String(props.requestStatus || '').toUpperCase()
  if (s === 'OPEN') return 'Dibuka'
  if (s === 'IN_PROGRESS') return 'Diproses'
  if (s === 'COMPLETED') return 'Selesai'
  if (s === 'CLOSED') return 'Ditutup'
  return s || '-'
})

const canAskQuestion = computed(() => {
  return isAuthenticated.value && currentUser.value.role === 'FREELANCER' && isRequestOpen.value
})

const isUmkmOwner = computed(() => {
  if (!isAuthenticated.value || currentUser.value.role !== 'UMKM') return false
  if (props.requestOwnerUserId === null || props.requestOwnerUserId === undefined) {
    return true
  }
  if (currentUser.value.id === null) {
    return true
  }
  return Number(props.requestOwnerUserId) === Number(currentUser.value.id)
})

const canAnswerQuestion = computed(() => {
  return isUmkmOwner.value && isRequestOpen.value
})

function canModifyQuestion(item) {
  if (!isAuthenticated.value || currentUser.value.role !== 'FREELANCER') return false
  if (!isRequestOpen.value || item.answered) return false
  if (currentUser.value.id === null || item.freelancerUserId === null || item.freelancerUserId === undefined) {
    return false
  }
  return Number(item.freelancerUserId) === Number(currentUser.value.id)
}

function showFeedback(message, type = 'success') {
  feedbackMessage.value = message
  feedbackType.value = type
}

async function fetchQuestions() {
  if (!props.requestId) return
  isLoading.value = true
  loadError.value = ''

  try {
    const data = await clarificationQuestionService.getQuestions(props.requestId)
    questions.value = Array.isArray(data) ? data : []
  } catch (err) {
    loadError.value = err.message || 'Gagal memuat pertanyaan klarifikasi.'
  } finally {
    isLoading.value = false
  }
}

async function handleAskQuestion() {
  const text = newQuestion.value.trim()
  if (!text) return

  isSubmitting.value = true
  feedbackMessage.value = ''

  try {
    const created = await clarificationQuestionService.askQuestion(props.requestId, text)
    questions.value = [...questions.value, created]
    newQuestion.value = ''
    showFeedback('Pertanyaan klarifikasi berhasil diajukan.', 'success')
  } catch (err) {
    showFeedback(err.message || 'Gagal mengajukan pertanyaan klarifikasi.', 'error')
  } finally {
    isSubmitting.value = false
  }
}

function startEditQuestion(item) {
  editingQuestionId.value = item.id
  editingQuestionText.value = item.question || ''
  feedbackMessage.value = ''
}

function cancelEditQuestion() {
  editingQuestionId.value = null
  editingQuestionText.value = ''
}

async function handleUpdateQuestion(questionId) {
  const text = editingQuestionText.value.trim()
  if (!text) return

  busyQuestionId.value = questionId
  feedbackMessage.value = ''

  try {
    const updated = await clarificationQuestionService.updateQuestion(props.requestId, questionId, text)
    questions.value = questions.value.map((q) => (q.id === questionId ? updated : q))
    cancelEditQuestion()
    showFeedback('Pertanyaan klarifikasi berhasil diperbarui.', 'success')
  } catch (err) {
    showFeedback(err.message || 'Gagal memperbarui pertanyaan klarifikasi.', 'error')
  } finally {
    busyQuestionId.value = null
  }
}

async function handleDeleteQuestion(item) {
  if (!window.confirm('Hapus pertanyaan klarifikasi ini?')) {
    return
  }

  busyQuestionId.value = item.id
  feedbackMessage.value = ''

  try {
    await clarificationQuestionService.deleteQuestion(props.requestId, item.id)
    questions.value = questions.value.filter((q) => q.id !== item.id)
    showFeedback('Pertanyaan klarifikasi berhasil dihapus.', 'success')
  } catch (err) {
    showFeedback(err.message || 'Gagal menghapus pertanyaan klarifikasi.', 'error')
  } finally {
    busyQuestionId.value = null
  }
}

function startAnswerQuestion(item) {
  answeringQuestionId.value = item.id
  answerText.value = item.answer || ''
  feedbackMessage.value = ''
}

function cancelAnswerQuestion() {
  answeringQuestionId.value = null
  answerText.value = ''
}

async function handleAnswerQuestion(questionId) {
  const text = answerText.value.trim()
  if (!text) return

  busyQuestionId.value = questionId
  feedbackMessage.value = ''

  try {
    const updated = await clarificationQuestionService.answerQuestion(props.requestId, questionId, text)
    questions.value = questions.value.map((q) => (q.id === questionId ? updated : q))
    cancelAnswerQuestion()
    showFeedback('Jawaban klarifikasi berhasil dikirim.', 'success')
  } catch (err) {
    showFeedback(err.message || 'Gagal mengirim jawaban klarifikasi.', 'error')
  } finally {
    busyQuestionId.value = null
  }
}

function getInitials(name) {
  if (!name) return 'FL'
  return String(name)
    .trim()
    .split(/\s+/)
    .slice(0, 2)
    .map((w) => w[0]?.toUpperCase() || '')
    .join('')
}

function formatDateTime(dateStr) {
  if (!dateStr) return ''
  try {
    const d = new Date(dateStr)
    return d.toLocaleDateString('id-ID', {
      day: 'numeric',
      month: 'short',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit',
    })
  } catch {
    return dateStr
  }
}

onMounted(fetchQuestions)

watch(
  () => props.requestId,
  (nextId, prevId) => {
    if (nextId && nextId !== prevId) {
      fetchQuestions()
    }
  }
)
</script>

<style scoped>
.cq-section {
  background-color: #ffffff;
  border: 1px solid #d1fae5;
  border-radius: 16px;
  padding: 24px;
  margin-top: 24px;
  box-shadow: 0 4px 14px rgba(5, 150, 105, 0.06);
}

.cq-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
  padding-bottom: 16px;
  border-bottom: 1px solid #ecfdf5;
  margin-bottom: 18px;
}

.cq-title-wrap {
  display: flex;
  align-items: center;
  gap: 12px;
}

.cq-icon {
  width: 40px;
  height: 40px;
  border-radius: 10px;
  background-color: #ecfdf5;
  border: 1px solid #a7f3d0;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
  flex-shrink: 0;
}

.cq-title {
  margin: 0;
  font-size: 18px;
  font-weight: 700;
  color: #064e3b;
}

.cq-subtitle {
  margin: 2px 0 0;
  font-size: 13px;
  color: #475569;
}

.cq-count-badge {
  background-color: #ecfdf5;
  color: #047857;
  border: 1px solid #a7f3d0;
  padding: 6px 12px;
  border-radius: 9999px;
  font-size: 12px;
  font-weight: 700;
  white-space: nowrap;
}

.cq-status-notice {
  background-color: #f8fafc;
  border: 1px solid #e2e8f0;
  color: #475569;
  border-radius: 10px;
  padding: 12px 14px;
  font-size: 13px;
  margin-bottom: 16px;
}

.cq-alert {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
  padding: 10px 14px;
  border-radius: 10px;
  font-size: 13px;
  margin-bottom: 16px;
}

.cq-alert-success {
  background-color: #ecfdf5;
  border: 1px solid #a7f3d0;
  color: #065f46;
}

.cq-alert-error {
  background-color: #fef2f2;
  border: 1px solid #fecaca;
  color: #b91c1c;
}

.cq-alert-close {
  background: none;
  border: none;
  font-size: 18px;
  line-height: 1;
  cursor: pointer;
  color: inherit;
}

.cq-ask-form {
  background-color: #f0fdf4;
  border: 1px solid #bbf7d0;
  border-radius: 12px;
  padding: 16px;
  margin-bottom: 20px;
}

.cq-label {
  display: block;
  font-size: 13px;
  font-weight: 600;
  color: #065f46;
  margin-bottom: 8px;
}

.cq-textarea {
  width: 100%;
  box-sizing: border-box;
  border: 1px solid #cbd5e1;
  border-radius: 10px;
  padding: 10px 12px;
  font-family: inherit;
  font-size: 14px;
  color: #0f172a;
  background-color: #ffffff;
  resize: vertical;
  transition: border-color 0.2s, box-shadow 0.2s;
}

.cq-textarea:focus {
  outline: none;
  border-color: #10b981;
  box-shadow: 0 0 0 3px rgba(16, 185, 129, 0.15);
}

.cq-form-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  margin-top: 10px;
}

.cq-char-count {
  font-size: 12px;
  color: #64748b;
}

.cq-guest-hint {
  background-color: #f0fdf4;
  border: 1px dashed #6ee7b7;
  color: #065f46;
  border-radius: 10px;
  padding: 12px 14px;
  font-size: 13px;
  margin-bottom: 16px;
}

.cq-state-box {
  text-align: center;
  padding: 24px 16px;
  color: #475569;
  font-size: 14px;
}

.cq-state-error {
  color: #b91c1c;
}

.cq-spinner {
  width: 28px;
  height: 28px;
  border: 3px solid #d1fae5;
  border-top-color: #059669;
  border-radius: 50%;
  margin: 0 auto 10px;
  animation: cq-spin 0.8s linear infinite;
}

@keyframes cq-spin {
  to {
    transform: rotate(360deg);
  }
}

.cq-empty {
  text-align: center;
  padding: 24px 16px;
  background-color: #f8fafc;
  border: 1px dashed #cbd5e1;
  border-radius: 12px;
  color: #475569;
  font-size: 14px;
}

.cq-empty p {
  margin: 0;
  font-weight: 600;
}

.cq-empty-hint {
  display: block;
  margin-top: 4px;
  font-size: 13px;
  color: #64748b;
}

.cq-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.cq-card {
  background-color: #ffffff;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  padding: 16px;
  transition: border-color 0.2s;
}

.cq-card:hover {
  border-color: #a7f3d0;
}

.cq-question-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
  margin-bottom: 10px;
}

.cq-author {
  display: flex;
  align-items: center;
  gap: 10px;
}

.cq-avatar {
  width: 34px;
  height: 34px;
  border-radius: 50%;
  background: linear-gradient(135deg, #10b981, #059669);
  color: #ffffff;
  font-size: 12px;
  font-weight: 700;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.cq-author-name {
  display: block;
  font-size: 14px;
  font-weight: 700;
  color: #0f172a;
}

.cq-time {
  display: block;
  font-size: 12px;
  color: #64748b;
}

.cq-badge {
  font-size: 11px;
  font-weight: 700;
  padding: 4px 10px;
  border-radius: 9999px;
  white-space: nowrap;
}

.cq-badge-answered {
  background-color: #ecfdf5;
  color: #047857;
  border: 1px solid #a7f3d0;
}

.cq-badge-pending {
  background-color: #fffbeb;
  color: #b45309;
  border: 1px solid #fde68a;
}

.cq-question-text {
  margin: 0;
  font-size: 14px;
  line-height: 1.6;
  color: #1e293b;
  white-space: pre-line;
}

.cq-owner-actions {
  display: flex;
  gap: 14px;
  margin-top: 10px;
}

.cq-link-btn {
  background: none;
  border: none;
  padding: 0;
  font-size: 13px;
  font-weight: 600;
  color: #059669;
  cursor: pointer;
}

.cq-link-btn:hover:not(:disabled) {
  text-decoration: underline;
}

.cq-link-danger {
  color: #dc2626;
}

.cq-answer-box {
  margin-top: 12px;
  background-color: #f0fdf4;
  border-left: 4px solid #10b981;
  border-radius: 8px;
  padding: 12px 14px;
}

.cq-answer-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
}

.cq-answer-badge {
  font-size: 12px;
  font-weight: 700;
  color: #065f46;
}

.cq-answer-text {
  margin: 0;
  font-size: 14px;
  line-height: 1.6;
  color: #0f172a;
  white-space: pre-line;
}

.cq-answer-edit-wrap {
  margin-top: 8px;
}

.cq-inline-form {
  margin-top: 10px;
}

.cq-answer-form {
  background-color: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
  padding: 12px;
}

.cq-inline-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 10px;
}

.cq-umkm-action {
  margin-top: 12px;
}

.cq-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 10px;
  font-size: 14px;
  font-weight: 600;
  padding: 9px 16px;
  cursor: pointer;
  border: 1px solid transparent;
  transition: background-color 0.2s, border-color 0.2s, opacity 0.2s;
}

.cq-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.cq-btn-sm {
  font-size: 13px;
  padding: 7px 12px;
}

.cq-btn-primary {
  background-color: #059669;
  color: #ffffff;
}

.cq-btn-primary:hover:not(:disabled) {
  background-color: #047857;
}

.cq-btn-secondary {
  background-color: #ffffff;
  color: #334155;
  border-color: #cbd5e1;
}

.cq-btn-secondary:hover:not(:disabled) {
  background-color: #f8fafc;
}

.cq-btn-outline {
  background-color: #ffffff;
  color: #059669;
  border-color: #10b981;
}

.cq-btn-outline:hover:not(:disabled) {
  background-color: #ecfdf5;
}

@media (max-width: 640px) {
  .cq-section {
    padding: 16px;
  }

  .cq-header {
    flex-direction: column;
    align-items: flex-start;
  }

  .cq-question-header {
    flex-direction: column;
    align-items: flex-start;
  }

  .cq-form-footer {
    flex-direction: column;
    align-items: stretch;
  }

  .cq-inline-actions {
    flex-direction: column-reverse;
  }
}
</style>
