import { apiRequest } from './client.js';

export function listContacts({ search = '', page = 0, size = 10 } = {}) {
  const params = new URLSearchParams({ page: String(page), size: String(size) });
  if (search.trim()) {
    params.set('search', search.trim());
  }
  return apiRequest(`/api/contacts?${params.toString()}`);
}

export function getContact(id) {
  return apiRequest(`/api/contacts/${encodeURIComponent(id)}`);
}

export function createContact(contact) {
  return apiRequest('/api/contacts', { method: 'POST', body: contact });
}

export function updateContact(id, contact) {
  return apiRequest(`/api/contacts/${encodeURIComponent(id)}`, { method: 'PUT', body: contact });
}

export function deleteContact(id) {
  return apiRequest(`/api/contacts/${encodeURIComponent(id)}`, { method: 'DELETE' });
}