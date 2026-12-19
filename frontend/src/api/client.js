// Все запросы к бэкенду Spring Boot. В разработке Vite проксирует /api на localhost:8080.

async function request(path, options = {}) {
  const res = await fetch(`/api${path}`, options)
  if (res.status === 204) return null
  const text = await res.text()
  let body = null
  try { body = text ? JSON.parse(text) : null } catch { /* ответ не JSON — например, страница ошибки */ }
  if (!res.ok) throw new Error(body?.error || `Сервер ответил ошибкой ${res.status}. Попробуйте ещё раз.`)
  if (text && body === null) throw new Error('Сервер прислал неожиданный ответ')
  return body
}

const json = (method, body) => ({
  method,
  headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify(body),
})

export const api = {
  forecast: (params) => request('/forecast?' + new URLSearchParams(
    Object.entries(params).filter(([, v]) => v !== '' && v != null),
  )),
  analytics: (days = 30) => request(`/analytics?days=${days}`),
  products: () => request('/products'),
  createProduct: (p) => request('/products', json('POST', p)),
  updateProduct: (id, patch) => request(`/products/${id}`, json('PATCH', patch)),
  importFile: (file) => {
    const form = new FormData()
    form.append('file', file)
    return request('/import', { method: 'POST', body: form })
  },
  bags: () => request('/bags'),
  createBag: (bag) => request('/bags', json('POST', bag)),
  deleteBag: (id) => request(`/bags/${id}`, { method: 'DELETE' }),
  book: (id) => request(`/bags/${id}/book`, { method: 'POST' }),
  bookings: () => request('/bookings'),
  cancelBooking: (code) => request(`/bookings/${encodeURIComponent(code)}`, { method: 'DELETE' }),
  shiftReport: (date) => request('/shift-report' + (date ? `?date=${date}` : '')),
  submitShiftReport: (report) => request('/shift-report', json('PUT', report)),
  settings: () => request('/settings'),
  saveSettings: (s) => request('/settings', json('PUT', s)),
  settingsOptions: () => request('/settings/options'),
  weather: (date) => request('/weather' + (date ? `?date=${date}` : '')),
  templateColumns: () => request('/template/columns'),
  saveTemplateColumns: (cols) => request('/template/columns', json('PUT', cols.map(({ name, enabled }) => ({ name, enabled })))),
  resetTemplateColumns: () => request('/template/columns', { method: 'DELETE' }),
  templateUrl: '/api/import/template',
  sampleUrl: '/api/import/sample',
}
