/**
 * Service Pemantauan Admin Read-Only (PBI-29 / JRI-42 / JRI-116).
 *
 * Pola base URL & token mengikuti workApprovalService.js / projectSelectionService.js:
 * - base URL absolut http://localhost:8080/api/...
 * - token dari localStorage (jemari_token > token)
 * - response ApiResponse<T>: { success, message, data, errors }
 */

const API_BASE_URL = 'http://localhost:8080/api';
const ADMIN_MONITORING_URL = `${API_BASE_URL}/admin/monitoring`;

const getAuthHeaders = () => {
  const token = localStorage.getItem('jemari_token') || localStorage.getItem('token');

  return token ? { Authorization: `Bearer ${token}` } : {};
};

const parseApiError = async (response) => {
  let body = null;
  try {
    body = await response.json();
  } catch (e) {
    body = null;
  }

  if (body?.message) {
    return new Error(body.message);
  }

  if (Array.isArray(body?.errors) && body.errors.length > 0) {
    const first = body.errors[0];
    return new Error(first?.message || `Validasi gagal pada field ${first?.field || 'unknown'}`);
  }

  return new Error(`Permintaan gagal (HTTP ${response.status})`);
};

const readJson = async (response) => {
  const contentType = response.headers.get('content-type') || '';
  if (!contentType.includes('application/json')) {
    return null;
  }
  return response.json().catch(() => null);
};

const handleResponse = async (response) => {
  if (!response.ok) {
    throw await parseApiError(response);
  }

  const body = await readJson(response);
  if (!body) return null;

  if (body.success === false) {
    throw new Error(body.message || 'Permintaan gagal');
  }

  return body.data;
};

export const fetchSummary = async () => {
  const response = await fetch(`${ADMIN_MONITORING_URL}/summary`, {
    headers: getAuthHeaders(),
  });

  return handleResponse(response);
};

export const fetchRequests = async ({ status, keyword, page = 0, size = 10 } = {}) => {
  const params = new URLSearchParams();
  if (status) params.set('status', status);
  if (keyword) params.set('keyword', keyword);
  params.set('page', String(page));
  params.set('size', String(size));

  const response = await fetch(`${ADMIN_MONITORING_URL}/requests?${params}`, {
    headers: getAuthHeaders(),
  });

  return handleResponse(response);
};

export const fetchProjects = async ({ status, keyword, page = 0, size = 10 } = {}) => {
  const params = new URLSearchParams();
  if (status) params.set('status', status);
  if (keyword) params.set('keyword', keyword);
  params.set('page', String(page));
  params.set('size', String(size));

  const response = await fetch(`${ADMIN_MONITORING_URL}/projects?${params}`, {
    headers: getAuthHeaders(),
  });

  return handleResponse(response);
};

export const fetchEscrows = async ({ status, page = 0, size = 10 } = {}) => {
  const params = new URLSearchParams();
  if (status) params.set('status', status);
  params.set('page', String(page));
  params.set('size', String(size));

  const response = await fetch(`${ADMIN_MONITORING_URL}/escrows?${params}`, {
    headers: getAuthHeaders(),
  });

  return handleResponse(response);
};

export const fetchDetail = async (type, id) => {
  const validTypes = ['requests', 'projects', 'escrows'];
  if (!validTypes.includes(type)) {
    throw new Error(`Tipe data tidak valid: ${type}`);
  }

  const response = await fetch(`${ADMIN_MONITORING_URL}/${type}/${id}`, {
    headers: getAuthHeaders(),
  });

  return handleResponse(response);
};
