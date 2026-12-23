import axios from 'axios'

const API_BASE_URL = 'http://localhost:8080/api/wallet'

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

const walletService = {
  getMyWallet() {
    return axios.get(`${API_BASE_URL}/me`, {
      headers: getAuthHeaders(),
    })
  },

  getMyTransactions(params = {}) {
    return axios.get(`${API_BASE_URL}/transactions`, {
      headers: getAuthHeaders(),
      params,
    })
  },

  getTransactionById(id) {
    return axios.get(`${API_BASE_URL}/transactions/${id}`, {
      headers: getAuthHeaders(),
    })
  },

  createWithdrawal(payload) {
    return axios.post(`${API_BASE_URL}/withdrawals`, payload, {
      headers: getAuthHeaders(),
    })
  },

  getMyWithdrawals(params = {}) {
    return axios.get(`${API_BASE_URL}/withdrawals`, {
      headers: getAuthHeaders(),
      params,
    })
  },

  getWithdrawalById(id) {
    return axios.get(`${API_BASE_URL}/withdrawals/${id}`, {
      headers: getAuthHeaders(),
    })
  },

  updateWithdrawal(id, payload) {
    return axios.put(`${API_BASE_URL}/withdrawals/${id}`, payload, {
      headers: getAuthHeaders(),
    })
  },

  cancelWithdrawal(id) {
    return axios.patch(`${API_BASE_URL}/withdrawals/${id}/cancel`, null, {
      headers: getAuthHeaders(),
    })
  },
}

export default walletService
