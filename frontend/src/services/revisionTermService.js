import axios from 'axios'

const API_BASE_URL = 'http://localhost:8080/api/revision-terms'

const getAuthHeaders = () => {
  const token =
    localStorage.getItem('jemari_token') ||
    localStorage.getItem('token') ||
    localStorage.getItem('accessToken')

  return token ? { Authorization: `Bearer ${token}` } : {}
}

export default {
  getMyTerms() {
    return axios.get(`${API_BASE_URL}/me`, {
      headers: getAuthHeaders(),
    })
  },

  createTerm(payload) {
    return axios.post(API_BASE_URL, payload, {
      headers: getAuthHeaders(),
    })
  },

  updateTerm(id, payload) {
    return axios.put(`${API_BASE_URL}/${id}`, payload, {
      headers: getAuthHeaders(),
    })
  },

  deleteTerm(id) {
    return axios.delete(`${API_BASE_URL}/${id}`, {
      headers: getAuthHeaders(),
    })
  },
}