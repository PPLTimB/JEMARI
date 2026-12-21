/**
 * Service Work Approval (PBI-24 / JRI-37).
 *
 * Pola base URL & token mengikuti applicationService.js:
 * - base URL absolut http://localhost:8080/api/...
 * - token dari localStorage
 * - response ApiResponse<T>: { success, message, data, errors }
 */

const API_BASE_URL = 'http://localhost:8080/api';
const WORK_APPROVALS_URL = `${API_BASE_URL}/work-approvals`;

/**
 * Ambil token JWT dari localStorage.
 * Order prioritas: jemari_token > token
 */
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

  // FIX: json di-await lebih dulu; ambil body.data (bukan response.data yang undefined)
  return body.data;
};

export const APPROVED_STATUS = 'SELESAI';

/**
 * Ambil detail work approval berdasarkan projectId.
 * GET /api/work-approvals/project/{projectId}
 */
export const fetchWorkApproval = async (projectId) => {
  const response = await fetch(`${WORK_APPROVALS_URL}/project/${projectId}`, {
    headers: getAuthHeaders(),
  });

  return handleResponse(response);
};

/**
 * Kirim persetujuan work approval (POST).
 * POST /api/work-approvals body: { projectId, note }
 */
export const submitWorkApproval = async (projectId, note) => {
  const response = await fetch(WORK_APPROVALS_URL, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...getAuthHeaders(),
    },
    body: JSON.stringify({ projectId, note }),
  });

  return handleResponse(response);
};

/**
 * Cek apakah proyek bisa disetujui.
 * Status proyek yang valid: BERJALAN. Setelah disetujui statusnya SELESAI.
 * @returns {Object} { canApprove: boolean, reason: string }
 */
export const canApprove = (projectStatus) => {
  if (projectStatus !== 'BERJALAN') {
    return {
      canApprove: false,
      reason: `Status proyek harus "BERJALAN" (saat ini: ${projectStatus})`,
    };
  }

  return { canApprove: true, reason: '' };
};