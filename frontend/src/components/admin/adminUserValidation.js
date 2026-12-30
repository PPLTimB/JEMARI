import {
  MAX_LENGTHS,
  ROLE_OPTIONS,
  BUSINESS_SCALE_OPTIONS,
} from './adminUserConstants'

const VALID_ROLES = new Set(ROLE_OPTIONS.map((item) => item.value))
const VALID_SCALES = new Set(BUSINESS_SCALE_OPTIONS.map((item) => item.value))
const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

/**
 * Memvalidasi format email dasar di sisi klien.
 * @param {string} value
 * @returns {boolean}
 */
export function isValidEmail(value) {
  return EMAIL_PATTERN.test(value)
}

/**
 * Memvalidasi URL http/https yang aman untuk dirender sebagai gambar.
 * @param {string|null|undefined} rawUrl
 * @returns {boolean}
 */
export function isSafeHttpUrl(rawUrl) {
  if (typeof rawUrl !== 'string') return false
  const trimmed = rawUrl.trim()
  if (!trimmed) return false
  try {
    const parsed = new URL(trimmed)
    return parsed.protocol === 'http:' || parsed.protocol === 'https:'
  } catch {
    return false
  }
}

/**
 * Mengambil inisial maksimal 2 huruf dari nama atau email.
 * @param {string|null|undefined} nameOrEmail
 * @returns {string}
 */
export function getInitials(nameOrEmail) {
  if (!nameOrEmail || typeof nameOrEmail !== 'string') return '?'
  const cleaned = nameOrEmail.trim()
  if (!cleaned) return '?'
  const parts = cleaned.split(/\s+/).filter(Boolean)
  if (parts.length >= 2) {
    return (parts[0][0] + parts[1][0]).toUpperCase()
  }
  return cleaned.slice(0, 2).toUpperCase()
}

/**
 * Memvalidasi form tambah pengguna sesuai aturan kontrak backend CreateAdminUserRequest.
 *
 * @param {Record<string, any>} form
 * @returns {{ valid: boolean, errors: Record<string, string>, payload: Record<string, any> }}
 */
export function validateCreateUserForm(form) {
  const errors = {}
  const email = typeof form?.email === 'string' ? form.email.trim() : ''
  const password = typeof form?.password === 'string' ? form.password : ''
  const role = typeof form?.role === 'string' ? form.role.trim().toUpperCase() : ''
  const reason = typeof form?.reason === 'string' ? form.reason.trim() : ''

  if (!email) {
    errors.email = 'Email wajib diisi'
  } else if (email.length > MAX_LENGTHS.email) {
    errors.email = `Email maksimal ${MAX_LENGTHS.email} karakter`
  } else if (!isValidEmail(email)) {
    errors.email = 'Format email tidak valid'
  }

  if (!password) {
    errors.password = 'Password wajib diisi'
  } else if (password.length < MAX_LENGTHS.passwordMin) {
    errors.password = `Password minimal ${MAX_LENGTHS.passwordMin} karakter`
  }

  if (!role || !VALID_ROLES.has(role)) {
    errors.role = 'Peran wajib dipilih (UMKM atau FREELANCER)'
  }

  if (reason.length > MAX_LENGTHS.reason) {
    errors.reason = `Alasan maksimal ${MAX_LENGTHS.reason} karakter`
  }

  const payload = {
    email,
    password,
    role,
    ...(reason ? { reason } : {}),
  }

  if (role === 'UMKM') {
    const businessName = typeof form?.businessName === 'string' ? form.businessName.trim() : ''
    const category = typeof form?.category === 'string' ? form.category.trim() : ''
    const businessScale =
      typeof form?.businessScale === 'string' ? form.businessScale.trim().toUpperCase() : ''
    const description = typeof form?.description === 'string' ? form.description.trim() : ''
    const phoneNumber = typeof form?.phoneNumber === 'string' ? form.phoneNumber.trim() : ''
    const contactEmail = typeof form?.contactEmail === 'string' ? form.contactEmail.trim() : ''

    if (!businessName) {
      errors.businessName = 'Nama usaha wajib diisi'
    } else if (businessName.length > MAX_LENGTHS.businessName) {
      errors.businessName = `Nama usaha maksimal ${MAX_LENGTHS.businessName} karakter`
    }

    if (!category) {
      errors.category = 'Kategori usaha wajib diisi'
    } else if (category.length > MAX_LENGTHS.category) {
      errors.category = `Kategori usaha maksimal ${MAX_LENGTHS.category} karakter`
    }

    if (!businessScale || !VALID_SCALES.has(businessScale)) {
      errors.businessScale = 'Skala usaha wajib dipilih'
    }

    if (phoneNumber.length > MAX_LENGTHS.phoneNumber) {
      errors.phoneNumber = `Nomor telepon maksimal ${MAX_LENGTHS.phoneNumber} karakter`
    }

    if (contactEmail) {
      if (contactEmail.length > MAX_LENGTHS.contactEmail) {
        errors.contactEmail = `Email kontak maksimal ${MAX_LENGTHS.contactEmail} karakter`
      } else if (!isValidEmail(contactEmail)) {
        errors.contactEmail = 'Format email kontak tidak valid'
      }
    }

    Object.assign(payload, {
      businessName,
      category,
      businessScale,
      ...(description ? { description } : {}),
      ...(phoneNumber ? { phoneNumber } : {}),
      ...(contactEmail ? { contactEmail } : {}),
    })
  } else if (role === 'FREELANCER') {
    const fullName = typeof form?.fullName === 'string' ? form.fullName.trim() : ''
    const phoneNumber = typeof form?.phoneNumber === 'string' ? form.phoneNumber.trim() : ''
    const bio = typeof form?.bio === 'string' ? form.bio.trim() : ''
    const headline = typeof form?.headline === 'string' ? form.headline.trim() : ''
    const city = typeof form?.city === 'string' ? form.city.trim() : ''
    const province = typeof form?.province === 'string' ? form.province.trim() : ''
    const avatarUrl = typeof form?.avatarUrl === 'string' ? form.avatarUrl.trim() : ''

    if (!fullName) {
      errors.fullName = 'Nama lengkap wajib diisi'
    } else if (fullName.length > MAX_LENGTHS.fullName) {
      errors.fullName = `Nama lengkap maksimal ${MAX_LENGTHS.fullName} karakter`
    }

    if (!phoneNumber) {
      errors.phoneNumber = 'Nomor telepon wajib diisi'
    } else if (phoneNumber.length > MAX_LENGTHS.phoneNumber) {
      errors.phoneNumber = `Nomor telepon maksimal ${MAX_LENGTHS.phoneNumber} karakter`
    }

    if (bio.length > MAX_LENGTHS.bio) {
      errors.bio = `Bio maksimal ${MAX_LENGTHS.bio} karakter`
    }

    if (headline.length > MAX_LENGTHS.headline) {
      errors.headline = `Headline maksimal ${MAX_LENGTHS.headline} karakter`
    }

    if (city.length > MAX_LENGTHS.city) {
      errors.city = `Nama kota maksimal ${MAX_LENGTHS.city} karakter`
    }

    if (province.length > MAX_LENGTHS.province) {
      errors.province = `Nama provinsi maksimal ${MAX_LENGTHS.province} karakter`
    }

    if (avatarUrl.length > MAX_LENGTHS.avatarUrl) {
      errors.avatarUrl = `URL avatar maksimal ${MAX_LENGTHS.avatarUrl} karakter`
    }

    Object.assign(payload, {
      fullName,
      phoneNumber,
      ...(bio ? { bio } : {}),
      ...(headline ? { headline } : {}),
      ...(city ? { city } : {}),
      ...(province ? { province } : {}),
      ...(avatarUrl ? { avatarUrl } : {}),
    })
  }

  return {
    valid: Object.keys(errors).length === 0,
    errors,
    payload,
  }
}

/**
 * Memvalidasi alasan opsional pada modal aktifkan/nonaktifkan.
 * @param {string|null|undefined} rawReason
 * @returns {{ valid: boolean, normalized: string, message: string }}
 */
export function validateStatusReason(rawReason) {
  const normalized = typeof rawReason === 'string' ? rawReason.trim() : ''
  if (normalized.length > MAX_LENGTHS.reason) {
    return {
      valid: false,
      normalized,
      message: `Alasan maksimal ${MAX_LENGTHS.reason} karakter`,
    }
  }
  return { valid: true, normalized, message: '' }
}

/**
 * Mengubah array ErrorDetail dari backend ([{ field, message }]) menjadi map per field.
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
 * Memformat tanggal waktu ISO ke format lokal Indonesia.
 * @param {string|null|undefined} value
 * @returns {string}
 */
export function formatDateTimeId(value) {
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
