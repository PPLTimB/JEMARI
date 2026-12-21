export const MIN_RATING = 1
export const MAX_RATING = 5

// ASUMSI SEMENTARA: batas panjang ulasan 1000 karakter (menunggu konfirmasi PM).
export const MAX_REVIEW_COMMENT_LENGTH = 1000

/**
 * Memvalidasi pilihan rating bintang (1 sampai 5).
 *
 * @param {number|string|null|undefined} rawRating
 * @returns {{ valid: boolean, value: number|null, message: string }}
 */
export function validateRating(rawRating) {
  const num = Number(rawRating)
  if (
    rawRating === null ||
    rawRating === undefined ||
    rawRating === '' ||
    !Number.isInteger(num) ||
    num < MIN_RATING ||
    num > MAX_RATING
  ) {
    return {
      valid: false,
      value: null,
      message: 'Bintang harus dipilih',
    }
  }

  return {
    valid: true,
    value: num,
    message: '',
  }
}

/**
 * Memvalidasi teks ulasan di sisi klien sebelum dikirim ke backend.
 *
 * @param {string|null|undefined} rawComment
 * @returns {{ valid: boolean, normalized: string, message: string }}
 */
export function validateComment(rawComment) {
  const normalized = typeof rawComment === 'string' ? rawComment.trim() : ''

  if (!normalized) {
    return {
      valid: false,
      normalized: '',
      message: 'Ulasan harus diisi',
    }
  }

  if (normalized.length > MAX_REVIEW_COMMENT_LENGTH) {
    return {
      valid: false,
      normalized,
      message: `Ulasan maksimal ${MAX_REVIEW_COMMENT_LENGTH} karakter`,
    }
  }

  return {
    valid: true,
    normalized,
    message: '',
  }
}

/**
 * Memvalidasi input rating dan ulasan sekaligus.
 *
 * @param {{ rating?: number|null, comment?: string }} payload
 * @returns {{ valid: boolean, rating: number|null, comment: string, errors: Record<string, string> }}
 */
export function validateReviewForm(payload) {
  const ratingCheck = validateRating(payload?.rating)
  const commentCheck = validateComment(payload?.comment)

  const errors = {}
  if (!ratingCheck.valid) {
    errors.rating = ratingCheck.message
  }
  if (!commentCheck.valid) {
    errors.comment = commentCheck.message
  }

  return {
    valid: ratingCheck.valid && commentCheck.valid,
    rating: ratingCheck.value,
    comment: commentCheck.normalized,
    errors,
  }
}

/**
 * Mengubah array ErrorDetail dari backend ([{ field, message }]) menjadi map per field.
 *
 * @param {Array<{ field?: string, message?: string }>} errors
 * @returns {Record<string, string>}
 */
export function mapBackendFieldErrors(errors) {
  if (!Array.isArray(errors)) return {}

  return errors.reduce((acc, item) => {
    if (item?.field && item?.message && !acc[item.field]) {
      acc[item.field] = item.message
    }
    return acc
  }, {})
}

/**
 * Memformat tanggal ulasan dalam format lokal Indonesia.
 *
 * @param {string|null|undefined} value
 * @returns {string}
 */
export function formatReviewDate(value) {
  if (!value) return '-'
  const parsed = new Date(value)
  if (Number.isNaN(parsed.getTime())) return String(value)

  return parsed.toLocaleString('id-ID', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  })
}

/**
 * Memformat rata-rata rating satu desimal (mis. 4.5).
 *
 * @param {number|null|undefined} value
 * @returns {string}
 */
export function formatAverageRating(value) {
  const num = Number(value)
  if (!Number.isFinite(num) || num < 0) return '0.0'
  return num.toFixed(1)
}
