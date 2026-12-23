const api = require('../../utils/api')
const app = getApp()

const ROLE_LABELS = {
  STUDENT: '🎓 学生',
  RIDER: '🛵 配送员',
  MERCHANT: '🏪 商家',
  ADMIN: '🛡️ 管理员'
}

Page({
  data: {
    user: {},
    roleLabel: '🎓 学生',
    universities: [],
    univIdx: 0,
    form: {
      nickname: '',
      studentNo: '',
      phone: '',
      dormAddress: '',
      shopName: '',
      shopImageUrl: '',
      shopImagePreview: '',
      avatarUrl: '',
      avatarPreview: '',
      newPassword: ''
    },
    showPwd: false,
    saving: false,
    adminUsers: [],
    filteredAdminUsers: [],
    adminRoleFilter: 'ALL',
    adminKeyword: '',
    roleOptions: [
      { code: 'STUDENT', label: '🎓 学生' },
      { code: 'RIDER', label: '🛵 配送员' },
      { code: 'MERCHANT', label: '🏪 商家' },
      { code: 'ADMIN', label: '🛡️ 管理员' }
    ],
    editingUser: null,
    editRoleIdx: 0,
    editUnivIdx: 0,
    editForm: {
      nickname: '',
      studentNo: '',
      phone: '',
      dormAddress: '',
      shopName: '',
      newPassword: ''
    },
    // 管理员接入新高校（高校地理大数据联想）
    newUniv: {
      name: '',
      shortName: '',
      city: '哈尔滨',
      district: '南岗区',
      address: ''
    },
    univSuggestions: [],
    univAddressChoices: [],
    univSuggestLoading: false,
    addingUniv: false
  },

  async onShow() {
    const cached = wx.getStorageSync('campus_user')
    if (!cached) return wx.reLaunch({ url: '/pages/login/login' })

    try {
      const [univs, freshUser] = await Promise.all([
        api.universities(),
        api.me().catch(() => cached)
      ])
      const u = freshUser || cached
      wx.setStorageSync('campus_user', u)
      app.globalData.user = u

      let univIdx = 0
      if (u.university_id && univs && univs.length) {
        const found = univs.findIndex(x => Number(x.id) === Number(u.university_id))
        if (found >= 0) univIdx = found
      }

      this.setData({
        user: u,
        roleLabel: ROLE_LABELS[u.role] || u.role,
        universities: univs || [],
        univIdx,
        form: {
          nickname: u.nickname || '',
          studentNo: u.student_no || '',
          phone: u.phone || '',
          dormAddress: u.dorm_address || '',
          shopName: u.shop_name || '',
          shopImageUrl: u.shop_image_url || '',
          shopImagePreview: u.shop_image_url ? api.resolveImg(u.shop_image_url) : '',
          avatarUrl: u.avatar_url || '',
          avatarPreview: u.avatar_url ? api.resolveImg(u.avatar_url) : '',
          newPassword: ''
        }
      })
      if (u.role === 'ADMIN') {
        this.loadAdminUsers()
      }
    } catch (e) {}
  },

  async loadAdminUsers() {
    try {
      const list = await api.adminUsers()
      const decorated = (list || []).map(item => ({
        ...item,
        avatarFullUrl: item.avatar_url ? api.resolveImg(item.avatar_url) : '',
        initial: (item.nickname || item.username || '?')[0],
        roleText: ROLE_LABELS[item.role] || item.role
      }))
      this.setData({ adminUsers: decorated }, () => this.applyAdminFilter())
    } catch (e) {}
  },

  setAdminRoleFilter(e) {
    this.setData({ adminRoleFilter: e.currentTarget.dataset.role }, () => this.applyAdminFilter())
  },

  onAdminSearch(e) {
    this.setData({ adminKeyword: e.detail.value }, () => this.applyAdminFilter())
  },

  applyAdminFilter() {
    const role = this.data.adminRoleFilter
    const kw = (this.data.adminKeyword || '').trim().toLowerCase()
    const filtered = (this.data.adminUsers || []).filter(u => {
      if (role !== 'ALL' && u.role !== role) return false
      if (kw) {
        const hay = [u.username, u.nickname, u.student_no, u.phone, u.dorm_address, u.shop_name, u.university_name]
          .filter(Boolean).join(' ').toLowerCase()
        if (hay.indexOf(kw) === -1) return false
      }
      return true
    })
    this.setData({ filteredAdminUsers: filtered })
  },

  noop() {},

  openAdminEdit(e) {
    const id = Number(e.currentTarget.dataset.id)
    const target = (this.data.adminUsers || []).find(u => Number(u.id) === id)
    if (!target) return
    const roleIdx = Math.max(0, this.data.roleOptions.findIndex(r => r.code === target.role))
    const univIdx = Math.max(0, (this.data.universities || []).findIndex(x => Number(x.id) === Number(target.university_id)))
    this.setData({
      editingUser: target,
      editRoleIdx: roleIdx,
      editUnivIdx: univIdx,
      editForm: {
        nickname: target.nickname || '',
        studentNo: target.student_no || '',
        phone: target.phone || '',
        dormAddress: target.dorm_address || '',
        shopName: target.shop_name || '',
        newPassword: ''
      }
    })
  },

  closeAdminEdit() {
    this.setData({ editingUser: null })
  },

  onEditInput(e) {
    const field = e.currentTarget.dataset.field
    this.setData({ [`editForm.${field}`]: e.detail.value })
  },

  onEditRoleChange(e) {
    this.setData({ editRoleIdx: Number(e.detail.value) })
  },

  onEditUnivChange(e) {
    this.setData({ editUnivIdx: Number(e.detail.value) })
  },

  async saveAdminEdit() {
    const target = this.data.editingUser
    if (!target) return
    const f = this.data.editForm
    const roleObj = this.data.roleOptions[this.data.editRoleIdx]
    const univObj = this.data.universities[this.data.editUnivIdx]
    try {
      await api.adminUpdateUser(target.id, {
        nickname: f.nickname.trim(),
        role: roleObj ? roleObj.code : target.role,
        universityId: univObj ? univObj.id : target.university_id,
        studentNo: f.studentNo.trim(),
        phone: f.phone.trim(),
        dormAddress: f.dormAddress.trim(),
        shopName: f.shopName.trim(),
        newPassword: f.newPassword.trim()
      })
      wx.showToast({ title: '用户信息已更新', icon: 'success' })
      this.setData({ editingUser: null })
      this.loadAdminUsers()
    } catch (e) {}
  },

  deleteAdminUser(e) {
    const id = Number(e.currentTarget.dataset.id)
    const name = e.currentTarget.dataset.name || '该用户'
    wx.showModal({
      title: '确认删除用户',
      content: `确定要删除用户「${name}」吗？此操作不可撤销。`,
      confirmColor: '#dc2626',
      success: async (res) => {
        if (res.confirm) {
          try {
            await api.adminDeleteUser(id)
            wx.showToast({ title: '已删除用户', icon: 'success' })
            this.loadAdminUsers()
          } catch (err) {}
        }
      }
    })
  },

  openAnalyticsPage() {
    wx.navigateTo({ url: '/pages/analytics/analytics' })
  },

  onNewUnivInput(e) {
    const field = e.currentTarget.dataset.field
    this.setData({ [`newUniv.${field}`]: e.detail.value })
  },

  onNewUnivNameInput(e) {
    const val = e.detail.value
    this.setData({ 'newUniv.name': val })
    if (this._univTimer) clearTimeout(this._univTimer)
    const kw = (val || '').trim()
    if (!kw) {
      this.setData({ univSuggestions: [], univAddressChoices: [], univSuggestLoading: false })
      return
    }
    this._univTimer = setTimeout(async () => {
      this.setData({ univSuggestLoading: true })
      try {
        const list = await api.suggestUniversities(kw)
        this.setData({
          univSuggestions: list || [],
          univAddressChoices: (list || []).slice(0, 6)
        })
      } catch (err) {
        this.setData({ univSuggestions: [] })
      } finally {
        this.setData({ univSuggestLoading: false })
      }
    }, 250)
  },

  closeUnivSuggestions() {
    this.setData({ univSuggestions: [] })
  },

  applyUnivSuggestion(e) {
    const idx = Number(e.currentTarget.dataset.idx)
    const s = (this.data.univSuggestions || [])[idx]
    if (!s) return
    const sameSchool = (this.data.univSuggestions || []).filter(x => x.name === s.name)
    this.setData({
      'newUniv.name': s.name || this.data.newUniv.name,
      'newUniv.shortName': s.shortName || this.data.newUniv.shortName,
      'newUniv.city': s.city || this.data.newUniv.city,
      'newUniv.district': s.district || this.data.newUniv.district,
      'newUniv.address': s.address || this.data.newUniv.address,
      univAddressChoices: sameSchool.length > 1 ? sameSchool : [s],
      univSuggestions: []
    })
  },

  pickUnivAddress(e) {
    const idx = Number(e.currentTarget.dataset.idx)
    const s = (this.data.univAddressChoices || [])[idx]
    if (!s) return
    this.setData({
      'newUniv.name': s.name || this.data.newUniv.name,
      'newUniv.shortName': s.shortName || this.data.newUniv.shortName,
      'newUniv.city': s.city || this.data.newUniv.city,
      'newUniv.district': s.district || this.data.newUniv.district,
      'newUniv.address': s.address || this.data.newUniv.address
    })
  },

  async submitNewUniversity() {
    if (this.data.addingUniv) return
    const f = this.data.newUniv
    if (!f.name.trim()) return wx.showToast({ title: '请输入高校全称', icon: 'none' })
    this.setData({ addingUniv: true })
    try {
      await api.createUniversity({
        name: f.name.trim(),
        shortName: f.shortName.trim(),
        city: f.city.trim() || '哈尔滨',
        district: f.district.trim(),
        address: f.address.trim()
      })
      wx.showToast({ title: `已接入 ${f.name.trim()}`, icon: 'success' })
      const univs = await api.universities().catch(() => this.data.universities)
      this.setData({
        universities: univs || this.data.universities,
        newUniv: { name: '', shortName: '', city: '哈尔滨', district: '南岗区', address: '' },
        univSuggestions: [],
        univAddressChoices: []
      })
    } catch (e) {
    } finally {
      this.setData({ addingUniv: false })
    }
  },

  onUnivChange(e) {
    this.setData({ univIdx: Number(e.detail.value) })
  },

  onInput(e) {
    const field = e.currentTarget.dataset.field
    this.setData({ [`form.${field}`]: e.detail.value })
  },

  toggleShowPwd() {
    this.setData({ showPwd: !this.data.showPwd })
  },

  chooseAvatar() {
    wx.chooseMedia({
      count: 1,
      mediaType: ['image'],
      sourceType: ['album', 'camera'],
      success: async (res) => {
        const tempPath = res.tempFiles[0].tempFilePath
        wx.showLoading({ title: '上传头像中...' })
        try {
          const uploaded = await api.uploadFile(tempPath)
          this.setData({
            'form.avatarUrl': uploaded.url,
            'form.avatarPreview': uploaded.fullUrl
          })
          wx.showToast({ title: '头像已更新，请点击保存', icon: 'none' })
        } catch (e) {
        } finally {
          wx.hideLoading()
        }
      }
    })
  },

  chooseShopImage() {
    wx.chooseMedia({
      count: 1,
      mediaType: ['image'],
      sourceType: ['album', 'camera'],
      success: async (res) => {
        const tempPath = res.tempFiles[0].tempFilePath
        wx.showLoading({ title: '上传店铺图中...' })
        try {
          const uploaded = await api.uploadFile(tempPath)
          this.setData({
            'form.shopImageUrl': uploaded.url,
            'form.shopImagePreview': uploaded.fullUrl
          })
          wx.showToast({ title: '店铺图上传成功', icon: 'success' })
        } catch (e) {
        } finally {
          wx.hideLoading()
        }
      }
    })
  },

  async saveProfile() {
    if (this.data.saving) return
    const f = this.data.form
    const univ = this.data.universities[this.data.univIdx]
    if (!f.nickname.trim()) return wx.showToast({ title: '姓名不能为空', icon: 'none' })
    if (f.newPassword && f.newPassword.trim().length < 4) {
      return wx.showToast({ title: '新密码长度不能少于 4 位', icon: 'none' })
    }

    this.setData({ saving: true })
    try {
      const updated = await api.updateProfile({
        universityId: univ ? univ.id : this.data.user.university_id,
        nickname: f.nickname.trim(),
        studentNo: f.studentNo.trim(),
        phone: f.phone.trim(),
        dormAddress: f.dormAddress.trim(),
        shopName: f.shopName.trim(),
        shopImageUrl: f.shopImageUrl,
        avatarUrl: f.avatarUrl,
        newPassword: f.newPassword.trim()
      })
      wx.setStorageSync('campus_user', updated)
      app.globalData.user = updated
      this.setData({
        user: updated,
        'form.newPassword': ''
      })
      wx.showToast({
        title: f.newPassword.trim() ? '信息与密码已修改' : '个人信息已保存',
        icon: 'success'
      })
    } catch (e) {
    } finally {
      this.setData({ saving: false })
    }
  },

  logout() {
    wx.showModal({
      title: '切换账号 / 退出登录',
      content: '确定要退出当前账号并返回登录页吗？',
      success: (res) => {
        if (res.confirm) {
          wx.removeStorageSync('campus_token')
          wx.removeStorageSync('campus_user')
          app.globalData.user = null
          wx.reLaunch({ url: '/pages/login/login' })
        }
      }
    })
  }
})
