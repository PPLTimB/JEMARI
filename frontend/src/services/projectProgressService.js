const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api'

function getToken() {
  return (
    localStorage.getItem('jemari_token') ||
    localStorage.getItem('token') ||
    localStorage.getItem('accessToken') ||
    ''
  )
}

function getAuthHeaders() {
  const token = getToken()
  return {
    'Content-Type': 'application/json',
    ...(token ? { Authorization: `Bearer ${token}` } : {}),
  }
}

async function handleResponse(response) {
  const result = await response.json().catch(() => null)

  if (!response.ok) {
    const fieldError =
      Array.isArray(result?.errors) && result.errors.length > 0
        ? result.errors.map((e) => e.message).join(', ')
        : null
    const errorMessage =
      fieldError ||
      result?.message ||
      `Terjadi kesalahan pada server (HTTP ${response.status})`

    const error = new Error(errorMessage)
    error.status = response.status
    error.errors = result?.errors || []
    throw error
  }

  return result
}

export const projectProgressService = {
  async getFreelancerProjects() {
    const response = await fetch(`${API_BASE_URL}/freelancer/projects`, {
      method: 'GET',
      headers: getAuthHeaders(),
    })
    return handleResponse(response)
  },

  async getFreelancerProjectById(projectId) {
    const response = await fetch(`${API_BASE_URL}/freelancer/projects/${projectId}`, {
      method: 'GET',
      headers: getAuthHeaders(),
    })
    return handleResponse(response)
  },

  async getUmkmProjects() {
    const response = await fetch(`${API_BASE_URL}/projects/me`, {
      method: 'GET',
      headers: getAuthHeaders(),
    })
    return handleResponse(response)
  },

  async getUmkmProjectById(projectId) {
    const response = await fetch(`${API_BASE_URL}/projects/${projectId}`, {
      method: 'GET',
      headers: getAuthHeaders(),
    })
    return handleResponse(response)
  },

  async getProgressNotes(projectId) {
    const response = await fetch(`${API_BASE_URL}/projects/${projectId}/progress`, {
      method: 'GET',
      headers: getAuthHeaders(),
    })
    return handleResponse(response)
  },

  async getProgressNoteById(projectId, noteId) {
    const response = await fetch(`${API_BASE_URL}/projects/${projectId}/progress/${noteId}`, {
      method: 'GET',
      headers: getAuthHeaders(),
    })
    return handleResponse(response)
  },

  async createProgressNote(projectId, payload) {
    const response = await fetch(`${API_BASE_URL}/projects/${projectId}/progress`, {
      method: 'POST',
      headers: getAuthHeaders(),
      body: JSON.stringify(payload),
    })
    return handleResponse(response)
  },

  async updateProgressNote(projectId, noteId, payload) {
    const response = await fetch(`${API_BASE_URL}/projects/${projectId}/progress/${noteId}`, {
      method: 'PUT',
      headers: getAuthHeaders(),
      body: JSON.stringify(payload),
    })
    return handleResponse(response)
  },

  async deleteProgressNote(projectId, noteId) {
    const response = await fetch(`${API_BASE_URL}/projects/${projectId}/progress/${noteId}`, {
      method: 'DELETE',
      headers: getAuthHeaders(),
    })
    return handleResponse(response)
  },
}
