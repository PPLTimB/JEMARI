/**
 * Service Project Selection (PBI-23 / JRI-36).
 *
 * Pola base URL & token mengikuti workApprovalService.js / applicationService.js:
 * - base URL absolut http://localhost:8080/api/...
 * - token dari localStorage (jemari_token > token)
 * - response ApiResponse<T>: { success, message, data, errors }
 */

const API_BASE_URL = 'http://localhost:8080/api';
const PROJECT_SELECTIONS_URL = `${API_BASE_URL}/project-selections`;

const getAuthHeaders = () => {
  const token = localStorage.getItem('jemari_token') || localStorage.getItem('token');

  return {
    'Content-Type': 'application/json',
    ...(token ? { Authorization: `Bearer ${token}` } : {}),
  };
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

/**
 * Pilih pelamar dan buat proyek (POST /api/project-selections).
 * @param {Object} params
 * @param {number} params.applicationId - ID lamaran yang dipilih
 * @param {string} [params.notes] - Catatan opsional untuk proyek
 * @returns {Promise<Object>} body.data: { projectId, applicationId, requestId, projectStatus, applicationStatus, requestStatus }
 */
export const selectApplicant = async ({ applicationId, notes }) => {
  const response = await fetch(PROJECT_SELECTIONS_URL, {
    method: 'POST',
    headers: getAuthHeaders(),
    body: JSON.stringify({ applicationId, notes }),
  });

  return handleResponse(response);
};
