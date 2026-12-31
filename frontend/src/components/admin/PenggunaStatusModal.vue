<script setup>
import { ref, computed, watch } from 'vue'
import { MAX_LENGTHS } from './adminUserConstants'
import { validateStatusReason } from './adminUserValidation'

const props = defineProps({
  isOpen: {
    type: Boolean,
    default: false,
  },
  userItem: {
    type: Object,
    default: null,
  },
  targetStatus: {
    type: String,
    default: 'INACTIVE',
  },
  isLoading: {
    type: Boolean,
    default: false,
  },
})

const emit = defineEmits(['close', 'confirm'])

const reasonInput = ref('')
const reasonError = ref('')

const isDeactivating = computed(() => props.targetStatus === 'INACTIVE')
const dialogTitle = computed(() =>
  isDeactivating.value ? 'Nonaktifkan Akun Pengguna?' : 'Aktifkan Akun Pengguna?'
)
const confirmLabel = computed(() => {
  if (props.isLoading) {
    return isDeactivating.value ? 'Menonaktifkan...' : 'Mengaktifkan...'
  }
  return 'Konfirmasi'
})

watch(
  () => [props.isOpen, props.userItem?.id, props.targetStatus],
  ([open]) => {
    if (open) {
      reasonInput.value = ''
      reasonError.value = ''
    }
  }
)

function handleInput() {
  if (reasonError.value) {
    reasonError.value = ''
  }
}

function handleConfirm() {
  if (props.isLoading || !props.userItem) return
  const check = validateStatusReason(reasonInput.value)
  if (!check.valid) {
    reasonError.value = check.message
    return
  }
  emit('confirm', { reason: check.normalized })
}

function handleClose() {
  if (props.isLoading) return
  emit('close')
}
</script>

<template>
  <div v-if="isOpen" class="modal-backdrop" @click.self="handleClose">
    <div
      class="modal-dialog"
      data-testid="modal-status-pengguna"
      role="alertdialog"
      aria-modal="true"
      aria-labelledby="judul-modal-status"
      aria-describedby="deskripsi-modal-status"
    >
      <div class="modal-body">
        <h2 id="judul-modal-status" class="modal-title">{{ dialogTitle }}</h2>
        <p id="deskripsi-modal-status" class="modal-desc">
          <template v-if="isDeactivating">
            Akun <strong>{{ userItem?.email }}</strong> akan dinonaktifkan dan tidak dapat masuk ke
            platform hingga diaktifkan kembali. Data akun tidak akan dihapus.
          </template>
          <template v-else>
            Akun <strong>{{ userItem?.email }}</strong> akan diaktifkan kembali sehingga dapat masuk
            dan menggunakan platform.
          </template>
        </p>

        <div class="form-group">
          <label for="input-alasan-status" class="form-label">Alasan (opsional)</label>
          <textarea
            id="input-alasan-status"
            v-model="reasonInput"
            rows="3"
            :maxlength="MAX_LENGTHS.reason"
            class="input-alasan"
            :class="{ 'has-error': Boolean(reasonError) }"
            data-testid="input-alasan"
            placeholder="Catat alasan perubahan status untuk riwayat audit..."
            :disabled="isLoading"
            @input="handleInput"
          />
          <div class="input-meta">
            <span
              v-if="reasonError"
              class="field-error"
              data-testid="field-error-reason"
              role="alert"
            >
              {{ reasonError }}
            </span>
            <span v-else class="field-hint">Tersimpan pada log perubahan status.</span>
            <span class="char-counter" data-testid="char-counter">
              {{ reasonInput.length }} / {{ MAX_LENGTHS.reason }}
            </span>
          </div>
        </div>

        <div class="modal-actions">
          <button
            type="button"
            class="btn-batal-modal"
            data-testid="btn-batal-modal"
            :disabled="isLoading"
            @click="handleClose"
          >
            Batal
          </button>
          <button
            type="button"
            class="btn-konfirmasi"
            :class="isDeactivating ? 'btn-danger' : 'btn-success'"
            data-testid="btn-konfirmasi"
            :disabled="isLoading"
            @click="handleConfirm"
          >
            {{ confirmLabel }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.modal-backdrop {
  position: fixed;
  inset: 0;
  background-color: rgba(15, 23, 42, 0.58);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 16px;
  z-index: 1000;
}

.modal-dialog {
  width: 100%;
  max-width: 440px;
  background-color: #ffffff;
  border-radius: 14px;
  box-shadow: 0 20px 25px -5px rgba(0, 0, 0, 0.14);
}

.modal-body {
  padding: 20px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.modal-title {
  margin: 0;
  font-size: 18px;
  font-weight: 700;
  color: #111827;
}

.modal-desc {
  margin: 0;
  font-size: 14px;
  line-height: 1.5;
  color: #4b5563;
  overflow-wrap: anywhere;
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.form-label {
  font-size: 13.5px;
  font-weight: 600;
  color: #374151;
}

.input-alasan {
  width: 100%;
  box-sizing: border-box;
  padding: 10px 12px;
  border: 1px solid #cbd5e1;
  border-radius: 8px;
  font-family: inherit;
  font-size: 14px;
  line-height: 1.45;
  color: #0f172a;
  resize: vertical;
}

.input-alasan:focus {
  outline: none;
  border-color: #2563eb;
  box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.12);
}

.input-alasan.has-error {
  border-color: #dc2626;
}

.input-meta {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 8px;
  font-size: 12px;
}

.field-hint,
.char-counter {
  color: #6b7280;
}

.char-counter {
  flex-shrink: 0;
}

.field-error {
  color: #dc2626;
  font-size: 12.5px;
  font-weight: 600;
}

.modal-actions {
  display: flex;
  gap: 10px;
  margin-top: 6px;
}

.btn-batal-modal,
.btn-konfirmasi {
  flex: 1;
  min-height: 44px;
  padding: 10px 14px;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
}

.btn-batal-modal {
  background-color: #f3f4f6;
  color: #374151;
  border: 1px solid #d1d5db;
}

.btn-batal-modal:hover:not(:disabled) {
  background-color: #e5e7eb;
}

.btn-konfirmasi.btn-danger {
  background-color: #dc2626;
  color: #ffffff;
  border: none;
}

.btn-konfirmasi.btn-danger:hover:not(:disabled) {
  background-color: #b91c1c;
}

.btn-konfirmasi.btn-success {
  background-color: #059669;
  color: #ffffff;
  border: none;
}

.btn-konfirmasi.btn-success:hover:not(:disabled) {
  background-color: #047857;
}

button:disabled {
  opacity: 0.65;
  cursor: not-allowed;
}
</style>
