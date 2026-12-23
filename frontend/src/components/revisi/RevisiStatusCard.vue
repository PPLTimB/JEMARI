<script setup>
import { computed } from 'vue'
import { resolveCannotRequestMessage } from './revisiValidation'

const props = defineProps({
  statusData: {
    type: Object,
    default: null,
  },
})

const canRequest = computed(() => Boolean(props.statusData?.canRequest))

const remainingQuota = computed(() => {
  const val = props.statusData?.remainingQuota
  return typeof val === 'number' && !Number.isNaN(val) ? val : 0
})

const cannotRequestMessage = computed(() => resolveCannotRequestMessage(props.statusData))
</script>

<template>
  <section class="status-card" :class="canRequest ? 'is-available' : 'is-blocked'">
    <div class="status-top">
      <div class="quota-block">
        <span class="quota-label">Sisa Kuota Revisi</span>
        <strong class="quota-value">{{ remainingQuota }} kali</strong>
      </div>

      <span class="availability-pill" :class="canRequest ? 'pill-ready' : 'pill-disabled'">
        {{ canRequest ? 'Bisa Ajukan Revisi' : 'Revisi Tidak Tersedia' }}
      </span>
    </div>

    <p v-if="!canRequest && cannotRequestMessage" class="blocked-reason" role="status">
      {{ cannotRequestMessage }}
    </p>

    <p class="helper-note">
      Setiap pengajuan revisi akan mengurangi kuota satu kali, dan freelancer akan diberi tahu untuk memperbaiki hasil kerja.
    </p>
  </section>
</template>

<style scoped>
.status-card {
  border-radius: 12px;
  padding: 16px;
  border: 1px solid #E2E8F0;
  background-color: #ffffff;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.status-card.is-available {
  border-color: #bfdbfe;
  background-color: #eff6ff;
}

.status-card.is-blocked {
  border-color: #fde68a;
  background-color: #fffbeb;
}

.status-top {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.quota-block {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.quota-label {
  font-size: 12px;
  font-weight: 600;
  color: #4b5563;
}

.quota-value {
  font-size: 20px;
  font-weight: 800;
  color: #0f172a;
}

.availability-pill {
  font-size: 12px;
  font-weight: 700;
  padding: 6px 12px;
  border-radius: 9999px;
}

.pill-ready {
  background-color: #ecfdf5;
  color: #047857;
  border: 1px solid #a7f3d0;
}

.pill-disabled {
  background-color: #fef3c7;
  color: #b45309;
  border: 1px solid #fcd34d;
}

.blocked-reason {
  margin: 0;
  font-size: 14px;
  font-weight: 600;
  color: #92400e;
  line-height: 1.45;
}

.helper-note {
  margin: 0;
  font-size: 13px;
  color: #4b5563;
  line-height: 1.45;
}
</style>
