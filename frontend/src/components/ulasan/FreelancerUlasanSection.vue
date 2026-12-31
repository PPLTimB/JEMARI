<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getAuthToken, projectReviewService } from '../../services/projectReviewService'
import {
  MAX_RATING,
  formatAverageRating,
  formatReviewDate,
} from './ulasanValidation'
import StarRating from './StarRating.vue'

const props = defineProps({
  freelancerProfileId: {
    type: [String, Number],
    required: true,
  },
})

const router = useRouter()

const isLoading = ref(true)
const loadError = ref('')
const loadErrorStatus = ref(0)
const summaryData = ref({
  freelancerProfileId: props.freelancerProfileId,
  averageRating: 0,
  totalReviews: 0,
  reviews: [],
})

const reviews = computed(() =>
  Array.isArray(summaryData.value?.reviews) ? summaryData.value.reviews : []
)
const totalReviews = computed(() => Number(summaryData.value?.totalReviews || 0))
const formattedAverage = computed(() => formatAverageRating(summaryData.value?.averageRating))
const isEmpty = computed(() => totalReviews.value === 0)

async function loadFreelancerReviews() {
  const token = getAuthToken()
  if (!token) {
    loadError.value = 'Anda belum masuk. Silakan login terlebih dahulu untuk melihat ulasan freelancer.'
    loadErrorStatus.value = 401
    isLoading.value = false
    return
  }

  isLoading.value = true
  loadError.value = ''
  loadErrorStatus.value = 0

  try {
    const data = await projectReviewService.getReviewsByFreelancer(props.freelancerProfileId)
    summaryData.value = {
      freelancerProfileId: data?.freelancerProfileId ?? props.freelancerProfileId,
      averageRating: Number(data?.averageRating ?? 0),
      totalReviews: Number(data?.totalReviews ?? 0),
      reviews: Array.isArray(data?.reviews) ? data.reviews : [],
    }
  } catch (err) {
    loadErrorStatus.value = err.status || 0
    loadError.value = err.message || 'Gagal memuat daftar ulasan freelancer.'
  } finally {
    isLoading.value = false
  }
}

function goToLogin() {
  router.push({
    path: '/login',
    query: { redirect: `/freelancer/${props.freelancerProfileId}/ulasan` },
  })
}

watch(
  () => props.freelancerProfileId,
  () => {
    loadFreelancerReviews()
  }
)

onMounted(() => {
  loadFreelancerReviews()
})
</script>

<template>
  <div class="freelancer-ulasan-section" data-testid="freelancer-ulasan-section">
    <!-- Loading State -->
    <div v-if="isLoading" class="state-box" data-testid="loading-state" role="status">
      <div class="spinner" aria-hidden="true"></div>
      <p>Memuat ulasan freelancer...</p>
    </div>

    <!-- Error Load State -->
    <div
      v-else-if="loadError"
      class="state-box state-error alert-error"
      data-testid="alert-error"
      role="alert"
    >
      <h2 class="state-title">Tidak Dapat Memuat Ulasan</h2>
      <p class="state-message">{{ loadError }}</p>
      <div class="state-actions">
        <button
          v-if="loadErrorStatus === 401"
          type="button"
          class="btn-primary"
          data-testid="btn-masuk"
          @click="goToLogin"
        >
          Masuk Sekarang
        </button>
        <button
          type="button"
          class="btn-retry"
          data-testid="btn-coba-lagi"
          @click="loadFreelancerReviews"
        >
          Coba lagi
        </button>
      </div>
    </div>

    <!-- Loaded Content -->
    <template v-else>
      <section class="panel-card ringkasan-rating" data-testid="ringkasan-rating">
        <div class="summary-main">
          <span class="big-rating" data-testid="average-rating">{{ formattedAverage }}</span>
          <div class="summary-meta">
            <div class="summary-stars-row">
              <StarRating :model-value="Number(summaryData.averageRating || 0)" readonly size="md" />
              <span v-if="isEmpty" class="badge-baru" data-testid="badge-baru">Baru</span>
            </div>
            <span class="total-reviews" data-testid="total-reviews">
              {{ totalReviews }} ulasan
            </span>
          </div>
        </div>
      </section>

      <section class="panel-card">
        <div class="list-header">
          <h2 class="section-title">Daftar Ulasan</h2>
          <span class="count-pill">{{ totalReviews }}</span>
        </div>

        <div v-if="isEmpty" class="empty-box" data-testid="empty-box">
          Belum ada ulasan
        </div>

        <div v-else class="ulasan-list" data-testid="ulasan-list">
          <article
            v-for="item in reviews"
            :key="item.id"
            class="ulasan-item"
            data-testid="ulasan-item"
          >
            <div class="item-header">
              <div class="item-rating">
                <StarRating :model-value="item.rating" readonly size="sm" />
                <span class="rating-score">{{ item.rating }} / {{ MAX_RATING }}</span>
              </div>
              <span class="item-date">{{ formatReviewDate(item.createdAt) }}</span>
            </div>

            <p class="item-comment">{{ item.comment }}</p>
          </article>
        </div>
      </section>
    </template>
  </div>
</template>

<style scoped>
.freelancer-ulasan-section {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.panel-card {
  background-color: #ffffff;
  border: 1px solid #E2E8F0;
  border-radius: 12px;
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.summary-main {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 16px;
}

.big-rating {
  font-size: 36px;
  font-weight: 800;
  color: #0f172a;
  line-height: 1;
}

.summary-meta {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.summary-stars-row {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.badge-baru {
  font-size: 12px;
  font-weight: 700;
  padding: 3px 10px;
  border-radius: 9999px;
  background-color: #dbeafe;
  color: #1d4ed8;
  border: 1px solid #bfdbfe;
}

.total-reviews {
  font-size: 13.5px;
  color: #4b5563;
  font-weight: 500;
}

.list-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.section-title {
  margin: 0;
  font-size: 16px;
  font-weight: 700;
  color: #0f172a;
}

.count-pill {
  font-size: 12px;
  font-weight: 700;
  padding: 3px 10px;
  border-radius: 9999px;
  background-color: #f3f4f6;
  color: #334155;
}

.empty-box {
  padding: 24px 12px;
  text-align: center;
  font-size: 14px;
  color: #475569;
  background-color: #f9fafb;
  border: 1px dashed #E2E8F0;
  border-radius: 10px;
}

.ulasan-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.ulasan-item {
  border: 1px solid #E2E8F0;
  border-radius: 10px;
  padding: 14px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  background-color: #ffffff;
}

.item-header {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.item-rating {
  display: flex;
  align-items: center;
  gap: 8px;
}

.rating-score {
  font-size: 13px;
  font-weight: 700;
  color: #92400e;
}

.item-date {
  font-size: 12.5px;
  color: #475569;
}

.item-comment {
  margin: 0;
  font-size: 14.5px;
  line-height: 1.55;
  color: #0F172A;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}

.state-box {
  background-color: #ffffff;
  border: 1px solid #E2E8F0;
  border-radius: 12px;
  padding: 28px 18px;
  text-align: center;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
  color: #4b5563;
}

.state-error {
  border-color: #fecaca;
  background-color: #fef2f2;
}

.state-title {
  margin: 0;
  font-size: 16px;
  font-weight: 700;
  color: #991b1b;
}

.state-message {
  margin: 0;
  font-size: 14px;
  color: #7f1d1d;
  line-height: 1.5;
}

.state-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 6px;
  width: 100%;
  justify-content: center;
}

.btn-primary,
.btn-retry {
  min-height: 44px;
  padding: 10px 18px;
  border-radius: 10px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
}

.btn-primary {
  background-color: #2563eb;
  color: #ffffff;
  border: none;
}

.btn-retry {
  background-color: #ffffff;
  color: #1d4ed8;
  border: 1px solid #93c5fd;
}

.spinner {
  width: 28px;
  height: 28px;
  border: 3px solid #dbeafe;
  border-top-color: #2563eb;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

@media (min-width: 640px) {
  .panel-card {
    padding: 20px;
  }
}
</style>
