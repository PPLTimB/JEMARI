<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import RevisiPanel from '../../components/revisi/RevisiPanel.vue'

const route = useRoute()
const router = useRouter()

const pesananId = computed(() => route.params.pesananId)

function goBack() {
  if (window.history.length > 1) {
    router.back()
  } else {
    router.push('/request-saya')
  }
}
</script>

<template>
  <div class="revisi-page">
    <div class="revisi-container">
      <div class="top-nav">
        <button type="button" class="back-btn" @click="goBack">
          &larr; Kembali
        </button>
      </div>

      <header class="page-header">
        <span class="order-chip">Pesanan #{{ pesananId }}</span>
        <h1 class="page-title">Pengajuan Revisi</h1>
        <p class="page-subtitle">
          Ajukan atau kelola permintaan perbaikan hasil kerja selama kuota revisi masih tersedia.
        </p>
      </header>

      <RevisiPanel :pesanan-id="pesananId" />
    </div>
  </div>
</template>

<style scoped>
.revisi-page {
  min-height: calc(100vh - 68px);
  background-color: #f9fafb;
  padding: 16px 14px 40px;
}

.revisi-container {
  max-width: 720px;
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.top-nav {
  display: flex;
  align-items: center;
}

.back-btn {
  min-height: 40px;
  padding: 6px 12px;
  background-color: #ffffff;
  border: 1px solid #E2E8F0;
  border-radius: 8px;
  font-size: 13.5px;
  font-weight: 600;
  color: #334155;
  cursor: pointer;
}

.back-btn:hover {
  background-color: #f3f4f6;
}

.page-header {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.order-chip {
  align-self: flex-start;
  font-size: 12px;
  font-weight: 700;
  color: #1d4ed8;
  background-color: #eff6ff;
  border: 1px solid #bfdbfe;
  padding: 4px 10px;
  border-radius: 6px;
}

.page-title {
  margin: 0;
  font-size: 22px;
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
  .revisi-page {
    padding: 28px 20px 48px;
  }

  .page-title {
    font-size: 26px;
  }
}
</style>
