<script setup>
import { ref, computed, watch } from 'vue'
import {
  MAX_REVISION_NOTES_LENGTH,
  formatRevisionStatusLabel,
  validateRevisionNotes,
} from './revisiValidation'

const props = defineProps({
  item: {
    type: Object,
    required: true,
  },
  isUpdating: {
    type: Boolean,
    default: false,
  },
  editFieldError: {
    type: String,
    default: '',
  },
  editGeneralError: {
    type: String,
    default: '',
  },
})

const emit = defineEmits(['save-edit', 'request-withdraw', 'cancel-edit'])

const isEditing = ref(false)
const draftNotes = ref(props.item.notes || '')
const clientError = ref('')

watch(
  () => props.item.notes,
  (nextNotes) => {
    if (!isEditing.value) {
      draftNotes.value = nextNotes || ''
    }
  }
)

const isSubmitted = computed(() => props.item.status === 'SUBMITTED')
const statusLabel = computed(() => formatRevisionStatusLabel(props.item.status))
const displayedNoteError = computed(() => clientError.value || props.editFieldError || '')

function formatDateTime(value) {
  if (!value) return '-'
  const parsed = new Date(value)
  if (Number.isNaN(parsed.getTime())) return String(value)

  return parsed.toLocaleString('id-ID', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  })
}

function startEdit() {
  draftNotes.value = props.item.notes || ''
  clientError.value = ''
  isEditing.value = true
}

function cancelEdit() {
  isEditing.value = false
  clientError.value = ''
  draftNotes.value = props.item.notes || ''
  emit('cancel-edit')
}

function submitEdit() {
  const check = validateRevisionNotes(draftNotes.value)
  if (!check.valid) {
    clientError.value = check.message
    return
  }
  clientError.value = ''
  emit('save-edit', {
    id: props.item.id,
    notes: check.normalized,
    onSuccess: () => {
      isEditing.value = false
    },
  })
}
</script>

<template>
  <article class="revisi-item">
    <div class="item-header">
      <div class="item-dates">
        <span class="date-label">Diajukan: {{ formatDateTime(item.createdAt) }}</span>
        <span v-if="item.withdrawnAt" class="date-sub">
          Ditarik: {{ formatDateTime(item.withdrawnAt) }}
        </span>
      </div>

      <span class="status-badge" :class="isSubmitted ? 'badge-submitted' : 'badge-withdrawn'">
        {{ statusLabel }}
      </span>
    </div>

    <div v-if="!isEditing" class="item-body">
      <p class="notes-text">{{ item.notes }}</p>

      <div v-if="isSubmitted" class="item-actions">
        <button type="button" class="btn-ubah" @click="startEdit">
          Ubah
        </button>
        <button type="button" class="btn-tarik" @click="emit('request-withdraw', item)">
          Tarik
        </button>
      </div>
    </div>

    <form v-else class="edit-form" @submit.prevent="submitEdit" novalidate>
      <label :for="`edit-notes-${item.id}`" class="edit-label">Ubah Catatan Perbaikan</label>
      <textarea
        :id="`edit-notes-${item.id}`"
        v-model="draftNotes"
        rows="4"
        :maxlength="MAX_REVISION_NOTES_LENGTH"
        class="edit-textarea"
        :class="{ 'has-error': Boolean(displayedNoteError) }"
        placeholder="Tuliskan bagian hasil kerja yang perlu diperbaiki..."
        :disabled="isUpdating"
      />
      <div class="edit-meta">
        <span v-if="displayedNoteError" class="field-error" role="alert">
          {{ displayedNoteError }}
        </span>
        <span v-else class="field-hint">Maksimal {{ MAX_REVISION_NOTES_LENGTH }} karakter</span>
        <span class="char-count">{{ draftNotes.length }} / {{ MAX_REVISION_NOTES_LENGTH }}</span>
      </div>

      <p v-if="editGeneralError" class="general-error" role="alert">
        {{ editGeneralError }}
      </p>

      <div class="edit-actions">
        <button type="button" class="btn-batal" :disabled="isUpdating" @click="cancelEdit">
          Batal
        </button>
        <button type="submit" class="btn-simpan" :disabled="isUpdating">
          {{ isUpdating ? 'Menyimpan...' : 'Simpan Perubahan' }}
        </button>
      </div>
    </form>
  </article>
</template>

<style scoped>
.revisi-item {
  background-color: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 12px;
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.item-header {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
}

.item-dates {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.date-label {
  font-size: 13px;
  font-weight: 600;
  color: #374151;
}

.date-sub {
  font-size: 12px;
  color: #6b7280;
}

.status-badge {
  font-size: 12px;
  font-weight: 700;
  padding: 4px 10px;
  border-radius: 9999px;
}

.badge-submitted {
  background-color: #eff6ff;
  color: #1d4ed8;
  border: 1px solid #bfdbfe;
}

.badge-withdrawn {
  background-color: #f3f4f6;
  color: #4b5563;
  border: 1px solid #d1d5db;
}

.item-body {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.notes-text {
  margin: 0;
  font-size: 14.5px;
  line-height: 1.55;
  color: #111827;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}

.item-actions,
.edit-actions {
  display: flex;
  gap: 10px;
}

.btn-ubah,
.btn-tarik,
.btn-batal,
.btn-simpan {
  min-height: 44px;
  padding: 9px 16px;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
}

.btn-ubah {
  background-color: #eff6ff;
  color: #1d4ed8;
  border: 1px solid #bfdbfe;
}

.btn-ubah:hover {
  background-color: #dbeafe;
}

.btn-tarik {
  background-color: #fef2f2;
  color: #dc2626;
  border: 1px solid #fecaca;
}

.btn-tarik:hover {
  background-color: #fee2e2;
}

.edit-form {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.edit-label {
  font-size: 13px;
  font-weight: 600;
  color: #374151;
}

.edit-textarea {
  width: 100%;
  padding: 10px 12px;
  border: 1px solid #cbd5e1;
  border-radius: 8px;
  font-family: inherit;
  font-size: 14px;
  line-height: 1.5;
  color: #0f172a;
  resize: vertical;
}

.edit-textarea:focus {
  outline: none;
  border-color: #2563eb;
  box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.12);
}

.edit-textarea.has-error {
  border-color: #dc2626;
}

.edit-meta {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  font-size: 12.5px;
}

.field-hint,
.char-count {
  color: #6b7280;
}

.field-error,
.general-error {
  margin: 0;
  color: #dc2626;
  font-size: 13px;
  font-weight: 500;
}

.btn-batal {
  flex: 1;
  background-color: #f3f4f6;
  color: #374151;
  border: 1px solid #d1d5db;
}

.btn-simpan {
  flex: 1;
  background-color: #2563eb;
  color: #ffffff;
  border: none;
}

.btn-simpan:hover:not(:disabled) {
  background-color: #1d4ed8;
}

button:disabled {
  opacity: 0.65;
  cursor: not-allowed;
}
</style>
