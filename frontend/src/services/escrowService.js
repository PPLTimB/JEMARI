import axios from 'axios'

const API_BASE_URL = 'http://localhost:8080/api/escrows'

function getStoredToken() {
  return (
    localStorage.getItem('jemari_token') ||
    localStorage.getItem('jemari_jwt_token') ||
    localStorage.getItem('token') ||
    localStorage.getItem('accessToken')
  )
}

function getAuthHeaders() {
  const token = getStoredToken()
  return token ? { Authorization: `Bearer ${token}` } : {}
}

const escrowService = {
  payDp(projectId) {
    return axios.post(
      API_BASE_URL,
      { projectId },
      { headers: getAuthHeaders() }
    )
  },

  getMyEscrows() {
    return axios.get(`${API_BASE_URL}/me`, {
      headers: getAuthHeaders(),
    })
  },

  getEscrowById(id) {
    return axios.get(`${API_BASE_URL}/${id}`, {
      headers: getAuthHeaders(),
    })
  },

  cancelEscrow(id) {
    return axios.patch(`${API_BASE_URL}/${id}/cancel`, null, {
      headers: getAuthHeaders(),
    })
  },
}

export default escrowService