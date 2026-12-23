const BASE = '/prod-api'

async function request(path, options = {}) {
  const token = localStorage.getItem('campus_token')
  const baseHeaders = options.body instanceof FormData ? {} : { 'Content-Type': 'application/json' }
  if (token) baseHeaders['Authorization'] = `Bearer ${token}`

  const res = await fetch(`${BASE}${path}`, {
    headers: { ...baseHeaders, ...(options.headers || {}) },
    ...options
  })
  const data = await res.json()
  if (data.code !== 200) {
    throw new Error(data.msg || '请求失败')
  }
  return data.data
}

export const api = {
  health: () => request('/health'),
  login: (payload) => request('/api/auth/login', { method: 'POST', body: JSON.stringify(payload) }),
  register: (payload) => request('/api/auth/register', { method: 'POST', body: JSON.stringify(payload) }),
  me: () => request('/api/auth/me'),
  updateProfile: (payload) => request('/api/auth/profile', { method: 'PUT', body: JSON.stringify(payload) }),
  logout: () => request('/api/auth/logout', { method: 'POST' }),
  dashboardStats: () => request('/api/dashboard/stats'),
  adminAnalytics: (params = {}) => {
    const qs = new URLSearchParams(Object.entries(params).filter(([, v]) => v !== '' && v != null)).toString()
    return request(`/api/admin/analytics${qs ? '?' + qs : ''}`)
  },
  adminUsers: (params = {}) => {
    const qs = new URLSearchParams(Object.entries(params).filter(([, v]) => v !== '' && v != null)).toString()
    return request(`/api/admin/users${qs ? '?' + qs : ''}`)
  },
  adminUpdateUser: (id, payload) => request(`/api/admin/users/${id}`, { method: 'PUT', body: JSON.stringify(payload) }),
  adminDeleteUser: (id) => request(`/api/admin/users/${id}`, { method: 'DELETE' }),
  universities: (city) => request(`/api/universities${city ? '?city=' + encodeURIComponent(city) : ''}`),
  suggestUniversities: (keyword) => request(`/api/universities/suggest?keyword=${encodeURIComponent(keyword || '')}`),
  createUniversity: (payload) => request('/api/universities', { method: 'POST', body: JSON.stringify(payload) }),
  canteens: (universityId) => request(`/api/canteens${universityId ? '?universityId=' + universityId : ''}`),
  createCanteen: (payload) => request('/api/canteens', { method: 'POST', body: JSON.stringify(payload) }),
  dishes: (params = {}) => {
    const qs = new URLSearchParams(Object.entries(params).filter(([, v]) => v !== '' && v != null)).toString()
    return request(`/api/dishes${qs ? '?' + qs : ''}`)
  },
  createDish: (payload) => request('/api/dishes', { method: 'POST', body: JSON.stringify(payload) }),
  deleteDish: (id) => request(`/api/dishes/${id}`, { method: 'DELETE' }),
  riders: () => request('/api/riders'),
  orders: (params = {}) => {
    const qs = new URLSearchParams(Object.entries(params).filter(([, v]) => v !== '' && v != null)).toString()
    return request(`/api/orders${qs ? '?' + qs : ''}`)
  },
  createOrder: (payload) => request('/api/orders', { method: 'POST', body: JSON.stringify(payload) }),
  updateOrderStatus: (id, payload) => request(`/api/orders/${id}/status`, { method: 'PUT', body: JSON.stringify(payload) }),
  reviews: (canteenId) => request(`/api/reviews${canteenId ? '?canteenId=' + canteenId : ''}`),
  createReview: (payload) => request('/api/reviews', { method: 'POST', body: JSON.stringify(payload) }),
  updateReview: (id, payload) => request(`/api/reviews/${id}`, { method: 'PUT', body: JSON.stringify(payload) }),
  deleteReview: (id) => request(`/api/reviews/${id}`, { method: 'DELETE' }),
  replyReview: (id, reply) => request(`/api/reviews/${id}/reply`, { method: 'PUT', body: JSON.stringify({ reply }) }),
  uploadFile: (file) => {
    const fd = new FormData()
    fd.append('file', file)
    return request('/api/upload', { method: 'POST', body: fd })
  },
  complaints: () => request('/api/complaints'),
  createComplaint: (payload) => request('/api/complaints', { method: 'POST', body: JSON.stringify(payload) }),
  handleComplaint: (id, payload) => request(`/api/complaints/${id}/handle`, { method: 'PUT', body: JSON.stringify(payload) }),
  aiChat: (prompt, history = []) => request('/api/ai/chat', { method: 'POST', body: JSON.stringify({ prompt, history }) }),
  aiReports: () => request('/api/ai/reports'),
  generateAiReport: () => request('/api/ai/reports/analyze', { method: 'POST' })
}
