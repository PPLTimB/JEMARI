
const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api'

const getAuthHeaders = () => {
  const token =
    localStorage.getItem('jemari_token') ||
    localStorage.getItem('token') ||
    localStorage.getItem('accessToken') ||
    ''

  return {
    'Content-Type': 'application/json',
    Authorization: `Bearer ${token}`,
  }
}

const handleResponse = async (response) => {
  const result = await response.json().catch(() => null)

  if (!response.ok) {
    const error = new Error(
      result?.message || `Terjadi kesalahan: HTTP ${response.status}`,
    )
    error.status = response.status
    error.errors = result?.errors
    throw error
  }

  return result
}

const request = async (endpoint, options = {}) => {
  const response = await fetch(`${API_BASE_URL}${endpoint}`, {
    ...options,
    headers: {
      ...getAuthHeaders(),
      ...options.headers,
    },
  })

  return handleResponse(response)
}

export const digitalReadinessService = {
  getQuestions() {
    return request('/digital-readiness/questions')
  },

  submitAssessment(answers) {
    return request('/digital-readiness', {
      method: 'POST',
      body: JSON.stringify({ answers }),
    })
  },

  getMyAssessment() {
    return request('/digital-readiness/me')
  },

  updateAssessment(answers) {
    return request('/digital-readiness/me', {
      method: 'PUT',
      body: JSON.stringify({ answers }),
    })
  },

  resetAssessment() {
    return request('/digital-readiness/me', {
      method: 'DELETE',
    })
  },
}
