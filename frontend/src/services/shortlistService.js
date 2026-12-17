
const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api'

function getAuthHeaders() {
  const token = localStorage.getItem('jemari_token') || ''

  return {
    'Content-Type': 'application/json',
    ...(token ? { Authorization: `Bearer ${token}` } : {}),
  }
}

async function handleResponse(response) {
  const result = await response.json().catch(() => null)

  if (!response.ok) {
    const errorMessage =
      result?.message || `Terjadi kesalahan pada server (HTTP ${response.status})`

    const error = new Error(errorMessage)
    error.status = response.status
    error.errors = result?.errors || []

    throw error
  }

  return result
}

export const shortlistService = {
  // 1. Mengambil daftar pelamar berdasarkan request ID
  async getApplicants(requestId) {
    const response = await fetch(
      `${API_BASE_URL}/shortlists/applicants?requestId=${encodeURIComponent(requestId)}`,
      {
        method: 'GET',
        headers: getAuthHeaders(),
      },
    )

    return handleResponse(response)
  },

  // 2. Menambahkan pelamar ke shortlist
  async addToShortlist(applicationId) {
    const response = await fetch(
      `${API_BASE_URL}/shortlists?applicationId=${encodeURIComponent(applicationId)}`,
      {
        method: 'POST',
        headers: getAuthHeaders(),
      },
    )

    return handleResponse(response)
  },

  // 3. Mengambil daftar shortlist UMKM
  async getMyShortlists() {
    const response = await fetch(`${API_BASE_URL}/shortlists`, {
      method: 'GET',
      headers: getAuthHeaders(),
    })

    return handleResponse(response)
  },

  // 4. Mengambil detail shortlist
  async getShortlistById(id) {
    const response = await fetch(`${API_BASE_URL}/shortlists/${id}`, {
      method: 'GET',
      headers: getAuthHeaders(),
    })

    return handleResponse(response)
  },

  // 5. Mengubah catatan shortlist
  async updateNotes(id, notes) {
    const response = await fetch(`${API_BASE_URL}/shortlists/${id}/notes`, {
      method: 'PUT',
      headers: getAuthHeaders(),
      body: JSON.stringify({ notes }),
    })

    return handleResponse(response)
  },

  // 6. Menghapus shortlist
  async deleteShortlist(id) {
    const response = await fetch(`${API_BASE_URL}/shortlists/${id}`, {
      method: 'DELETE',
      headers: getAuthHeaders(),
    })

    return handleResponse(response)
  },
}
