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
      message = body?.message || 'Sesi login Anda berakhir atau belum masuk. Silakan login kembali.'
    } else if (response.status === 403) {
      message =
        body?.message ||
        'Anda tidak memiliki akses untuk fitur ini. Pastikan masuk dengan akun yang sesuai.'
    } else if (response.status === 404) {
      message = body?.message || 'Proyek atau ulasan tidak ditemukan.'
    } else if (response.status === 409) {
      message = body?.message || 'Proyek ini sudah pernah diberi ulasan.'
    }

    const error = new Error(message)
    error.status = response.status
    error.errors = Array.isArray(body?.errors) ? body.errors : []
    throw error
  }

  return body
}

/**
 * Layanan API khusus PBI-16 (Rating Bintang dan Ulasan Proyek Selesai).
 * Mengikuti kontrak backend com.jemari.review.controller.ProjectReviewController.
 */
export const projectReviewService = {
  /**
   * GET /api/umkm/projects/{projectId}/reviews
   * Mengembalikan { projectId, reviewed, review }.
   */
  async getReviewByProject(projectId) {
    const res = await requestJson(`/umkm/projects/${encodeURIComponent(projectId)}/reviews`, {
      method: 'GET',
    })
    return res?.data ?? res
  },

  /**
   * POST /api/umkm/projects/{projectId}/reviews
   */
  async createReview(projectId, { rating, comment }) {
    return requestJson(`/umkm/projects/${encodeURIComponent(projectId)}/reviews`, {
      method: 'POST',
      body: JSON.stringify({ rating, comment }),
    })
  },

  /**
   * PUT /api/umkm/reviews/{reviewId}
   */
  async updateReview(reviewId, { rating, comment }) {
    return requestJson(`/umkm/reviews/${encodeURIComponent(reviewId)}`, {
      method: 'PUT',
      body: JSON.stringify({ rating, comment }),
    })
  },

  /**
   * DELETE /api/umkm/reviews/{reviewId}
   */
  async deleteReview(reviewId) {
    return requestJson(`/umkm/reviews/${encodeURIComponent(reviewId)}`, {
      method: 'DELETE',
    })
  },

  /**
   * GET /api/reviews/freelancer/{freelancerProfileId}
   * Mengembalikan { freelancerProfileId, averageRating, totalReviews, reviews }.
   */
  async getReviewsByFreelancer(freelancerProfileId) {
    const res = await requestJson(
      `/reviews/freelancer/${encodeURIComponent(freelancerProfileId)}`,
      {
        method: 'GET',
      }
    )
    return res?.data ?? { freelancerProfileId, averageRating: 0, totalReviews: 0, reviews: [] }
  },

  /**
   * GET /api/reviews/{reviewId}
   */
  async getReviewById(reviewId) {
    const res = await requestJson(`/reviews/${encodeURIComponent(reviewId)}`, {
      method: 'GET',
    })
    return res?.data ?? res
  },
}
