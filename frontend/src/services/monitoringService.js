/**
 * Service untuk Pemantauan Status Request & Proyek UMKM (PBI-25 / JRI-38)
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

async function handleResponse(res, defaultErrorMessage) {
  const body = await res.json().catch(() => ({}))
  if (!res.ok) {
    const err = new Error(body.message || `${defaultErrorMessage} (HTTP ${res.status})`)
    err.status = res.status
    err.errors = body.errors || []
    throw err
  }
  return body.data
}

export const monitoringService = {
  async getMonitoringSummary() {
    const base = resolveApiBaseUrl()
    const res = await fetch(`${base}/monitoring/summary`, {
      method: 'GET',
      headers: {
        Accept: 'application/json',
        ...getAuthHeader(),
      },
    })
    return handleResponse(res, 'Gagal memuat ringkasan pemantauan')
  },

  async getMonitoringItems({ type = 'ALL', status = 'ALL', search = '', sort = 'updated_desc' } = {}) {
    const query = new URLSearchParams()
    if (type) query.set('type', type)
    if (status) query.set('status', status)
    if (search && String(search).trim()) query.set('search', String(search).trim())
    if (sort) query.set('sort', sort)

    const base = resolveApiBaseUrl()
    const qs = query.toString()
    const res = await fetch(`${base}/monitoring${qs ? `?${qs}` : ''}`, {
      method: 'GET',
      headers: {
        Accept: 'application/json',
        ...getAuthHeader(),
      },
    })
    return handleResponse(res, 'Gagal memuat daftar pemantauan')
  },
}

export default monitoringService
