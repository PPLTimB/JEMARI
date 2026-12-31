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

async function parseResponse(res, fallbackMessage) {
  let payload = null
  try {
    payload = await res.json()
  } catch {
    payload = null
  }

  if (!res.ok) {
    const message = payload?.message || fallbackMessage || `Permintaan gagal (${res.status})`
    const err = new Error(message)
    err.status = res.status
    throw err
  }

  return payload?.data !== undefined ? payload.data : payload
}

export const clarificationQuestionService = {
  async getQuestions(requestId) {
    const base = resolveApiBaseUrl()
    const res = await fetch(`${base}/requests/${requestId}/questions`, {
      headers: {
        'Content-Type': 'application/json',
        ...getAuthHeader(),
      },
    })
    return parseResponse(res, 'Gagal memuat daftar pertanyaan klarifikasi')
  },

  async askQuestion(requestId, question) {
    const base = resolveApiBaseUrl()
    const res = await fetch(`${base}/requests/${requestId}/questions`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        ...getAuthHeader(),
      },
      body: JSON.stringify({ question }),
    })
    return parseResponse(res, 'Gagal mengajukan pertanyaan klarifikasi')
  },

  async updateQuestion(requestId, questionId, question) {
    const base = resolveApiBaseUrl()
    const res = await fetch(`${base}/requests/${requestId}/questions/${questionId}`, {
      method: 'PUT',
      headers: {
        'Content-Type': 'application/json',
        ...getAuthHeader(),
      },
      body: JSON.stringify({ question }),
    })
    return parseResponse(res, 'Gagal memperbarui pertanyaan klarifikasi')
  },

  async deleteQuestion(requestId, questionId) {
    const base = resolveApiBaseUrl()
    const res = await fetch(`${base}/requests/${requestId}/questions/${questionId}`, {
      method: 'DELETE',
      headers: {
        'Content-Type': 'application/json',
        ...getAuthHeader(),
      },
    })
    return parseResponse(res, 'Gagal menghapus pertanyaan klarifikasi')
  },

  async answerQuestion(requestId, questionId, answer) {
    const base = resolveApiBaseUrl()
    const res = await fetch(`${base}/requests/${requestId}/questions/${questionId}/answer`, {
      method: 'PATCH',
      headers: {
        'Content-Type': 'application/json',
        ...getAuthHeader(),
      },
      body: JSON.stringify({ answer }),
    })
    return parseResponse(res, 'Gagal mengirim jawaban klarifikasi')
  },
}

export default clarificationQuestionService
