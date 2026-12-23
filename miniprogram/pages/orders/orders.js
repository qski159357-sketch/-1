const api = require('../../utils/api')

Page({
  data: {
    user: {},
    orders: [],
    filteredOrders: [],
    activeFilter: 'ALL',
    filters: [
      { code: 'ALL', label: '全部' },
      { code: 'POOL', label: '待抢单/制作' },
      { code: 'DELIVERING', label: '配送中' },
      { code: 'COMPLETED', label: '已送达' }
    ],
    statusMap: { PENDING: '待接单', PREPARING: '制作中', DELIVERING: '配送中', COMPLETED: '已送达', CANCELLED: '已取消' }
  },
  async onShow() {
    const user = wx.getStorageSync('campus_user')
    if (!user) return wx.reLaunch({ url: '/pages/login/login' })
    this.setData({ user })
    await this.loadOrders()
  },
  async loadOrders() {
    try {
      const orders = await api.orders()
      this.setData({ orders })
      this.applyFilter(this.data.activeFilter)
    } catch (e) {}
  },
  setFilter(e) {
    this.applyFilter(e.currentTarget.dataset.code)
  },
  applyFilter(code) {
    const all = this.data.orders
    let filtered = all
    if (code === 'POOL') filtered = all.filter(o => o.status === 'PENDING' || o.status === 'PREPARING')
    else if (code !== 'ALL') filtered = all.filter(o => o.status === code)
    this.setData({ activeFilter: code, filteredOrders: filtered })
  },
  async acceptOrder(e) {
    const id = e.currentTarget.dataset.id
    const rid = this.data.user.rider_id || 1
    await api.updateOrderStatus(id, { status: 'DELIVERING', riderId: rid })
    wx.showToast({ title: '已抢单开始配送', icon: 'success' })
    await this.loadOrders()
  },
  async changeStatus(e) {
    const { id, status } = e.currentTarget.dataset
    await api.updateOrderStatus(id, { status })
    wx.showToast({ title: '订单状态已更新', icon: 'success' })
    await this.loadOrders()
  }
})
