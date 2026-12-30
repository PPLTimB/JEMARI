<script setup>
import KelolaPenggunaPanel from '../../components/admin/KelolaPenggunaPanel.vue'
</script>

<template>
  <div class="kelola-pengguna-page">
    <div class="kelola-pengguna-container">
      <header class="page-header">
        <span class="role-chip">Admin</span>
        <h1 class="page-title">Kelola Pengguna</h1>
        <p class="page-subtitle">
          Tambah, cari, lihat detail, aktifkan atau nonaktifkan, serta hapus akun pengguna UMKM dan
          Freelancer.
        </p>
      </header>

      <KelolaPenggunaPanel />
    </div>
  </div>
</template>

<style scoped>
.kelola-pengguna-page {
  min-height: calc(100vh - 68px);
  background-color: #f9fafb;
  padding: 20px 14px 48px;
}

.kelola-pengguna-container {
  max-width: 1120px;
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.page-header {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.role-chip {
  align-self: flex-start;
  font-size: 12px;
  font-weight: 700;
  color: #b45309;
  background-color: #fef3c7;
  border: 1px solid #fde68a;
  padding: 4px 10px;
  border-radius: 6px;
}

.page-title {
  margin: 0;
  font-size: 24px;
  font-weight: 800;
  color: #0f172a;
}

.page-subtitle {
  margin: 0;
  font-size: 14px;
  color: #4b5563;
  line-height: 1.5;
}

@media (min-width: 640px) {
  .kelola-pengguna-page {
    padding: 28px 20px 56px;
  }

  .page-title {
    font-size: 28px;
  }
}
</style>
