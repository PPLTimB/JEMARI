<script setup>
import { ref, computed } from 'vue'
import { MIN_RATING, MAX_RATING } from './ulasanValidation'

const props = defineProps({
  modelValue: {
    type: Number,
    default: null,
  },
  readonly: {
    type: Boolean,
    default: false,
  },
  disabled: {
    type: Boolean,
    default: false,
  },
  maxStars: {
    type: Number,
    default: MAX_RATING,
  },
  size: {
    type: String,
    default: 'md',
    validator: (val) => ['sm', 'md', 'lg'].includes(val),
  },
})

const emit = defineEmits(['update:modelValue'])

const hoveredStar = ref(0)
const starButtons = ref([])

const stars = computed(() =>
  Array.from({ length: props.maxStars }, (_, index) => index + MIN_RATING)
)

const activeValue = computed(() => {
  if (!props.readonly && !props.disabled && hoveredStar.value > 0) {
    return hoveredStar.value
  }
  const num = Number(props.modelValue)
  return Number.isFinite(num) && num > 0 ? num : 0
})

const readonlyAriaLabel = computed(
  () => `Rating ${Number(props.modelValue || 0).toFixed(1)} dari ${props.maxStars} bintang`
)

function isStarFilled(star) {
  return activeValue.value >= star - 0.25
}

function selectStar(star) {
  if (props.readonly || props.disabled) return
  emit('update:modelValue', star)
}

function focusStar(star) {
  const target = starButtons.value[star - MIN_RATING]
  if (target && typeof target.focus === 'function') {
    target.focus()
  }
}

function handleKeydown(event, currentStar) {
  if (props.readonly || props.disabled) return

  let nextStar = null
  if (event.key === 'ArrowRight' || event.key === 'ArrowUp') {
    nextStar = currentStar >= props.maxStars ? MIN_RATING : currentStar + 1
  } else if (event.key === 'ArrowLeft' || event.key === 'ArrowDown') {
    nextStar = currentStar <= MIN_RATING ? props.maxStars : currentStar - 1
  } else if (event.key === 'Home') {
    nextStar = MIN_RATING
  } else if (event.key === 'End') {
    nextStar = props.maxStars
  } else if (/^[1-9]$/.test(event.key)) {
    const parsed = Number(event.key)
    if (parsed >= MIN_RATING && parsed <= props.maxStars) {
      nextStar = parsed
    }
  }

  if (nextStar !== null) {
    event.preventDefault()
    selectStar(nextStar)
    focusStar(nextStar)
  }
}
</script>

<template>
  <div
    v-if="!readonly"
    class="star-rating"
    :class="[`size-${size}`, { 'is-disabled': disabled }]"
    data-testid="star-rating"
    role="radiogroup"
    aria-label="Pilih rating bintang"
    @mouseleave="hoveredStar = 0"
  >
    <button
      v-for="(star, idx) in stars"
      :key="star"
      :ref="(el) => { if (el) starButtons[idx] = el }"
      type="button"
      class="star-btn"
      :class="{ 'is-filled': isStarFilled(star), 'is-selected': Number(modelValue) === star }"
      :data-testid="`star-btn-${star}`"
      :aria-label="`${star} bintang`"
      :aria-checked="Number(modelValue) === star"
      role="radio"
      :disabled="disabled"
      @mouseenter="!disabled && (hoveredStar = star)"
      @click="selectStar(star)"
      @keydown="handleKeydown($event, star)"
    >
      <svg class="star-icon" viewBox="0 0 24 24" aria-hidden="true">
        <path
          d="M12 2.25l2.95 6.08 6.7.95-4.86 4.71 1.16 6.67L12 17.5l-5.95 3.16 1.16-6.67-4.86-4.71 6.7-.95L12 2.25z"
        />
      </svg>
    </button>
  </div>

  <div
    v-else
    class="star-rating is-readonly"
    :class="`size-${size}`"
    data-testid="star-rating"
    role="img"
    :aria-label="readonlyAriaLabel"
  >
    <span
      v-for="star in stars"
      :key="star"
      class="star-display"
      :class="{ 'is-filled': isStarFilled(star) }"
      aria-hidden="true"
    >
      <svg class="star-icon" viewBox="0 0 24 24">
        <path
          d="M12 2.25l2.95 6.08 6.7.95-4.86 4.71 1.16 6.67L12 17.5l-5.95 3.16 1.16-6.67-4.86-4.71 6.7-.95L12 2.25z"
        />
      </svg>
    </span>
  </div>
</template>

<style scoped>
.star-rating {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.star-btn {
  background: transparent;
  border: 1px solid transparent;
  border-radius: 8px;
  padding: 4px;
  margin: 0;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  color: #cbd5e1;
  transition: transform 0.12s ease, color 0.12s ease;
}

.star-btn:hover:not(:disabled) {
  transform: scale(1.1);
}

.star-btn:focus-visible {
  outline: none;
  border-color: #2563eb;
  box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.18);
}

.star-btn:disabled {
  cursor: not-allowed;
  opacity: 0.65;
}

.star-display {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  color: #cbd5e1;
}

.star-btn.is-filled,
.star-display.is-filled {
  color: #f59e0b;
}

.star-icon {
  fill: currentColor;
  display: block;
}

.size-sm .star-icon {
  width: 18px;
  height: 18px;
}

.size-md .star-icon {
  width: 28px;
  height: 28px;
}

.size-lg .star-icon {
  width: 34px;
  height: 34px;
}
</style>
