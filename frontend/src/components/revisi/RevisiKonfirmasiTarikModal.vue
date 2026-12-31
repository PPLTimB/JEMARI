<script setup>
defineProps({
  isOpen: {
    type: Boolean,
    default: false,
  },
  revisionItem: {
    type: Object,
    default: null,
  },
  isLoading: {
    type: Boolean,
    default: false,
  },
})

const emit = defineEmits(['close', 'confirm'])
</script>

<template>
  <div v-if="isOpen" class="modal-backdrop" @click.self="!isLoading && emit('close')">
    <div
      class="modal-dialog"
      role="alertdialog"
      aria-modal="true"
      aria-labelledby="judul-tarik-revisi"
      aria-describedby="deskripsi-tarik-revisi"
    >
      <div class="modal-body">
        <h2 id="judul-tarik-revisi" class="modal-title">Tarik Permintaan Revisi?</h2>
        <p id="deskripsi-tarik-revisi" class="modal-desc">
          Permintaan revisi ini akan ditandai sebagai <strong>Ditarik</strong> dan catatan tidak bisa diubah lagi.
        </p>

        <blockquote v-if="revisionItem?.notes" class="notes-preview">
          "{{ revisionItem.notes }}"
        </blockquote>

        <div class="modal-actions">
          <button type="button" class="btn-batal" :disabled="isLoading" @click="emit('close')">
            Batal
          </button>
          <button type="button" class="btn-tarik" :disabled="isLoading" @click="emit('confirm')">
            {{ isLoading ? 'Menarik...' : 'Ya, Tarik Revisi' }}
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
  max-width: 420px;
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
  color: #0F172A;
}

.modal-desc {
  margin: 0;
  font-size: 14px;
  line-height: 1.5;
  color: #4b5563;
}

.notes-preview {
  margin: 0;
  padding: 10px 12px;
  background-color: #f9fafb;
  border-left: 3px solid #cbd5e1;
  border-radius: 6px;
  font-size: 13.5px;
  color: #334155;
  overflow-wrap: anywhere;
}

.modal-actions {
  display: flex;
  gap: 10px;
  margin-top: 6px;
}

.btn-batal,
.btn-tarik {
  flex: 1;
  min-height: 44px;
  padding: 10px 14px;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
}

.btn-batal {
  background-color: #f3f4f6;
  color: #334155;
  border: 1px solid #E2E8F0;
}

.btn-batal:hover:not(:disabled) {
  background-color: #E2E8F0;
}

.btn-tarik {
  background-color: #dc2626;
  color: #ffffff;
  border: none;
}

.btn-tarik:hover:not(:disabled) {
  background-color: #b91c1c;
}

button:disabled {
  opacity: 0.65;
  cursor: not-allowed;
}
</style>
