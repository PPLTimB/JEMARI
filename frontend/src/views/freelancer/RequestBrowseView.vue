
<script setup>
import { ref, computed, onMounted } from 'vue';
import { requestService } from '../../services/requestService';

const requests = ref([]);
const isLoading = ref(false);
const errorMessage = ref('');
const searchQuery = ref('');
const selectedCategory = ref('Semua');

const categories = computed(() => [
  'Semua',
  ...new Set(requests.value.map((item) => item.category).filter(Boolean))
]);

const filteredRequests = computed(() => {
  return requests.value.filter((item) => {
    const keyword = searchQuery.value.toLowerCase();

    const matchesSearch =
      (item.title || '').toLowerCase().includes(keyword) ||
      (item.description || '').toLowerCase().includes(keyword) ||
      (item.businessName || '').toLowerCase().includes(keyword);

    const matchesCategory =
      selectedCategory.value === 'Semua' ||
      item.category === selectedCategory.value;

    return matchesSearch && matchesCategory;
  });
});

const formatRupiah = (value) =>
  new Intl.NumberFormat('id-ID', {
    style: 'currency',
    currency: 'IDR',
    maximumFractionDigits: 0
  }).format(value || 0);

const formatDate = (value) => {
  if (!value) return '-';

  return new Date(`${value}T00:00:00`).toLocaleDateString('id-ID', {
    day: 'numeric',
    month: 'long',
    year: 'numeric'
  });
};

const fetchRequests = async () => {
  isLoading.value = true;
  errorMessage.value = '';

  try {
    requests.value = await requestService.getAllOpenRequests();
  } catch (error) {
    errorMessage.value =
      error.message || 'Gagal memuat daftar pekerjaan.';
  } finally {
    isLoading.value = false;
  }
};

onMounted(fetchRequests);
</script>

<template>
  <div class="jemari-page">
    <section class="workspace-banner">
      <div class="container">
        <div class="role-pill">💼 Workspace Freelancer</div>
        <h1>Temukan Pekerjaan</h1>
        <p class="banner-desc">
          Temukan peluang proyek dari UMKM dan ajukan penawaran terbaikmu.
        </p>
      </div>
    </section>

    <main class="container content-section">
      <div class="search-panel">
        <input
          v-model="searchQuery"
          type="text"
          placeholder="Cari pekerjaan, deskripsi, atau nama UMKM..."
        />

        <select v-model="selectedCategory">
          <option v-for="category in categories" :key="category" :value="category">
            {{ category }}
          </option>
        </select>
      </div>

      <div class="section-heading">
        <div>
          <h2>Pekerjaan Tersedia</h2>
          <p>{{ filteredRequests.length }} pekerjaan ditemukan</p>
        </div>
      </div>

      <div v-if="isLoading" class="state-message">
        Memuat daftar pekerjaan...
      </div>

      <div v-else-if="errorMessage" class="error-message">
        {{ errorMessage }}
        <button @click="fetchRequests">Coba Lagi</button>
      </div>

      <div v-else-if="filteredRequests.length === 0" class="state-message">
        Belum ada pekerjaan yang sesuai dengan pencarianmu.
      </div>

      <div v-else class="request-grid">
        <article
          v-for="item in filteredRequests"
          :key="item.id"
          class="request-card"
        >
          <div class="card-top">
            <span class="category-label">{{ item.category }}</span>
            <span class="status-label">● Terbuka</span>
          </div>

          <h3>{{ item.title }}</h3>

          <p class="business-name">
            {{ item.businessName || 'UMKM JEMARI' }}
          </p>

          <p class="request-description">
            {{ item.description }}
          </p>

          <div class="request-info">
            <div>
              <span>Anggaran</span>
              <strong>{{ formatRupiah(item.budget) }}</strong>
            </div>

            <div>
              <span>Deadline</span>
              <strong>{{ formatDate(item.deadline) }}</strong>
            </div>
          </div>

          <router-link
          :to="`/freelancer/requests/${item.id}/apply`"
          class="btn-amber apply-button"
        >
          Lihat Detail &amp; Lamar
        </router-link>
        </article>
      </div>
    </main>
  </div>
</template>


<style scoped>
.jemari-page {
  min-height: 100vh;
  background: #f5f7f6;
}

/* Banner utama */
.workspace-banner {
  background: linear-gradient(115deg, #075b43 0%, #087653 55%, #0b9665 100%);
  color: white;
  padding: 72px 0 82px;
  position: relative;
  overflow: hidden;
}

.workspace-banner::after {
  content: '';
  position: absolute;
  width: 340px;
  height: 340px;
  border: 42px solid rgba(255, 255, 255, 0.07);
  border-radius: 50%;
  right: 10%;
  top: -170px;
}

.workspace-banner .container {
  max-width: 1240px;
  margin: 0 auto;
  padding: 0 24px;
  position: relative;
  z-index: 1;
}

.role-pill {
  display: inline-flex;
  padding: 9px 17px;
  border-radius: 30px;
  background: rgba(255, 255, 255, 0.16);
  color: white;
  font-size: 13px;
  font-weight: 700;
  margin-bottom: 22px;
}

.workspace-banner h1 {
  font-size: clamp(32px, 4vw, 48px);
  font-weight: 800;
  letter-spacing: -1px;
  margin: 0 0 14px;
  color: white;
}

.banner-desc {
  color: rgba(255, 255, 255, 0.88);
  font-size: 17px;
  line-height: 1.7;
  margin: 0;
}

/* Area konten */
.content-section {
  max-width: 1240px;
  margin: 0 auto;
  padding: 42px 24px 80px;
}

.search-panel {
  display: flex;
  gap: 14px;
  padding: 16px;
  background: white;
  border: 1px solid #e8eeeb;
  border-radius: 18px;
  margin-bottom: 48px;
  box-shadow: 0 8px 25px rgba(15, 70, 50, 0.06);
}

.search-panel input,
.search-panel select {
  padding: 15px 17px;
  border: 1px solid #e1e8e4;
  border-radius: 11px;
  font-size: 14px;
  background: #fff;
  color: #25352d;
  outline: none;
}

.search-panel input {
  flex: 1;
  min-width: 0;
}

.search-panel input:focus,
.search-panel select:focus {
  border-color: #0b9665;
  box-shadow: 0 0 0 3px rgba(11, 150, 101, 0.1);
}

/* Judul bagian */
.section-heading {
  margin-bottom: 22px;
}

.section-heading h2 {
  margin: 0 0 7px;
  color: #172b22;
  font-size: 25px;
  font-weight: 800;
}

.section-heading p,
.business-name {
  color: #78847e;
  font-size: 14px;
}

/* Kartu pekerjaan */
.request-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(290px, 1fr));
  gap: 24px;
}

.request-card {
  display: flex;
  flex-direction: column;
  padding: 25px;
  background: white;
  border: 1px solid #e8eeeb;
  border-radius: 17px;
  box-shadow: 0 5px 20px rgba(20, 60, 40, 0.045);
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.request-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 12px 28px rgba(20, 90, 60, 0.1);
}

.card-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  margin-bottom: 20px;
  font-size: 12px;
}

.category-label {
  color: #087653;
  background: #e8f5ef;
  padding: 7px 12px;
  border-radius: 20px;
  font-weight: 700;
}

.status-label {
  color: #087653;
  font-weight: 600;
}

.request-card h3 {
  color: #172b22;
  font-size: 19px;
  line-height: 1.4;
  margin: 0 0 12px;
}

.business-name {
  margin: 0 0 15px;
}

.request-description {
  color: #66736c;
  font-size: 14px;
  line-height: 1.7;
  flex: 1;
}

.request-info {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  padding: 18px 0;
  margin-top: 12px;
  border-top: 1px solid #edf1ee;
}

.request-info div {
  display: flex;
  flex-direction: column;
  gap: 7px;
}

.request-info span {
  color: #89948e;
  font-size: 12px;
}

.request-info strong {
  color: #087653;
  font-size: 14px;
}

/* Tombol Lamar */
.apply-button {
  display: block;
  padding: 13px 16px;
  text-align: center;
  text-decoration: none;
  border-radius: 10px;
  background: #087653;
  color: white;
  font-weight: 700;
  transition: background 0.2s ease;
}

.apply-button:hover {
  background: #075b43;
}

/* Kondisi loading dan error */
.state-message,
.error-message {
  padding: 40px 24px;
  text-align: center;
  background: white;
  border: 1px solid #e8eeeb;
  border-radius: 15px;
  color: #66736c;
}

.error-message {
  color: #c0392b;
}

.error-message button {
  margin-left: 10px;
  padding: 9px 15px;
  border: 0;
  border-radius: 8px;
  background: #087653;
  color: white;
  cursor: pointer;
}

@media (max-width: 650px) {
  .workspace-banner {
    padding: 50px 0 60px;
  }

  .content-section {
    padding: 28px 16px 55px;
  }

  .search-panel {
    flex-direction: column;
    margin-bottom: 32px;
  }

  .request-grid {
    grid-template-columns: 1fr;
  }
}
</style>
