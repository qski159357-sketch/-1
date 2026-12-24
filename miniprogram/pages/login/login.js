const api = require('../../utils/api')
const app = getApp()

Page({
  data: {
    mode: 'login',
    roles: [
      { code: 'STUDENT', label: '学生', icon: '🎓', u: 'student', p: '123456' },
      { code: 'RIDER', label: '配送员', icon: '🛵', u: 'rider', p: '123456' },
      { code: 'MERCHANT', label: '商家', icon: '🏪', u: 'merchant', p: '123456' },
      { code: 'ADMIN', label: '管理员', icon: '🛡️', u: 'admin', p: 'admin123' }
    ],
    regRoles: [
      { code: 'STUDENT', label: '🎓 学生' },
      { code: 'RIDER', label: '🛵 配送员' },
      { code: 'MERCHANT', label: '🏪 商家' }
    ],
    regRoleIdx: 0,
    universities: [],
    univIdx: 0,
    loginRole: 'STUDENT',
    username: 'student',
    password: '123456',
    studentNo: '',
    nickname: '',
    phone: '',
    dormAddress: '',
    shopName: '',
    shopImageUrl: '',
    shopImagePreview: '',
    avatarUrl: '',
    avatarPreview: ''
  },
  async onLoad() {
    try {
      const list = await api.universities()
      this.setData({ universities: list })
    } catch (e) {}
  },
  setMode(e) { this.setData({ mode: e.currentTarget.dataset.mode }) },
  pickRole(e) {
    const r = this.data.roles[e.currentTarget.dataset.idx]
    this.setData({ loginRole: r.code, username: r.u, password: r.p })
  },
  onRegRoleChange(e) { this.setData({ regRoleIdx: Number(e.detail.value) }) },
  onUnivChange(e) { this.setData({ univIdx: Number(e.detail.value) }) },
  onInput(e) { this.setData({ [e.currentTarget.dataset.field]: e.detail.value }) },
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
            avatarUrl: uploaded.url,
            avatarPreview: uploaded.fullUrl
          })
          wx.showToast({ title: '头像上传成功', icon: 'success' })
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
            shopImageUrl: uploaded.url,
            shopImagePreview: uploaded.fullUrl
          })
          wx.showToast({ title: '店铺图片上传成功', icon: 'success' })
        } catch (e) {
        } finally {
          wx.hideLoading()
        }
      }
    })
  },
  async doLogin() {
    try {
      const res = await api.login({
        role: this.data.loginRole,
        username: this.data.username,
        password: this.data.password
      })
      wx.setStorageSync('campus_token', res.token)
      wx.setStorageSync('campus_user', res.user)
      app.globalData.user = res.user
      wx.showToast({ title: `欢迎 ${res.user.nickname}`, icon: 'success' })
      wx.switchTab({ url: '/pages/index/index' })
    } catch (e) {}
  },
  isValidChinesePhone(phone) {
    const s = String(phone || '').trim()
    if (!/^1(3[0-9]|4[01456879]|5[0-35-9]|6[2567]|7[0-8]|8[0-9]|9[0-35-9])\d{8}$/.test(s)) return false
    const tail = s.slice(3)
    if (/^(\d)\1{7}$/.test(tail)) return false
    if (['12345678', '87654321', '00138000', '00000001'].includes(tail)) return false
    return true
  },
  async doRegister() {
    const univ = this.data.universities[this.data.univIdx]
    const role = this.data.regRoles[this.data.regRoleIdx].code
    if (!univ) return wx.showToast({ title: '请先选择学校', icon: 'none' })
    if (!this.isValidChinesePhone(this.data.phone)) {
      return wx.showToast({ title: '请输入真实有效的11位手机号', icon: 'none' })
    }
    try {
      await api.register({
        role,
        universityId: univ.id,
        studentNo: this.data.studentNo,
        nickname: this.data.nickname,
        username: this.data.username,
        password: this.data.password,
        phone: String(this.data.phone || '').trim(),
        dormAddress: this.data.dormAddress,
        shopName: this.data.shopName,
        shopImageUrl: this.data.shopImageUrl,
        avatarUrl: this.data.avatarUrl
      })
      this.setData({ loginRole: role })
      await this.doLogin()
    } catch (e) {}
  }
})
