/**
 * Konstanta terpusat untuk fitur Kelola Pengguna oleh Admin (PBI-28, JRI-41, UC-25, FR-15).
 *
 * ASUMSI SEMENTARA (menunggu konfirmasi PM):
 * - Proyek yang sedang berjalan = proyek berstatus selain SELESAI dan DIBATALKAN.
 * - Penghapusan akun hanya diizinkan bila tanpa proyek dan permintaan revisi; data profil,
 *   keahlian, portofolio, request, lamaran, shortlist, saved request, dan paket jasa
 *   ikut terhapus lewat FK ON DELETE CASCADE.
 * - Pencarian, filter, dan paginasi dilakukan di memori backend (Opsi A).
 */

export const DEFAULT_PAGE = 0
export const DEFAULT_PAGE_SIZE = 10
export const MAX_PAGE_SIZE = 100
export const PAGE_SIZE_OPTIONS = [10, 20, 50]
export const SEARCH_DEBOUNCE_MS = 350

export const MAX_LENGTHS = {
  email: 255,
  passwordMin: 8,
  reason: 1000,
  businessName: 150,
  category: 100,
  phoneNumber: 20,
  contactEmail: 255,
  fullName: 100,
  bio: 2000,
  headline: 150,
  city: 100,
  province: 100,
  avatarUrl: 255,
}

export const ROLE_OPTIONS = [
  { value: 'UMKM', label: 'UMKM' },
  { value: 'FREELANCER', label: 'Freelancer' },
]

export const STATUS_OPTIONS = [
  { value: 'ACTIVE', label: 'Aktif' },
  { value: 'INACTIVE', label: 'Nonaktif' },
]

export const BUSINESS_SCALE_OPTIONS = [
  { value: 'MIKRO', label: 'Mikro' },
  { value: 'KECIL', label: 'Kecil' },
  { value: 'MENENGAH', label: 'Menengah' },
]

export const ACTION_LABELS = {
  CREATE: 'Buat Akun',
  ACTIVATE: 'Aktifkan',
  DEACTIVATE: 'Nonaktifkan',
  DELETE: 'Hapus Akun',
}

export const STATUS_LABELS = {
  ACTIVE: 'Aktif',
  INACTIVE: 'Nonaktif',
  DELETED: 'Dihapus',
}

export const ROLE_LABELS = {
  UMKM: 'UMKM',
  FREELANCER: 'Freelancer',
  ADMIN: 'Admin',
}
