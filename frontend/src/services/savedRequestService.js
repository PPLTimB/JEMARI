/**
 * Service untuk manajemen Request Tersimpan & Catatan Pribadi Freelancer (PBI-17 / FR-10 poin 1)
 */

function getAuthHeader() {
  const token =
    localStorage.getItem('jemari_token') ||
    localStorage.getItem('jemari_jwt_token') ||
    localStorage.getItem('token') ||
    localStorage.getItem('accessToken')
  return token ? { Authorization: `Bearer ${token}` } : {}
}

function resolveApiBaseUrl() {
  const envUrl = import.meta.env.VITE_API_BASE_URL
  if (envUrl && typeof envUrl === 'string') {
    const trimmed = envUrl.replace(/\/+$/, '')
    return trimmed.endsWith('/api') ? trimmed : `${trimmed}/api`
  }
  return '/api'
}

async function parseApiResponse(res, fallbackMessage) {
  const body = await res.json().catch(() => ({}))
  if (!res.ok) {
    const err = new Error(body.message || `${fallbackMessage} (HTTP ${res.status})`)
    err.status = res.status
    err.errors = body.errors || []
    throw err
  }
  return body.data
}

export const savedRequestService = {
  // 1. Ambil daftar request tersimpan milik freelancer
  async getSavedRequests() {
    const base = resolveApiBaseUrl()
    const res = await fetch(`${base}/freelancer/saved-requests`, {
      method: 'GET',
      headers: {
        Accept: 'application/json',
        ...getAuthHeader(),
      },
    })
    const data = await parseApiResponse(res, 'Gagal memuat daftar request tersimpan')
    return Array.isArray(data) ? data : []
  },

  // 2. Simpan request dengan catatan opsional
  async saveRequest(requestId, note = '') {
    const base = resolveApiBaseUrl()
    const res = await fetch(`${base}/freelancer/saved-requests`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Accept: 'application/json',
        ...getAuthHeader(),
      },
      body: JSON.stringify({
        requestId: Number(requestId),
        note: note != null ? String(note) : '',
      }),
    })
    return parseApiResponse(res, 'Gagal menyimpan request')
  },

  // 3. Ubah catatan pada request tersimpan
  async updateSavedNote(savedId, note = '') {
    const base = resolveApiBaseUrl()
    const res = await fetch(`${base}/freelancer/saved-requests/${encodeURIComponent(savedId)}`, {
      method: 'PATCH',
      headers: {
        'Content-Type': 'application/json',
        Accept: 'application/json',
        ...getAuthHeader(),
      },
      body: JSON.stringify({
        note: note != null ? String(note) : '',
      }),
    })
    return parseApiResponse(res, 'Gagal memperbarui catatan')
  },

  // 4. Hapus request dari daftar tersimpan
  async deleteSavedRequest(savedId) {
    const base = resolveApiBaseUrl()
    const res = await fetch(`${base}/freelancer/saved-requests/${encodeURIComponent(savedId)}`, {
      method: 'DELETE',
      headers: {
        Accept: 'application/json',
        ...getAuthHeader(),
      },
    })
    await parseApiResponse(res, 'Gagal menghapus request tersimpan')
    return true
  },
}
