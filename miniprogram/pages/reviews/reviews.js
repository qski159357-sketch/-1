const api = require('../../utils/api')

const STAR_LABELS = ['', '很差', '一般', '不错', '推荐', '超赞']

Page({
  data: {
    user: {},
    canteens: [],
    canteenIdx: 0,
    reviews: [],
    stars: [1, 2, 3, 4, 5],
    starLabels: STAR_LABELS,
    rating: 5,
    tasteScore: 5,
    deliveryScore: 5,
    content: '',
    replyMap: {},
    // 本人评论修改状态
    editingId: null,
    editRating: 5,
    editTaste: 5,
    editDelivery: 5,
    editContent: ''
  },

  async onShow() {
    const user = wx.getStorageSync('campus_user')
    if (!user) return wx.reLaunch({ url: '/pages/login/login' })
    this.setData({ user })
    await this.loadData()
  },

  async loadData() {
    try {
      const [canteens, rawReviews] = await Promise.all([api.canteens(), api.reviews()])
      const uid = Number(this.data.user.id || 0)
      const isAdmin = this.data.user.role === 'ADMIN'
      const reviews = (rawReviews || []).map(r => {
        const score = Math.max(1, Math.min(5, Number(r.rating || 5)))
        return {
          ...r,
          starsText: '★'.repeat(score) + '☆'.repeat(5 - score),
          isMine: isAdmin || Number(r.user_id) === uid
        }
      })
      this.setData({ canteens, reviews })
    } catch (e) {}
  },

  onCanteenChange(e) { this.setData({ canteenIdx: Number(e.detail.value) }) },
  onInput(e) { this.setData({ content: e.detail.value }) },
  setStar(e) {
    const { field, score } = e.currentTarget.dataset
    this.setData({ [field]: Number(score) })
  },

  // 开始/取消/保存修改本人评论
  startEdit(e) {
    const r = e.currentTarget.dataset.review
    this.setData({
      editingId: r.id,
      editRating: Number(r.rating || 5),
      editTaste: Number(r.taste_score || r.rating || 5),
      editDelivery: Number(r.delivery_score || r.rating || 5),
      editContent: r.content || ''
    })
  },
  cancelEdit() { this.setData({ editingId: null }) },
  onEditInput(e) { this.setData({ editContent: e.detail.value }) },
  async saveEdit() {
    const text = (this.data.editContent || '').trim()
    if (!text) return wx.showToast({ title: '点评内容不能为空', icon: 'none' })
    try {
      await api.updateReview(this.data.editingId, {
        rating: this.data.editRating,
        tasteScore: this.data.editTaste,
        deliveryScore: this.data.editDelivery,
        content: text
      })
      this.setData({ editingId: null })
      wx.showToast({ title: '评论修改成功', icon: 'success' })
      await this.loadData()
    } catch (e) {}
  },

  deleteMyReview(e) {
    const id = e.currentTarget.dataset.id
    wx.showModal({
      title: '确认删除',
      content: '确定要删除这条评论吗？',
      success: async (res) => {
        if (res.confirm) {
          try {
            await api.deleteReview(id)
            wx.showToast({ title: '评论已删除', icon: 'success' })
            await this.loadData()
          } catch (err) {}
        }
      }
    })
  },

  onReplyInput(e) {
    const id = e.currentTarget.dataset.id
    this.setData({ [`replyMap.${id}`]: e.detail.value })
  },
  async submitReply(e) {
    const id = e.currentTarget.dataset.id
    const text = (this.data.replyMap[id] || '').trim()
    if (!text) return wx.showToast({ title: '请输入回复内容', icon: 'none' })
    try {
      await api.replyReview(id, text)
      wx.showToast({ title: '回复已保存', icon: 'success' })
      await this.loadData()
    } catch (err) {}
  },

  async submitReview() {
    const c = this.data.canteens[this.data.canteenIdx]
    if (!c || !this.data.content.trim()) return wx.showToast({ title: '请输入点评内容', icon: 'none' })
    try {
      await api.createReview({
        canteenId: c.id,
        userId: this.data.user.id,
        userNickname: this.data.user.nickname,
        rating: this.data.rating,
        tasteScore: this.data.tasteScore,
        deliveryScore: this.data.deliveryScore,
        content: this.data.content
      })
      this.setData({ content: '', rating: 5, tasteScore: 5, deliveryScore: 5 })
      wx.showToast({ title: '点评发布成功', icon: 'success' })
      await this.loadData()
    } catch (e) {}
  }
})
