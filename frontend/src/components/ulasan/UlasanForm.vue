<script setup>
import { ref, computed, watch } from 'vue'
import StarRating from './StarRating.vue'
import {
  MAX_RATING,
  MAX_REVIEW_COMMENT_LENGTH,
  validateReviewForm,
} from './ulasanValidation'

const props = defineProps({
  initialRating: {
    type: Number,
    default: null,
  },
  initialComment: {
    type: String,
    default: '',
  },
  submitLabel: {
    type: String,
    default: 'Kirim',
  },
  submittingLabel: {
    type: String,
    default: 'Mengirim...',
  },
  isSubmitting: {
    type: Boolean,
    default: false,
  },
  serverFieldErrors: {
    type: Object,
    default: () => ({}),
  },
  serverGeneralError: {
    type: String,
    default: '',
  },
})

const emit = defineEmits(['submit', 'cancel'])

const ratingInput = ref(props.initialRating)
const commentInput = ref(props.initialComment || '')
const clientErrors = ref({})

watch(
  () => [props.initialRating, props.initialComment],
  ([nextRating, nextComment]) => {
    ratingInput.value = nextRating ?? null
    commentInput.value = nextComment || ''
    clientErrors.value = {}
  }
)

const displayedRatingError = computed(
  () => clientErrors.value.rating || props.serverFieldErrors?.rating || ''
)

const displayedCommentError = computed(
  () => clientErrors.value.comment || props.serverFieldErrors?.comment || ''
)

function handleRatingUpdate(value) {
  ratingInput.value = value
  if (clientErrors.value.rating) {
    const next = { ...clientErrors.value }
    delete next.rating
    clientErrors.value = next
  }
}

function handleCommentInput() {
  if (clientErrors.value.comment) {
    const next = { ...clientErrors.value }
    delete next.comment
    clientErrors.value = next
  }
}

function handleSubmit() {
  const check = validateReviewForm({
    rating: ratingInput.value,
    comment: commentInput.value,
  })

  if (!check.valid) {
    clientErrors.value = check.errors
    return
  }

  clientErrors.value = {}
  emit('submit', {
    rating: check.rating,
    comment: check.comment,
  })
}

function handleCancel() {
  ratingInput.value = props.initialRating ?? null
  commentInput.value = props.initialComment || ''
  clientErrors.value = {}
  emit('cancel')
}
</script>

<template>
  <form class="ulasan-form" @submit.prevent="handleSubmit" novalidate>
    <div class="form-group">
      <span class="form-label">Rating Bintang (1-{{ MAX_RATING }})</span>
      <div class="rating-row">
        <StarRating
          :model-value="ratingInput"
          :disabled="isSubmitting"
          @update:model-value="handleRatingUpdate"
        />
        <span v-if="ratingInput" class="rating-label">{{ ratingInput }} / {{ MAX_RATING }}</span>
      </div>
      <p
        v-if="displayedRatingError"
        class="field-error"
        data-testid="field-error-rating"
        role="alert"
      >
        {{ displayedRatingError }}
      </p>
    </div>

    <div class="form-group">
      <label for="ulasan-comment-input" class="form-label">Ulasan Proyek</label>
      <textarea
        id="ulasan-comment-input"
        v-model="commentInput"
        rows="4"
        :maxlength="MAX_REVIEW_COMMENT_LENGTH"
        class="ulasan-textarea"
        :class="{ 'has-error': Boolean(displayedCommentError) }"
        data-testid="ulasan-textarea"
        placeholder="Bagikan pengalaman Anda bekerja sama dengan freelancer pada proyek ini..."
        :disabled="isSubmitting"
        @input="handleCommentInput"
      />

      <div class="input-meta">
        <span
          v-if="displayedCommentError"
          class="field-error"
          data-testid="field-error-comment"
          role="alert"
        >
          {{ displayedCommentError }}
        </span>
        <span v-else class="field-hint">
          Tulis ulasan yang jujur dan jelas berdasarkan hasil proyek.
        </span>
        <span class="char-counter" data-testid="char-counter">
          {{ commentInput.length }} / {{ MAX_REVIEW_COMMENT_LENGTH }}
        </span>
      </div>
    </div>

    <p
      v-if="serverFieldErrors?.status"
      class="field-error"
      data-testid="field-error-status"
      role="alert"
    >
      {{ serverFieldErrors.status }}
    </p>
    <p
      v-if="serverFieldErrors?.projectId"
      class="field-error"
      data-testid="field-error-project"
      role="alert"
    >
      {{ serverFieldErrors.projectId }}
    </p>

    <p v-if="serverGeneralError" class="alert-error" data-testid="alert-error" role="alert">
      {{ serverGeneralError }}
    </p>

    <div class="form-actions">
      <button
        type="button"
        class="btn-batal-ulasan"
        data-testid="btn-batal-ulasan"
        :disabled="isSubmitting"
        @click="handleCancel"
      >
        Batal
      </button>
      <button
        type="submit"
        class="btn-kirim-ulasan"
        data-testid="btn-kirim-ulasan"
        :disabled="isSubmitting"
      >
        {{ isSubmitting ? submittingLabel : submitLabel }}
      </button>
    </div>
  </form>
</template>

<style scoped>
.ulasan-form {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.form-label {
  font-size: 13.5px;
  font-weight: 600;
  color: #374151;
}

.rating-row {
  display: flex;
  align-items: center;
  gap: 12px;
}

.rating-label {
  font-size: 13.5px;
  font-weight: 700;
  color: #b45309;
  background-color: #fef3c7;
  padding: 3px 9px;
  border-radius: 9999px;
}

.ulasan-textarea {
  width: 100%;
  padding: 12px;
  border: 1px solid #cbd5e1;
  border-radius: 10px;
  font-family: inherit;
  font-size: 14.5px;
  line-height: 1.5;
  color: #0f172a;
  background-color: #ffffff;
  resize: vertical;
}

.ulasan-textarea:focus {
  outline: none;
  border-color: #2563eb;
  box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.12);
}

.ulasan-textarea.has-error {
  border-color: #dc2626;
}

.ulasan-textarea:disabled {
  background-color: #f3f4f6;
  color: #6b7280;
  cursor: not-allowed;
}

.input-meta {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 8px;
  font-size: 12.5px;
}

.field-hint,
.char-counter {
  color: #6b7280;
  flex-shrink: 0;
}

.field-hint {
  flex-shrink: 1;
}

.field-error {
  margin: 0;
  color: #dc2626;
  font-size: 13px;
  font-weight: 600;
}

.alert-error {
  margin: 0;
  padding: 11px 13px;
  border-radius: 8px;
  background-color: #fef2f2;
  border: 1px solid #fecaca;
  color: #b91c1c;
  font-size: 13.5px;
  font-weight: 500;
}

.form-actions {
  display: flex;
  gap: 10px;
  justify-content: flex-end;
  margin-top: 2px;
}

.btn-batal-ulasan,
.btn-kirim-ulasan {
  min-height: 44px;
  padding: 10px 18px;
  border-radius: 10px;
  font-size: 14.5px;
  font-weight: 600;
  cursor: pointer;
}

.btn-batal-ulasan {
  background-color: #f3f4f6;
  color: #374151;
  border: 1px solid #d1d5db;
}

.btn-batal-ulasan:hover:not(:disabled) {
  background-color: #e5e7eb;
}

.btn-kirim-ulasan {
  background-color: #2563eb;
  color: #ffffff;
  border: none;
}

.btn-kirim-ulasan:hover:not(:disabled) {
  background-color: #1d4ed8;
}

button:disabled {
  opacity: 0.65;
  cursor: not-allowed;
}
</style>
