
import axios from 'axios'

const API_BASE_URL = 'http://localhost:8080/api'

const getAuthHeaders = () => {
  const token =
    localStorage.getItem('jemari_token') ||
    localStorage.getItem('jemari_jwt_token') ||
    localStorage.getItem('token') ||
    localStorage.getItem('accessToken')

  return token ? { Authorization: `Bearer ${token}` } : {}
}

export default {
  getMyProjects() {
    return axios.get(`${API_BASE_URL}/projects/freelancer/me`, {
      headers: getAuthHeaders()
    })
  },

  getWorkResults(projectId) {
    return axios.get(
      `${API_BASE_URL}/projects/${projectId}/work-results`,
      { headers: getAuthHeaders() }
    )
  },

  uploadWorkResult(projectId, formData) {
    return axios.post(
      `${API_BASE_URL}/projects/${projectId}/work-results`,
      formData,
      { headers: getAuthHeaders() }
    )
  },

  downloadWorkResult(fileId) {
    return axios.get(
      `${API_BASE_URL}/work-results/${fileId}/download`,
      {
        headers: getAuthHeaders(),
        responseType: 'blob'
      }
    )
  },

  replaceWorkResult(fileId, formData) {
    return axios.put(
      `${API_BASE_URL}/work-results/${fileId}`,
      formData,
      { headers: getAuthHeaders() }
    )
  },

  deleteWorkResult(fileId) {
    return axios.delete(
      `${API_BASE_URL}/work-results/${fileId}`,
      { headers: getAuthHeaders() }
    )
  }
}
