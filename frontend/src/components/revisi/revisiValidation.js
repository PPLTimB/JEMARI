export const MAX_REVISION_NOTES_LENGTH = 1000

/**
 * Memvalidasi catatan perbaikan revisi di sisi klien sebelum dikirim ke backend.
 *
 * @param {string|null|undefined} rawNotes
 * @returns {{ valid: boolean, normalized: string, message: string }}
 */
export function validateRevisionNotes(rawNotes) {
  const normalized = typeof rawNotes === 'string' ? rawNotes.trim() : ''

  if (!normalized) {
    return {
      valid: false,
      normalized: '',
      message: 'Catatan revisi wajib diisi',
    }
  }

  if (normalized.length > MAX_REVISION_NOTES_LENGTH) {
    return {
      valid: false,
      normalized,
      message: `Catatan revisi maksimal ${MAX_REVISION_NOTES_LENGTH} karakter`,
    }
  }

  return {
    valid: true,
    normalized,
    message: '',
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
 * Menerjemahkan status teknis revisi ke label Bahasa Indonesia yang lugas.
 *
 * @param {string|null|undefined} status
 * @returns {string}
 */
export function formatRevisionStatusLabel(status) {
  if (status === 'SUBMITTED') return 'Diajukan'
  if (status === 'WITHDRAWN') return 'Ditarik'
  return status || '-'
}

/**
 * Menyusun pesan alasan nonaktifnya pengajuan revisi yang ramah bagi UMKM sesuai UC-14.
 *
 * @param {{ canRequest?: boolean, remainingQuota?: number, orderStatus?: string, reason?: string|null }|null} statusData
 * @returns {string}
 */
export function resolveCannotRequestMessage(statusData) {
  if (!statusData || statusData.canRequest) return ''

  const reasonLower = (statusData.reason || '').toLowerCase()
  const orderStatusLower = (statusData.orderStatus || '').toLowerCase()

  if (
    statusData.remainingQuota <= 0 &&
    (orderStatusLower.includes('menunggu') ||
      orderStatusLower.includes('waiting') ||
      orderStatusLower.includes('pending') ||
      reasonLower.includes('kuota'))
  ) {
    return 'Kuota revisi habis. Anda hanya dapat menyetujui hasil.'
  }

  if (
    reasonLower.includes('belum dikirim') ||
    reasonLower.includes('menunggu persetujuan') ||
    orderStatusLower.includes('dikerjakan') ||
    orderStatusLower.includes('progress')
  ) {
    return 'Hasil belum dikirim oleh freelancer.'
  }

  return statusData.reason || 'Pengajuan revisi belum tersedia untuk pesanan ini.'
}
