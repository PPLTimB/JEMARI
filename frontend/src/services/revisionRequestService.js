const RAW_API_BASE = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api'

function resolveApiBaseUrl() {
  const trimmed = String(RAW_API_BASE).replace(/\/+$/, '')
  return trimmed.endsWith('/api') ? trimmed : `${trimmed}/api`
}

const API_BASE_URL = resolveApiBaseUrl()

/**
 * Mengambil token JWT dari localStorage mengikuti konvensi modul autentikasi JEMARI.
 * @returns {string}
 */
export function getAuthToken() {
  try {
    return (
      localStorage.getItem('jemari_token') ||
      localStorage.getItem('token') ||
      localStorage.getItem('accessToken') ||
      ''
    )
  } catch {
    return ''
  }
}

/**
 * Mengambil peran user yang sedang login dari localStorage atau payload JWT.
 * @returns {string|null}
 */
export function getCurrentUserRole() {
  try {
    const rawUser = localStorage.getItem('jemari_user') || localStorage.getItem('user')
    if (rawUser) {
      const parsed = JSON.parse(rawUser)
      if (parsed?.role) {
        return String(parsed.role).replace(/^ROLE_/i, '').toUpperCase()
      }
    }
  } catch {
    // Abaikan JSON rusak dan lanjut coba decode JWT
  }

  const token = getAuthToken()
  if (!token || !token.includes('.')) return null

  try {
    const base64Url = token.split('.')[1]
    const base64 = base64Url.replace(/-/g, '+').replace(/_/g, '/')
    const payload = JSON.parse(window.atob(base64))
    const rawRole =
      payload.role ||
      (Array.isArray(payload.roles) ? payload.roles[0] : null) ||
      (Array.isArray(payload.authorities) ? payload.authorities[0] : null)
    return rawRole ? String(rawRole).replace(/^ROLE_/i, '').toUpperCase() : null
  } catch {
    return null
  }
}

function getAuthHeaders() {
  const token = getAuthToken()
  return {
    Accept: 'application/json',
    'Content-Type': 'application/json',
    ...(token ? { Authorization: `Bearer ${token}` } : {}),
  }
}

async function requestJson(endpoint, options = {}) {
  let response
  try {
    response = await fetch(`${API_BASE_URL}${endpoint}`, {
      ...options,
      headers: {
        ...getAuthHeaders(),
        ...(options.headers || {}),
      },
    })
  } catch (netErr) {
    const error = new Error('Tidak dapat terhubung ke server. Periksa koneksi Anda lalu coba lagi.')
    error.status = 0
    error.errors = []
    error.originalError = netErr
    throw error
  }

  const body = await response.json().catch(() => null)

  if (!response.ok) {
    let message = body?.message || `Permintaan gagal diproses (kode ${response.status}).`
    if (response.status === 401) {
      message = body?.message || 'Sesi login Anda berakhir atau belum masuk. Silakan login kembali.'
    } else if (response.status === 403) {
      message =
        body?.message ||
        'Anda tidak memiliki akses ke pesanan ini. Pastikan Anda masuk dengan akun UMKM pemilik pesanan.'
    } else if (response.status === 404) {
      message = body?.message || 'Pesanan atau permintaan revisi tidak ditemukan.'
    }

    const error = new Error(message)
    error.status = response.status
    error.errors = Array.isArray(body?.errors) ? body.errors : []
    throw error
  }

  return body
}

/**
 * Layanan API khusus PBI-15 (Pengajuan Revisi UMKM).
 * Seluruh endpoint mengikuti kontrak backend com.jemari.revision.controller.RevisionRequestController.
 */
export const revisionRequestService = {
  /**
   * GET /api/umkm/pesanan/{pesananId}/revisi/status
   */
  async getRevisionStatus(pesananId) {
    const res = await requestJson(`/umkm/pesanan/${encodeURIComponent(pesananId)}/revisi/status`, {
      method: 'GET',
    })
    return res?.data ?? res
  },

  /**
   * GET /api/umkm/pesanan/{pesananId}/revisi
   */
  async getRevisionsByOrder(pesananId) {
    const res = await requestJson(`/umkm/pesanan/${encodeURIComponent(pesananId)}/revisi`, {
      method: 'GET',
    })
    return res?.data ?? []
  },

  /**
   * GET /api/umkm/revisi/{id}
   */
  async getRevisionById(revisionId) {
    const res = await requestJson(`/umkm/revisi/${encodeURIComponent(revisionId)}`, {
      method: 'GET',
    })
    return res?.data ?? res
  },

  /**
   * POST /api/umkm/pesanan/{pesananId}/revisi
   */
  async createRevision(pesananId, notes) {
    const res = await requestJson(`/umkm/pesanan/${encodeURIComponent(pesananId)}/revisi`, {
      method: 'POST',
      body: JSON.stringify({ notes }),
    })
    return res
  },

  /**
   * PUT /api/umkm/revisi/{id}
   */
  async updateRevision(revisionId, notes) {
    const res = await requestJson(`/umkm/revisi/${encodeURIComponent(revisionId)}`, {
      method: 'PUT',
      body: JSON.stringify({ notes }),
    })
    return res
  },

  /**
   * DELETE /api/umkm/revisi/{id}
   */
  async withdrawRevision(revisionId) {
    const res = await requestJson(`/umkm/revisi/${encodeURIComponent(revisionId)}`, {
      method: 'DELETE',
    })
    return res
  },
}
