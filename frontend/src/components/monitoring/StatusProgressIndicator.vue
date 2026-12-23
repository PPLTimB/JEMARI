<template>
  <div class="progress-indicator">
    <!-- Status terminal non-selesai: Ditutup atau Dibatalkan -->
    <div
      v-if="progressStep === null || progressStep === undefined"
      :class="['terminal-pill', monitoringStatus === 'DIBATALKAN' ? 'terminal-cancelled' : 'terminal-closed']"
    >
      <span class="terminal-dot" aria-hidden="true"></span>
      <span>{{ monitoringLabel }}</span>
    </div>

    <!-- Alur standar: Dibuka -> Diproses -> Selesai -->
    <div v-else class="stepper-wrap">
      <div v-if="progressStep === 0" class="awaiting-payment-note">
        <span class="awaiting-dot" aria-hidden="true"></span>
        <span>Menunggu Pembayaran</span>
      </div>

      <div class="stepper-track" role="list" aria-label="Tahapan progres">
        <div
          class="step-item"
          :class="{
            'step-active': progressStep === 1,
            'step-done': progressStep > 1
          }"
          role="listitem"
        >
          <span class="step-circle">
            <span v-if="progressStep > 1" aria-hidden="true">&#10003;</span>
            <span v-else>1</span>
          </span>
          <span class="step-text">Dibuka</span>
        </div>

        <div class="step-connector" :class="{ 'connector-done': progressStep >= 2 }"></div>

        <div
          class="step-item"
          :class="{
            'step-active': progressStep === 2,
            'step-done': progressStep > 2
          }"
          role="listitem"
        >
          <span class="step-circle">
            <span v-if="progressStep > 2" aria-hidden="true">&#10003;</span>
            <span v-else>2</span>
          </span>
          <span class="step-text">Diproses</span>
        </div>

        <div class="step-connector" :class="{ 'connector-done': progressStep >= 3 }"></div>

        <div
          class="step-item"
          :class="{
            'step-done': progressStep === 3
          }"
          role="listitem"
        >
          <span class="step-circle">
            <span v-if="progressStep === 3" aria-hidden="true">&#10003;</span>
            <span v-else>3</span>
          </span>
          <span class="step-text">Selesai</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
defineProps({
  monitoringStatus: {
    type: String,
    default: '',
  },
  monitoringLabel: {
    type: String,
    default: '',
  },
  progressStep: {
    type: Number,
    default: null,
  },
})
</script>

<style scoped>
.progress-indicator {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.terminal-pill {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 5px 10px;
  border-radius: 9999px;
  font-size: 12px;
  font-weight: 600;
  width: fit-content;
}

.terminal-closed {
  background-color: #f3f4f6;
  color: #4b5563;
  border: 1px solid #E2E8F0;
}

.terminal-cancelled {
  background-color: #fef2f2;
  color: #b91c1c;
  border: 1px solid #fecaca;
}

.terminal-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background-color: currentColor;
}

.stepper-wrap {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.awaiting-payment-note {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 11.5px;
  font-weight: 600;
  color: #b45309;
  background-color: #fffbeb;
  border: 1px solid #fde68a;
  padding: 2px 8px;
  border-radius: 9999px;
  width: fit-content;
}

.awaiting-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background-color: #d97706;
}

.stepper-track {
  display: flex;
  align-items: center;
  gap: 4px;
}

.step-item {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  color: #9ca3af;
  font-size: 11.5px;
  font-weight: 500;
}

.step-circle {
  width: 18px;
  height: 18px;
  border-radius: 50%;
  border: 1.5px solid #E2E8F0;
  background-color: #ffffff;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 10px;
  font-weight: 700;
  flex-shrink: 0;
}

.step-item.step-active {
  color: #065f46;
  font-weight: 700;
}

.step-item.step-active .step-circle {
  border-color: #0d7a4e;
  background-color: #ecfdf5;
  color: #065f46;
}

.step-item.step-done {
  color: #047857;
  font-weight: 600;
}

.step-item.step-done .step-circle {
  border-color: #0d7a4e;
  background-color: #0d7a4e;
  color: #ffffff;
}

.step-connector {
  width: 14px;
  height: 2px;
  background-color: #E2E8F0;
  border-radius: 2px;
  flex-shrink: 0;
}

.step-connector.connector-done {
  background-color: #0d7a4e;
}
</style>
