import axios from 'axios';

export const BACKEND_URL = import.meta.env.VITE_BACKEND_URL || 'http://localhost:8080';

// All API calls go through the Vite proxy (/api -> :8080), so cookies are same-origin.
// axios automatically copies the XSRF-TOKEN cookie into the X-XSRF-TOKEN header (CSRF protection).
const client = axios.create({
  baseURL: '/api',
  withCredentials: true,
  xsrfCookieName: 'XSRF-TOKEN',
  xsrfHeaderName: 'X-XSRF-TOKEN',
});

/** Turns any axios error into { status, message, fieldErrors } for display. */
export function toApiError(error) {
  if (!error.response) {
    return { status: 0, message: 'Cannot reach the server. Is the Spring Boot backend running on port 8080?', fieldErrors: {} };
  }
  const data = error.response.data || {};
  return {
    status: error.response.status,
    message: data.message || `Request failed (${error.response.status})`,
    fieldErrors: data.fieldErrors || {},
  };
}

export const api = {
  me: () => client.get('/auth/me').then((r) => r.data),
  logout: () => client.post('/auth/logout'),
  searchGraduates: (year, name) => client.get('/students/graduates', { params: { year, name } }).then((r) => r.data),
  getStudent: (id) => client.get(`/students/${id}`).then((r) => r.data),
  getOrganisations: () => client.get('/organisations').then((r) => r.data),
  registerAlumni: (payload) => client.post('/alumni', payload).then((r) => r.data),
  myProfile: () => client.get('/alumni/me').then((r) => r.data),
  getAlumni: (id) => client.get(`/alumni/${id}`).then((r) => r.data),
  adminListAlumni: () => client.get('/admin/alumni').then((r) => r.data),
  adminDeleteAlumni: (id) => client.delete(`/admin/alumni/${id}`),
};
