<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { fetchRincianBiayaUmkm } from '../api/paketVarian'
import { formatRupiah, formatRentangDurasi } from '../utils/rupiahPaket'
import projectService from '../services/projectService'
import PaketGaleriPlaceholder from '../components/paket/PaketGaleriPlaceholder.vue'
import PaketRincianBiayaCard from '../components/paket/PaketRincianBiayaCard.vue'

const route = useRoute()
const router = useRouter()

const paketId = computed(() => route.params.id)

const loading = ref(true)
const errorState = ref(null)
const rincianBiaya = ref(null)

// State Modal Pesan Paket (PBI-13)
const showOrderModal = ref(false)
const orderNotes = ref('')
const submittingOrder = ref(false)
const orderError = ref('')

const userRole = computed(() => {
  const rawUser = localStorage.getItem('user') || localStorage.getItem('jemari_user')
  if (rawUser) {
    try {
      const parsed = JSON.parse(rawUser)
      if (parsed?.role) {
        return String(parsed.role).replace(/^ROLE_/i, '').toUpperCase()
      }
    } catch (_) {}
  }

  const token =
    localStorage.getItem('jemari_token') ||
    localStorage.getItem('jemari_jwt_token') ||
    localStorage.getItem('token') ||
    localStorage.getItem('accessToken')

  if (!token || !token.includes('.')) return null

  try {
    const base64 = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')
    const payload = JSON.parse(window.atob(base64))
    const rawRole =
      payload.role ||
      (Array.isArray(payload.roles) ? payload.roles[0] : null) ||
      (Array.isArray(payload.authorities) ? payload.authorities[0] : null)
    return rawRole ? String(rawRole).replace(/^ROLE_/i, '').toUpperCase() : null
  } catch (_) {
    return null
  }
})

function bukaModalPesan() {
  const token =
    localStorage.getItem('jemari_token') ||
    localStorage.getItem('jemari_jwt_token') ||
    localStorage.getItem('token') ||
    localStorage.getItem('accessToken')

  if (!token) {
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }

  orderNotes.value = ''
  orderError.value = ''
  showOrderModal.value = true
}

async function submitPesanPaket() {
  submittingOrder.value = true
  orderError.value = ''

  try {
    await projectService.createOrder({
      servicePackageId: Number(paketId.value),
      notes: orderNotes.value.trim(),
    })
    showOrderModal.value = false
    router.push('/umkm/pesanan')
  } catch (err) {
    orderError.value =
      err.response?.data?.message ||
      'Gagal membuat pesanan paket. Pastikan profil UMKM Anda sudah lengkap.'
  } finally {
    submittingOrder.value = false
  }
}

async function muatRincianPaket() {
  loading.value = true
  errorState.value = null

  try {
    const data = await fetchRincianBiayaUmkm(paketId.value)
    rincianBiaya.value = data
  } catch (err) {
    errorState.value = {
      status: err.status || 500,
      message: err.message || 'Terjadi kesalahan saat memuat rincian paket.',
    }
  } finally {
    loading.value = false
  }
}

function handleKembaliKeKatalog() {
  router.push('/#katalog').catch(() => {
    router.push('/')
  })
}

onMounted(() => {
  muatRincianPaket()
})
</script>

<template>
  <div class="page-container">
    <!-- Navigasi Atas / Breadcrumb -->
    <nav class="top-nav" aria-label="Navigasi halaman">
      <button type="button" class="btn-back" @click="handleKembaliKeKatalog">← Katalog Jasa</button>

      <router-link
        v-if="userRole === 'FREELANCER'"
        :to="`/freelancer/paket/${paketId}/varian`"
        class="link-mode-freelancer"
        title="Buka panel kelola varian untuk freelancer"
      >
        ⚙️ Mode Freelancer: Kelola Varian
      </router-link>
    </nav>

    <!-- State 1: Memuat Data (Loading) -->
    <main v-if="loading" class="state-container loading-state" aria-busy="true">
      <div class="spinner" aria-hidden="true"></div>
      <p>Memuat rincian paket jasa...</p>
    </main>

    <!-- State 2: Paket Tidak Tersedia / Error -->
    <main v-else-if="errorState" class="state-container error-state" role="alert">
      <div class="error-card">
        <span class="error-icon" aria-hidden="true">⚠️</span>
        <h1 v-if="errorState.status === 404" class="error-title">Paket Tidak Tersedia</h1>
        <h1 v-else class="error-title">Gagal Memuat Paket</h1>

        <p class="error-message">
          {{ errorState.message }}
        </p>

        <div class="error-actions">
          <button type="button" class="btn-action-primary" @click="handleKembaliKeKatalog">
            Kembali ke Katalog
          </button>
          <button
            v-if="errorState.status !== 404"
            type="button"
            class="btn-action-secondary"
            @click="muatRincianPaket"
          >
            Coba Lagi
          </button>
        </div>
      </div>
    </main>

    <!-- State 3: Berhasil Memuat Rincian Paket -->
    <main v-else-if="rincianBiaya" class="content-grid">
      <!-- Kolom Kiri: Galeri Hasil Kerja Placeholder -->
      <section class="kolom-kiri" aria-label="Galeri hasil kerja">
        <PaketGaleriPlaceholder />
      </section>

      <!-- Kolom Kanan: Rincian Info & Biaya Paket -->
      <section class="kolom-kanan" aria-label="Informasi dan rincian biaya paket">
        <header class="paket-header">
          <div class="kategori-pill">
            <span>Kategori: Jasa Digital</span>
            <small class="badge-fase">(PBI-03)</small>
          </div>

          <h1 class="paket-title">Paket Jasa Digital #{{ rincianBiaya.packageId }}</h1>

          <div class="harga-mulai-section">
            <span class="label-mulai">Mulai dari</span>
            <span class="harga-nominal">
              {{ formatRupiah(rincianBiaya.hargaMulai) }}
            </span>
          </div>
        </header>

        <div class="ringkasan-kotak-grid">
          <div class="kotak-info">
            <span class="kotak-label">Revisi</span>
            <strong class="kotak-nilai">3x Revisi</strong>
            <small class="kotak-sub">(Ketentuan PBI-20)</small>
          </div>

          <div class="kotak-info">
            <span class="kotak-label">Estimasi</span>
            <strong class="kotak-nilai">
              {{
                formatRentangDurasi(
                  rincianBiaya.ringkasanEstimasi?.durasiTercepat,
                  rincianBiaya.ringkasanEstimasi?.durasiTerlama,
                )
              }}
            </strong>
            <small class="kotak-sub">(Berdasarkan varian aktif)</small>
          </div>
        </div>

        <div class="syarat-ketentuan-box">
          <h2 class="section-heading">Syarat & Ketentuan Pengerjaan</h2>
          <ul class="syarat-list">
            <li>Pengerjaan dimulai segera setelah freelancer mengonfirmasi pesanan.</li>
            <li>Revisi mengikuti kuota paket dan hanya untuk konsep yang disepakati.</li>
            <li>File hasil kerja diserahkan dalam format digital standar platform.</li>
          </ul>
        </div>

        <div class="penyedia-row">
          <div class="penyedia-avatar" aria-hidden="true">👤</div>
          <div class="penyedia-info">
            <span class="penyedia-label">Penyedia Jasa:</span>
            <strong class="penyedia-nama">Freelancer Pemula / Mahasiswa</strong>
            <small class="penyedia-lokasi">Indonesia • Profil Terverifikasi</small>
          </div>
          <button
            type="button"
            class="btn-profil-disabled"
            disabled
            title="Modul profil freelancer belum tersedia"
          >
            Profil ›
          </button>
        </div>

        <section class="section-rincian">
          <PaketRincianBiayaCard
            :varian="rincianBiaya.varian"
            :hargaMulai="rincianBiaya.hargaMulai"
          />
        </section>

        <!-- Tombol Aksi Pemesanan Paket (PBI-13) -->
        <div class="transaksi-actions">
          <button
            v-if="userRole === 'FREELANCER'"
            type="button"
            class="btn-pesan-disabled"
            disabled
            title="Akun Freelancer tidak dapat memesan paket jasa"
          >
            Login sebagai UMKM untuk Memesan Paket
          </button>

          <button
            v-else
            type="button"
            class="btn-pesan-aktif"
            @click="bukaModalPesan"
          >
            🛒 Pesan Paket Sekarang
          </button>

          <router-link
            v-if="userRole === 'UMKM'"
            to="/umkm/pesanan"
            class="btn-lihat-pesanan"
          >
            Lihat Daftar Pesanan Saya →
          </router-link>
        </div>
      </section>
    </main>

    <!-- Modal Konfirmasi & Catatan Pemesanan Paket -->
    <div v-if="showOrderModal" class="modal-backdrop" @click.self="showOrderModal = false">
      <div class="modal-card" role="dialog" aria-modal="true" aria-labelledby="modal-order-title">
        <div class="modal-header">
          <h2 id="modal-order-title">Pesan Paket Jasa #{{ rincianBiaya?.packageId }}</h2>
          <button type="button" class="btn-close-modal" @click="showOrderModal = false">✕</button>
        </div>

        <div class="modal-body">
          <div class="ringkasan-order-box">
            <span>Estimasi Harga Paket</span>
            <strong>{{ formatRupiah(rincianBiaya?.hargaMulai) }}</strong>
          </div>

          <label for="order-notes" class="form-label">
            Catatan Tambahan untuk Freelancer <span class="optional-text">(Opsional)</span>
          </label>
          <textarea
            id="order-notes"
            v-model="orderNotes"
            rows="4"
            class="form-textarea"
            placeholder="Contoh: Tolong buatkan desain logo minimalis dengan warna dominan biru..."
          ></textarea>

          <p v-if="orderError" class="alert-error">{{ orderError }}</p>
        </div>

        <div class="modal-footer">
          <button
            type="button"
            class="btn-action-secondary"
            :disabled="submittingOrder"
            @click="showOrderModal = false"
          >
            Batal
          </button>
          <button
            type="button"
            class="btn-action-primary"
            :disabled="submittingOrder"
            @click="submitPesanPaket"
          >
            {{ submittingOrder ? 'Memproses...' : 'Konfirmasi Pesanan' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.page-container {
  max-width: 1080px;
  margin: 0 auto;
  padding: 24px 16px 48px 16px;
  font-family: Arial, sans-serif;
  color: #1f2937;
}

.top-nav {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 24px;
  flex-wrap: wrap;
  gap: 12px;
}

.btn-back {
  background: transparent;
  border: none;
  color: #7c3aed;
  font-size: 14px;
  font-weight: 700;
  cursor: pointer;
  padding: 8px 0;
  display: inline-flex;
  align-items: center;
  min-height: 44px;
}

.btn-back:hover {
  text-decoration: underline;
}

.link-mode-freelancer {
  font-size: 13px;
  font-weight: 600;
  color: #4b5563;
  text-decoration: none;
  background-color: #f3f4f6;
  padding: 8px 14px;
  border-radius: 8px;
  border: 1px solid #d1d5db;
  display: inline-flex;
  align-items: center;
  min-height: 44px;
}

.link-mode-freelancer:hover {
  background-color: #e5e7eb;
  color: #111827;
}

.state-container {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 360px;
  text-align: center;
}

.spinner {
  width: 44px;
  height: 44px;
  border: 4px solid #e5e7eb;
  border-top-color: #7c3aed;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
  margin-bottom: 16px;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

.error-card {
  max-width: 480px;
  padding: 36px 24px;
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 12px;
  box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.05);
}

.error-icon {
  font-size: 44px;
  display: block;
  margin-bottom: 12px;
}

.error-title {
  font-size: 20px;
  font-weight: 700;
  color: #111827;
  margin: 0 0 8px 0;
}

.error-message {
  font-size: 14px;
  color: #4b5563;
  margin: 0 0 24px 0;
  line-height: 1.5;
}

.error-actions {
  display: flex;
  gap: 12px;
  justify-content: center;
  flex-wrap: wrap;
}

.btn-action-primary {
  padding: 12px 20px;
  background-color: #7c3aed;
  color: #ffffff;
  border: none;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  min-height: 44px;
}

.btn-action-primary:hover {
  background-color: #6d28d9;
}

.btn-action-secondary {
  padding: 12px 20px;
  background-color: #f3f4f6;
  color: #374151;
  border: 1px solid #d1d5db;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  min-height: 44px;
}

.btn-action-secondary:hover {
  background-color: #e5e7eb;
}

.content-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 36px;
  align-items: start;
}

@media (max-width: 768px) {
  .content-grid {
    grid-template-columns: 1fr;
    gap: 24px;
  }
}

.kolom-kanan {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.paket-header {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.kategori-pill {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  background-color: #ede9fe;
  color: #6d28d9;
  font-size: 12px;
  font-weight: 600;
  padding: 4px 12px;
  border-radius: 9999px;
  width: fit-content;
}

.badge-fase {
  font-size: 11px;
  opacity: 0.8;
}

.paket-title {
  margin: 0;
  font-size: 26px;
  font-weight: 800;
  color: #111827;
  line-height: 1.3;
}

.harga-mulai-section {
  display: flex;
  align-items: baseline;
  gap: 8px;
  margin-top: 4px;
}

.label-mulai {
  font-size: 14px;
  color: #6b7280;
  font-weight: 600;
}

.harga-nominal {
  font-size: 24px;
  font-weight: 800;
  color: #7c3aed;
}

.ringkasan-kotak-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

.kotak-info {
  background-color: #f9fafb;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  padding: 14px;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.kotak-label {
  font-size: 12px;
  color: #6b7280;
}

.kotak-nilai {
  font-size: 16px;
  color: #111827;
}

.kotak-sub {
  font-size: 11px;
  color: #9ca3af;
}

.syarat-ketentuan-box {
  background-color: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  padding: 16px;
}

.section-heading {
  margin: 0 0 8px 0;
  font-size: 14px;
  font-weight: 700;
  color: #374151;
}

.syarat-list {
  margin: 0;
  padding-left: 18px;
  font-size: 13px;
  color: #4b5563;
  line-height: 1.5;
}

.penyedia-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px;
  background-color: #f9fafb;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.penyedia-avatar {
  width: 44px;
  height: 44px;
  border-radius: 50%;
  background-color: #e5e7eb;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  flex-shrink: 0;
}

.penyedia-info {
  display: flex;
  flex-direction: column;
  flex: 1;
}

.penyedia-label {
  font-size: 11px;
  color: #6b7280;
}

.penyedia-nama {
  font-size: 14px;
  color: #111827;
}

.penyedia-lokasi {
  font-size: 12px;
  color: #6b7280;
}

.btn-profil-disabled {
  background: transparent;
  border: none;
  color: #9ca3af;
  font-size: 13px;
  font-weight: 600;
  cursor: not-allowed;
  padding: 8px 12px;
  min-height: 44px;
}

.section-rincian {
  width: 100%;
}

.transaksi-actions {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-top: 8px;
}

.btn-pesan-disabled {
  width: 100%;
  padding: 14px;
  background-color: #faf5ff;
  color: #7c3aed;
  border: 2px dashed #c4b5fd;
  border-radius: 8px;
  font-size: 15px;
  font-weight: 800;
  cursor: not-allowed;
  min-height: 48px;
}

.btn-pesan-aktif {
  width: 100%;
  padding: 14px;
  background-color: #7c3aed;
  color: #ffffff;
  border: none;
  border-radius: 8px;
  font-size: 15px;
  font-weight: 800;
  cursor: pointer;
  min-height: 48px;
  transition: background-color 0.15s ease;
}

.btn-pesan-aktif:hover {
  background-color: #6d28d9;
}

.btn-lihat-pesanan {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  padding: 12px;
  background-color: #f3f4f6;
  color: #374151;
  border: 1px solid #d1d5db;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 600;
  text-decoration: none;
  box-sizing: border-box;
}

.btn-lihat-pesanan:hover {
  background-color: #e5e7eb;
}

.modal-backdrop {
  position: fixed;
  inset: 0;
  background-color: rgba(17, 24, 39, 0.55);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 16px;
  z-index: 50;
}

.modal-card {
  width: 100%;
  max-width: 480px;
  background-color: #ffffff;
  border-radius: 12px;
  box-shadow: 0 20px 25px -5px rgba(0, 0, 0, 0.15);
  overflow: hidden;
}

.modal-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 20px;
  border-bottom: 1px solid #e5e7eb;
}

.modal-header h2 {
  margin: 0;
  font-size: 18px;
  font-weight: 700;
  color: #111827;
}

.btn-close-modal {
  background: transparent;
  border: none;
  font-size: 18px;
  color: #6b7280;
  cursor: pointer;
}

.modal-body {
  padding: 20px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.ringkasan-order-box {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 14px;
  background-color: #f5f3ff;
  border: 1px solid #ddd6fe;
  border-radius: 8px;
  font-size: 14px;
}

.ringkasan-order-box strong {
  color: #6d28d9;
  font-size: 16px;
}

.form-label {
  font-size: 13px;
  font-weight: 700;
  color: #374151;
}

.optional-text {
  font-weight: 400;
  color: #6b7280;
}

.form-textarea {
  width: 100%;
  padding: 10px 12px;
  border: 1px solid #d1d5db;
  border-radius: 8px;
  font-family: inherit;
  font-size: 14px;
  resize: vertical;
  box-sizing: border-box;
}

.form-textarea:focus {
  outline: none;
  border-color: #7c3aed;
}

.alert-error {
  margin: 0;
  padding: 10px 12px;
  background-color: #fef2f2;
  border: 1px solid #fecaca;
  border-radius: 8px;
  color: #b91c1c;
  font-size: 13px;
}

.modal-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  padding: 14px 20px;
  background-color: #f9fafb;
  border-top: 1px solid #e5e7eb;
}
</style>