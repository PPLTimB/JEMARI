<script setup>
import StarRating from './StarRating.vue'

defineProps({
  isOpen: {
    type: Boolean,
    default: false,
  },
  reviewItem: {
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
      data-testid="modal-konfirmasi-hapus"
      role="alertdialog"
      aria-modal="true"
      aria-labelledby="judul-hapus-ulasan"
      aria-describedby="deskripsi-hapus-ulasan"
    >
      <div class="modal-body">
        <h2 id="judul-hapus-ulasan" class="modal-title">Hapus Ulasan Proyek?</h2>
        <p id="deskripsi-hapus-ulasan" class="modal-desc">
          Ulasan yang dihapus akan dihilangkan dari daftar ulasan freelancer dan perhitungan rata-rata rating.
        </p>

        <div v-if="reviewItem" class="review-preview">
          <StarRating :model-value="reviewItem.rating" readonly size="sm" />
          <blockquote v-if="reviewItem.comment" class="comment-preview">
            "{{ reviewItem.comment }}"
          </blockquote>
        </div>

        <div class="modal-actions">
          <button
            type="button"
            class="btn-batal-hapus"
            data-testid="btn-batal-hapus"
            :disabled="isLoading"
            @click="emit('close')"
          >
            Batal
          </button>
          <button
            type="button"
            class="btn-konfirmasi-hapus"
            data-testid="btn-konfirmasi-hapus"
            :disabled="isLoading"
            @click="emit('confirm')"
          >
            {{ isLoading ? 'Menghapus...' : 'Ya, Hapus Ulasan' }}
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
  color: #111827;
}

.modal-desc {
  margin: 0;
  font-size: 14px;
  line-height: 1.5;
  color: #4b5563;
}

.review-preview {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 10px 12px;
  background-color: #f9fafb;
  border-left: 3px solid #cbd5e1;
  border-radius: 6px;
}

.comment-preview {
  margin: 0;
  font-size: 13.5px;
  color: #374151;
  overflow-wrap: anywhere;
}

.modal-actions {
  display: flex;
  gap: 10px;
  margin-top: 6px;
}

.btn-batal-hapus,
.btn-konfirmasi-hapus {
  flex: 1;
  min-height: 44px;
  padding: 10px 14px;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
}

.btn-batal-hapus {
  background-color: #f3f4f6;
  color: #374151;
  border: 1px solid #d1d5db;
}

.btn-batal-hapus:hover:not(:disabled) {
  background-color: #e5e7eb;
}

.btn-konfirmasi-hapus {
  background-color: #dc2626;
  color: #ffffff;
  border: none;
}

.btn-konfirmasi-hapus:hover:not(:disabled) {
  background-color: #b91c1c;
}

button:disabled {
  opacity: 0.65;
  cursor: not-allowed;
}
</style>
