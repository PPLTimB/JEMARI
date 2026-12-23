<template>
  <div class="work-approval-panel" data-testid="work-approval-panel">
    <div class="panel-header">
      <div>
        <h3>Setujui Hasil Pekerjaan</h3>
        <p class="panel-subtitle">
          Status proyek:
          <span data-testid="work-approval-status" class="status-badge" :class="{ 'status-selesai': isApproved }">
            {{ displayStatus }}
          </span>
        </p>
      </div>
    </div>

    <div v-if="isApproved" class="success-message" data-testid="work-approval-success" role="status">
      <strong>Selesai</strong>
      <p>{{ displaySuccessMessage }}</p>
    </div>

    <template v-else-if="projectStatus === 'BERJALAN'">
      <div class="panel-content">
        <p class="info-text">
          Apakah Anda yakin ingin menyetujui hasil pekerjaan ini?
          <br />
          Total dana (DP 50% + pelunasan 50%) akan dicairkan ke saldo freelancer.
        </p>

        <div class="confirmation-warning">
          <strong>⚠️ Peringatan:</strong> Tindakan ini <strong>TIDAK BISA DIBATALKAN</strong> setelah dikirim.
        </div>

        <button
          id="approve-work-approval-button"
          data-testid="approve-work-approval-button"
          class="btn-approve"
          type="button"
          :disabled="isLoading"
          @click="openConfirmDialog"
        >
          <span v-if="isLoading">Sedang memproses...</span>
          <span v-else>Setujui Hasil dan Cairkan Dana</span>
        </button>
      </div>

      <div
        v-if="showConfirmDialog"
        class="modal-backdrop"
        data-testid="confirm-dialog"
        role="dialog"
        aria-modal="true"
        aria-labelledby="confirm-dialog-title"
      >
        <div class="modal-content">
          <h4 id="confirm-dialog-title">Konfirmasi Persetujuan</h4>
          <p class="modal-warning">
            Tindakan ini <strong>TIDAK BISA DIBATALKAN</strong> dan akan mencairkan
            <strong>total dana (DP 50% + pelunasan 50%)</strong> ke saldo freelancer.
          </p>
          <div class="modal-actions">
            <button
              id="cancel-work-approval-button"
              data-testid="cancel-work-approval-button"
              class="btn-cancel"
              type="button"
              :disabled="isLoading"
              @click="closeConfirmDialog"
            >
              Batal
            </button>
            <button
              id="confirm-work-approval-button"
              data-testid="confirm-work-approval-button"
              class="btn-confirm"
              type="button"
              :disabled="isLoading"
              @click="confirmApprove"
            >
              <span v-if="isLoading">Mengirim...</span>
              <span v-else>Setujui dan Cairkan Dana</span>
            </button>
          </div>
        </div>
      </div>
    </template>

    <div v-else class="info-message" data-testid="work-approval-unavailable">
      Persetujuan hanya dapat dilakukan saat status proyek <strong>BERJALAN</strong>.
      Status saat ini: {{ projectStatus }}.
    </div>

    <div v-if="errorMessage" class="error-message" data-testid="work-approval-error" role="alert">
      {{ errorMessage }}
    </div>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { APPROVED_STATUS, canApprove, submitWorkApproval } from '@/services/workApprovalService'

const props = defineProps({
  projectId: {
    type: [Number, String],
    required: true,
  },
  projectStatus: {
    type: String,
    required: true,
  },
})

const emit = defineEmits(['approved'])

const isLoading = ref(false)
const showConfirmDialog = ref(false)
const submitSucceeded = ref(false)
const errorMessage = ref('')
const successMessage = ref('')

const isApproved = computed(
  () => props.projectStatus === APPROVED_STATUS || submitSucceeded.value,
)

const canSubmit = computed(() => {
  if (isLoading.value || isApproved.value) return false
  if (props.projectStatus !== 'BERJALAN') return false
  return canApprove(props.projectStatus).canApprove
})

const displayStatus = computed(() => (isApproved.value ? APPROVED_STATUS : props.projectStatus))

const displaySuccessMessage = computed(
  () =>
    successMessage.value ||
    'Persetujuan berhasil. Total dana (DP 50% + pelunasan 50%) telah dicairkan ke saldo freelancer.',
)

const formatAmount = (value) => {
  if (value === null || value === undefined || value === '') return ''
  const amount = Number(value)
  if (Number.isNaN(amount)) return String(value)
  return new Intl.NumberFormat('id-ID', {
    style: 'currency',
    currency: 'IDR',
    maximumFractionDigits: 0,
  }).format(amount)
}

function openConfirmDialog() {
  if (!canSubmit.value) return
  showConfirmDialog.value = true
}

function closeConfirmDialog() {
  if (isLoading.value) return
  showConfirmDialog.value = false
}

function confirmApprove() {
  if (isLoading.value || !canSubmit.value) return
  showConfirmDialog.value = false
  handleApprove()
}

async function handleApprove() {
  if (isLoading.value || !canSubmit.value) return

  isLoading.value = true
  errorMessage.value = ''
  successMessage.value = ''

  try {
    const result = await submitWorkApproval(props.projectId, 'Disetujui melalui WorkApprovalPanel')
    submitSucceeded.value = true

    const amountText = formatAmount(result?.amountReleased)
    successMessage.value = amountText
      ? `Persetujuan berhasil. Total dana ${amountText} telah dicairkan ke saldo freelancer.`
      : 'Persetujuan berhasil. Total dana (DP 50% + pelunasan 50%) telah dicairkan ke saldo freelancer.'

    emit('approved', result)
  } catch (error) {
    errorMessage.value = error?.message || 'Gagal menyetujui hasil kerja. Silakan coba lagi.'
  } finally {
    isLoading.value = false
  }
}
</script>

<style scoped>
.work-approval-panel {
  max-width: 520px;
  margin: 2rem auto;
  border: 2px solid #1d4ed8;
  border-radius: 12px;
  background: #ffffff;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
  overflow: hidden;
  font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif;
}

.panel-header {
  background: #1d4ed8;
  color: #ffffff;
  padding: 20px 24px;
}

.panel-header h3 {
  margin: 0;
  font-size: 1.15rem;
}

.panel-subtitle {
  margin: 8px 0 0;
  font-size: 0.9rem;
}

.status-badge {
  display: inline-block;
  padding: 2px 10px;
  border-radius: 999px;
  background: #dbeafe;
  color: #1e40af;
  font-weight: 600;
}

.status-selesai {
  background: #dcfce7;
  color: #166534;
}

.panel-content {
  padding: 24px;
  background: #f8f9fa;
}

.info-text {
  margin: 0 0 12px;
  font-size: 0.95rem;
  color: #334155;
}

.confirmation-warning {
  background: #fef2f2;
  border-left: 4px solid #fca5a5;
  padding: 12px 16px;
  margin: 0 0 16px;
  border-radius: 6px;
  font-size: 0.875rem;
  color: #991b1b;
  font-weight: 500;
}

.btn-approve {
  width: 100%;
  padding: 12px 24px;
  background: #1d4ed8;
  color: #ffffff;
  border: none;
  border-radius: 8px;
  font-size: 1rem;
  font-weight: 500;
  cursor: pointer;
  transition: background 0.2s;
}

.btn-approve:hover:not(:disabled) {
  background: #1e40af;
}

.btn-approve:disabled {
  background: #9ca3af;
  cursor: not-allowed;
}

.modal-backdrop {
  position: fixed;
  inset: 0;
  z-index: 1000;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 16px;
  background: rgba(17, 24, 39, 0.55);
}

.modal-content {
  width: 100%;
  max-width: 460px;
  background: #ffffff;
  border-radius: 12px;
  padding: 24px;
  box-shadow: 0 20px 45px rgba(0, 0, 0, 0.25);
}

.modal-content h4 {
  margin: 0 0 12px;
  font-size: 1.1rem;
  color: #0F172A;
}

.modal-warning {
  margin: 0 0 20px;
  font-size: 0.95rem;
  line-height: 1.5;
  color: #334155;
}

.modal-actions {
  display: flex;
  gap: 12px;
  justify-content: flex-end;
  flex-wrap: wrap;
}

.btn-cancel,
.btn-confirm {
  padding: 10px 20px;
  border: none;
  border-radius: 8px;
  font-size: 0.95rem;
  font-weight: 500;
  cursor: pointer;
}

.btn-cancel {
  background: #E2E8F0;
  color: #334155;
}

.btn-cancel:hover:not(:disabled) {
  background: #E2E8F0;
}

.btn-confirm {
  background: #1d4ed8;
  color: #ffffff;
}

.btn-confirm:hover:not(:disabled) {
  background: #1e40af;
}

.btn-cancel:disabled,
.btn-confirm:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.success-message {
  margin: 24px;
  padding: 16px;
  border: 1px solid #bbf7d0;
  border-left: 4px solid #22c55e;
  border-radius: 8px;
  background: #f0fdf4;
  color: #14532d;
}

.success-message p {
  margin: 8px 0 0;
  font-size: 0.95rem;
}

.error-message {
  margin: 16px 24px 24px;
  padding: 12px 16px;
  border: 1px solid #fecaca;
  border-left: 4px solid #dc2626;
  border-radius: 8px;
  background: #fef2f2;
  color: #991b1b;
  font-size: 0.9rem;
}

.info-message {
  margin: 24px;
  padding: 12px 16px;
  border: 1px solid #E2E8F0;
  border-radius: 8px;
  background: #f9fafb;
  color: #4b5563;
  font-size: 0.9rem;
}
</style>