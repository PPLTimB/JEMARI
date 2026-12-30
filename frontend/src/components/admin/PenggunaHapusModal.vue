<script setup>
const props = defineProps({
  isOpen: {
    type: Boolean,
    default: false,
  },
  userItem: {
    type: Object,
    default: null,
  },
  isLoading: {
    type: Boolean,
    default: false,
  },
})

const emit = defineEmits(['close', 'confirm'])

function handleConfirm() {
  if (!props.isOpen || props.isLoading || !props.userItem) return
  emit('confirm')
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
      data-testid="modal-hapus-pengguna"
      role="alertdialog"
      aria-modal="true"
      aria-labelledby="judul-modal-hapus"
      aria-describedby="deskripsi-modal-hapus"
    >
      <div class="modal-body">
        <h2 id="judul-modal-hapus" class="modal-title">Hapus Akun Pengguna?</h2>
        <p id="deskripsi-modal-hapus" class="modal-desc">
          Tindakan ini akan menghapus akun <strong>{{ userItem?.email }}</strong> secara permanen
          dan <strong>tidak dapat dikembalikan</strong>.
        </p>

        <div class="warning-box">
          <strong>Peringatan Penghapusan Data:</strong>
          <p class="warning-text">
            Seluruh data profil, keahlian, pengalaman, portofolio, request, lamaran, shortlist,
            request tersimpan, dan paket jasa milik akun ini akan <strong>ikut terhapus</strong>.
            Disarankan untuk <strong>menonaktifkan akun</strong> sebagai gantinya bila riwayat data
            masih diperlukan.
          </p>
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
            class="btn-konfirmasi btn-danger"
            data-testid="btn-konfirmasi"
            :disabled="!isOpen || isLoading || !userItem"
            @click="handleConfirm"
          >
            {{ isLoading ? 'Menghapus...' : 'Ya, Hapus Akun' }}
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
  color: #991b1b;
}

.modal-desc {
  margin: 0;
  font-size: 14px;
  line-height: 1.5;
  color: #374151;
  overflow-wrap: anywhere;
}

.warning-box {
  padding: 12px;
  border-radius: 8px;
  background-color: #fef2f2;
  border: 1px solid #fecaca;
  color: #7f1d1d;
  font-size: 13px;
  line-height: 1.5;
}

.warning-text {
  margin: 4px 0 0;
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

button:disabled {
  opacity: 0.65;
  cursor: not-allowed;
}
</style>
