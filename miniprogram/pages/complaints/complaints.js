const api = require('../../utils/api')

const ROLE_LABELS = {
  STUDENT: '🎓 学生',
  RIDER: '🛵 配送员',
  MERCHANT: '🏪 商家',
  ADMIN: '🛡️ 管理员'
}
const TARGET_LABELS = {
  MERCHANT: '🏪 商家菜品',
  RIDER: '🛵 配送服务',
  PLATFORM: '📦 餐柜/平台'
}
const STATUS_LABELS = {
  PENDING: '待处理',
  PROCESSING: '处理中',
  RESOLVED: '已处理'
}

Page({
  data: {
    aiX: 300,
    aiY: 500,
    user: {},
    roleLabel: '',
    isHandler: false,
    showSubmitForm: false,
    canteens: [],
    canteenOptions: [{ id: 0, name: '不指定具体食堂' }],
    canteenIdx: 0,
    form: {
      targetType: 'MERCHANT',
      orderNo: '',
      title: '',
      content: ''
    },
    submitting: false,
    complaints: [],
    filteredList: [],
    statusFilter: 'ALL',
    typeFilter: 'ALL',
    replyMap: {}
  },

  async onShow() {
    const user = wx.getStorageSync('campus_user')
    if (!user) return wx.reLaunch({ url: '/pages/login/login' })
    const isHandler = ['MERCHANT', 'RIDER', 'ADMIN'].indexOf(user.role) !== -1
    this.setData({
      user,
      isHandler,
      roleLabel: ROLE_LABELS[user.role] || user.role
    })
    await Promise.all([this.loadCanteens(), this.loadComplaints()])
  },

  async loadCanteens() {
    try {
      const canteens = await api.canteens()
      const opts = [{ id: 0, name: '不指定具体食堂' }, ...(canteens || [])]
      this.setData({ canteens: canteens || [], canteenOptions: opts })
    } catch (e) {}
  },

  async loadComplaints() {
    try {
      const list = await api.complaints()
      const decorated = (list || []).map(item => ({
        ...item,
        targetLabel: TARGET_LABELS[item.target_type] || item.target_type,
        statusLabel: STATUS_LABELS[item.status] || item.status,
        repliedRoleLabel: ROLE_LABELS[item.replied_role] || ''
      }))
      this.setData({ complaints: decorated }, () => this.applyFilter())
    } catch (e) {}
  },

  applyFilter() {
    const { complaints, statusFilter, typeFilter } = this.data
    const filtered = (complaints || []).filter(item => {
      if (statusFilter !== 'ALL' && item.status !== statusFilter) return false
      if (typeFilter !== 'ALL' && item.target_type !== typeFilter) return false
      return true
    })
    this.setData({ filteredList: filtered })
  },

  toggleSubmitForm() {
    this.setData({ showSubmitForm: !this.data.showSubmitForm })
  },

  setTargetType(e) {
    this.setData({ 'form.targetType': e.currentTarget.dataset.type })
  },

  onCanteenChange(e) {
    this.setData({ canteenIdx: Number(e.detail.value) })
  },

  onInput(e) {
    const field = e.currentTarget.dataset.field
    this.setData({ [`form.${field}`]: e.detail.value })
  },

  setStatusFilter(e) {
    this.setData({ statusFilter: e.currentTarget.dataset.status }, () => this.applyFilter())
  },

  setTypeFilter(e) {
    this.setData({ typeFilter: e.currentTarget.dataset.type }, () => this.applyFilter())
  },

  async submitComplaint() {
    if (this.data.submitting) return
    const f = this.data.form
    if (!f.title.trim() || !f.content.trim()) {
      return wx.showToast({ title: '请填写投诉标题与详情', icon: 'none' })
    }
    const canteen = this.data.canteenOptions[this.data.canteenIdx]
    this.setData({ submitting: true })
    try {
      await api.createComplaint({
        targetType: f.targetType,
        canteenId: canteen && canteen.id > 0 ? canteen.id : null,
        orderNo: f.orderNo.trim(),
        title: f.title.trim(),
        content: f.content.trim()
      })
      wx.showToast({ title: '投诉已提交', icon: 'success' })
      this.setData({
        form: { targetType: 'MERCHANT', orderNo: '', title: '', content: '' },
        canteenIdx: 0,
        showSubmitForm: false
      })
      await this.loadComplaints()
    } catch (e) {
    } finally {
      this.setData({ submitting: false })
    }
  },

  onReplyInput(e) {
    const id = e.currentTarget.dataset.id
    this.setData({ [`replyMap.${id}`]: e.detail.value })
  },

  async handleItem(e) {
    const id = Number(e.currentTarget.dataset.id)
    const status = e.currentTarget.dataset.status
    const reply = (this.data.replyMap[id] || '').trim()
    if (status === 'RESOLVED' && !reply) {
      return wx.showToast({ title: '请输入处理回复内容', icon: 'none' })
    }
    try {
      await api.handleComplaint(id, { status, reply })
      wx.showToast({ title: status === 'RESOLVED' ? '已回复并办结' : '已标记处理中', icon: 'success' })
      this.setData({ [`replyMap.${id}`]: '' })
      await this.loadComplaints()
    } catch (e) {}
  },

  openAiAssistant() {
    wx.navigateTo({ url: '/pages/ai/ai' })
  }
})
