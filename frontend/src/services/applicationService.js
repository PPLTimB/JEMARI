
import axios from 'axios';

const API_BASE_URL = 'http://localhost:8080/api/applications';

const getAuthHeaders = () => {
  const token =
    localStorage.getItem('jemari_token') ||
    localStorage.getItem('jemari_jwt_token') ||
    localStorage.getItem('token') ||
    localStorage.getItem('accessToken');

  return token ? { Authorization: `Bearer ${token}` } : {};
};

export default {
  getMyApplications() {
    return axios.get(`${API_BASE_URL}/my`, {
      headers: getAuthHeaders()
    });
  },

  getApplicationById(id) {
    return axios.get(`${API_BASE_URL}/${id}`, {
      headers: getAuthHeaders()
    });
  },

  createApplication(payload) {
    return axios.post(API_BASE_URL, payload, {
      headers: getAuthHeaders()
    });
  },

  updateApplication(id, payload) {
    return axios.put(`${API_BASE_URL}/${id}`, payload, {
      headers: getAuthHeaders()
    });
  },

  withdrawApplication(id) {
    return axios.patch(`${API_BASE_URL}/${id}/withdraw`, {}, {
      headers: getAuthHeaders()
    });
  }
};
