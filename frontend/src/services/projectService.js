import axios from 'axios';

const API_BASE_URL = 'http://localhost:8080/api/projects';

const getAuthHeaders = () => {
  const token =
    localStorage.getItem('jemari_token') ||
    localStorage.getItem('jemari_jwt_token') ||
    localStorage.getItem('token') ||
    localStorage.getItem('accessToken');

  return token ? { Authorization: `Bearer ${token}` } : {};
};

export default {
  createOrder(payload) {
    return axios.post(API_BASE_URL, payload, {
      headers: getAuthHeaders()
    });
  },

  getMyProjects() {
    return axios.get(`${API_BASE_URL}/me`, {
      headers: getAuthHeaders()
    });
  },


  getProjectById(id) {
    return axios.get(`${API_BASE_URL}/${id}`, {
      headers: getAuthHeaders()
    });
  },


  updateNotes(id, notes) {
    return axios.patch(
      `${API_BASE_URL}/${id}`,
      { notes },
      { headers: getAuthHeaders() }
    );
  },

  cancelOrder(id) {
    return axios.patch(
      `${API_BASE_URL}/${id}/cancel`,
      {},
      { headers: getAuthHeaders() }
    );
  }
};