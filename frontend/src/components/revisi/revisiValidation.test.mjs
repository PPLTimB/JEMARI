import assert from 'node:assert'
import {
  MAX_REVISION_NOTES_LENGTH,
  formatRevisionStatusLabel,
  mapBackendFieldErrors,
  resolveCannotRequestMessage,
  validateRevisionNotes,
} from './revisiValidation.js'

// 1. Validasi catatan kosong / spasi ditolak dengan pesan tepat
const emptyRes = validateRevisionNotes('')
assert.strictEqual(emptyRes.valid, false)
assert.strictEqual(emptyRes.message, 'Catatan revisi wajib diisi')

const whitespaceRes = validateRevisionNotes('   \n\t  ')
assert.strictEqual(whitespaceRes.valid, false)
assert.strictEqual(whitespaceRes.message, 'Catatan revisi wajib diisi')

const nullRes = validateRevisionNotes(null)
assert.strictEqual(nullRes.valid, false)
assert.strictEqual(nullRes.message, 'Catatan revisi wajib diisi')

// 2. Validasi batas maksimal 1000 karakter
const exactMax = 'a'.repeat(MAX_REVISION_NOTES_LENGTH)
const exactRes = validateRevisionNotes(`  ${exactMax}  `)
assert.strictEqual(exactRes.valid, true)
assert.strictEqual(exactRes.normalized.length, MAX_REVISION_NOTES_LENGTH)

const tooLongRes = validateRevisionNotes('a'.repeat(MAX_REVISION_NOTES_LENGTH + 1))
assert.strictEqual(tooLongRes.valid, false)
assert.strictEqual(tooLongRes.message, 'Catatan revisi maksimal 1000 karakter')

// 3. Validasi catatan normal di-trim
const okRes = validateRevisionNotes('  Perbaiki warna logo menjadi lebih kontras  ')
assert.strictEqual(okRes.valid, true)
assert.strictEqual(okRes.normalized, 'Perbaiki warna logo menjadi lebih kontras')

// 4. Pemetaan ErrorDetail per kolom dari backend
const mapped = mapBackendFieldErrors([
  { field: 'notes', message: 'Catatan revisi wajib diisi' },
  { field: 'quota', message: 'Kuota revisi habis' },
])
assert.strictEqual(mapped.notes, 'Catatan revisi wajib diisi')
assert.strictEqual(mapped.quota, 'Kuota revisi habis')

// 5. Label status dan alasan nonaktif
assert.strictEqual(formatRevisionStatusLabel('SUBMITTED'), 'Diajukan')
assert.strictEqual(formatRevisionStatusLabel('WITHDRAWN'), 'Ditarik')

assert.strictEqual(
  resolveCannotRequestMessage({
    canRequest: false,
    remainingQuota: 0,
    orderStatus: 'MENUNGGU_PERSETUJUAN',
    reason: 'Kuota revisi untuk pesanan ini sudah habis',
  }),
  'Kuota revisi habis. Anda hanya dapat menyetujui hasil.'
)

assert.strictEqual(
  resolveCannotRequestMessage({
    canRequest: false,
    remainingQuota: 2,
    orderStatus: 'SEDANG_DIKERJAKAN',
    reason: 'Hasil kerja belum dikirim',
  }),
  'Hasil belum dikirim oleh freelancer.'
)

console.log('Seluruh pengujian validasi revisi (PBI-15) BERHASIL!')
