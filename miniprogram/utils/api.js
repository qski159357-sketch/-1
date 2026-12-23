const app = getApp()

function request(path, method = 'GET', data = {}) {
  const token = wx.getStorageSync('campus_token') || ''
  return new Promise((resolve, reject) => {
    wx.request({
      url: `${app.globalData.baseUrl}${path}`,
      method,
      data,
      header: {
        'Content-Type': 'application/json',
        ...(token ? { Authorization: `Bearer ${token}` } : {})
      },
      success(res) {
        if (res.data && res.data.code === 200) {
          resolve(res.data.data)
        } else {
          const msg = (res.data && res.data.msg) || '请求失败'
          if (msg.indexOf('涉嫌违规词汇') !== -1) {
            wx.showModal({
              title: '违规词拦截提示',
              content: msg,
              showCancel: false,
              confirmText: '我知道了'
            })
          } else {
            wx.showToast({ title: msg, icon: 'none', duration: 2500 })
          }
          reject(new Error(msg))
        }
      },
      fail(err) {
        wx.showToast({ title: '网络异常，请检查不校验合法域名设置', icon: 'none' })
        reject(err)
      }
    })
  })
}

function resolveImg(url) {
  if (!url) return ''
  if (url.startsWith('http://') || url.startsWith('https://')) return url
  const origin = app.globalData.baseUrl.replace(/\/prod-api\/?$/, '')
  return `${origin}${url.startsWith('/') ? '' : '/'}${url}`
}

function uploadFile(filePath) {
  const token = wx.getStorageSync('campus_token') || ''
  return new Promise((resolve, reject) => {
    wx.uploadFile({
      url: `${app.globalData.baseUrl}/api/upload`,
      filePath,
      name: 'file',
      header: token ? { Authorization: `Bearer ${token}` } : {},
      success(res) {
        try {
          const parsed = JSON.parse(res.data)
          if (parsed.code === 200) {
            resolve({ ...parsed.data, fullUrl: resolveImg(parsed.data.url) })
          } else {
            wx.showToast({ title: parsed.msg || '上传失败', icon: 'none' })
            reject(new Error(parsed.msg || '上传失败'))
          }
        } catch (e) {
          wx.showToast({ title: '上传响应解析失败', icon: 'none' })
          reject(e)
        }
      },
      fail(err) {
        wx.showToast({ title: '图片上传失败', icon: 'none' })
        reject(err)
      }
    })
  })
}

module.exports = {
  resolveImg,
  uploadFile,
  universities: () => request('/api/universities'),
  suggestUniversities: (keyword) => request(`/api/universities/suggest?keyword=${encodeURIComponent(keyword || '')}`),
  createUniversity: (data) => request('/api/universities', 'POST', data),
  login: (data) => request('/api/auth/login', 'POST', data),
  register: (data) => request('/api/auth/register', 'POST', data),
  me: () => request('/api/auth/me'),
  updateProfile: (data) => request('/api/auth/profile', 'PUT', data),
  adminUsers: () => request('/api/admin/users'),
  adminUpdateUser: (id, data) => request(`/api/admin/users/${id}`, 'PUT', data),
  adminDeleteUser: (id) => request(`/api/admin/users/${id}`, 'DELETE'),
  adminAnalytics: (params = {}) => {
    const qs = Object.keys(params)
      .filter(k => params[k] !== '' && params[k] != null && params[k] !== 0)
      .map(k => `${encodeURIComponent(k)}=${encodeURIComponent(params[k])}`)
      .join('&')
    return request(`/api/admin/analytics${qs ? '?' + qs : ''}`)
  },
  canteens: () => request('/api/canteens'),
  dishes: (canteenId) => request(`/api/dishes${canteenId ? '?canteenId=' + canteenId : ''}`),
  createDish: (data) => request('/api/dishes', 'POST', data),
  deleteDish: (id) => request(`/api/dishes/${id}`, 'DELETE'),
  orders: () => request('/api/orders'),
  createOrder: (data) => request('/api/orders', 'POST', data),
  updateOrderStatus: (id, data) => request(`/api/orders/${id}/status`, 'PUT', data),
  reviews: () => request('/api/reviews'),
  createReview: (data) => request('/api/reviews', 'POST', data),
  updateReview: (id, data) => request(`/api/reviews/${id}`, 'PUT', data),
  deleteReview: (id) => request(`/api/reviews/${id}`, 'DELETE'),
  replyReview: (id, reply) => request(`/api/reviews/${id}/reply`, 'PUT', { reply }),
  complaints: () => request('/api/complaints'),
  createComplaint: (data) => request('/api/complaints', 'POST', data),
  handleComplaint: (id, data) => request(`/api/complaints/${id}/handle`, 'PUT', data),
  aiChat: (prompt, history = []) => request('/api/ai/chat', 'POST', { prompt, history })
}
