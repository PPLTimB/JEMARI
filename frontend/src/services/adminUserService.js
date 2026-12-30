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
      localStorage.getItem('jemari_jwt_token') ||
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
      message = body?.message || 'Anda belum masuk. Silakan login terlebih dahulu dengan akun Admin.'
    } else if (response.status === 403) {
      message = body?.message || 'Halaman ini hanya tersedia untuk Admin.'
    } else if (response.status === 404) {
      message = body?.message || 'User tidak ditemukan.'
    }

    const error = new Error(message)
    error.status = response.status
    error.errors = Array.isArray(body?.errors) ? body.errors : []
    throw error
  }

  return body
}

/**
 * Layanan API khusus PBI-28 (Kelola Pengguna oleh Admin).
 * Seluruh endpoint mengikuti kontrak backend com.jemari.admin.user.controller.AdminUserController.
 */
export const adminUserService = {
  /**
   * GET /api/admin/users?role=&status=&q=&page=0&size=10
   */
  async listUsers({ role = '', status = '', q = '', page = 0, size = 10 } = {}) {
    const params = new URLSearchParams()
    if (role) params.set('role', role)
    if (status) params.set('status', status)
    if (q && q.trim()) params.set('q', q.trim())
    params.set('page', String(page))
    params.set('size', String(size))

    const res = await requestJson(`/admin/users?${params.toString()}`, {
      method: 'GET',
    })
    return res?.data ?? { content: [], page, size, totalElements: 0, totalPages: 0 }
  },

  /**
   * GET /api/admin/users/{id}
   */
  async getUserDetail(userId) {
    const res = await requestJson(`/admin/users/${encodeURIComponent(userId)}`, {
      method: 'GET',
    })
    return res?.data ?? null
  },

  /**
   * POST /api/admin/users
   */
  async createUser(payload) {
    return requestJson('/admin/users', {
      method: 'POST',
      body: JSON.stringify(payload),
    })
  },

  /**
   * PATCH /api/admin/users/{id}/status
   */
  async updateUserStatus(userId, { status, reason = '' }) {
    const body = { status }
    if (reason && reason.trim()) {
      body.reason = reason.trim()
    }
    return requestJson(`/admin/users/${encodeURIComponent(userId)}/status`, {
      method: 'PATCH',
      body: JSON.stringify(body),
    })
  },

  /**
   * DELETE /api/admin/users/{id}
   */
  async deleteUser(userId) {
    return requestJson(`/admin/users/${encodeURIComponent(userId)}`, {
      method: 'DELETE',
    })
  },
}
