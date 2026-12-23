const api = require('../../utils/api')

const STAR_LABELS = ['', '很差', '一般', '不错', '推荐', '超赞']

Page({
  data: {
    user: {},
    pageTab: 'menu', // menu | reviews
    stallName: '',
    stallImageUrl: '',
    canteen: null,
    sideTabs: ['全部菜品'],
    activeTab: '全部菜品',
    allDishes: [],
    visibleDishes: [],
    deliveryType: 'DELIVERY', // DELIVERY | PICKUP
    cartMap: {}, // { [dishId]: quantity }
    cartCount: 0,
    cartTotal: '0.00',
    deliveryFee: '2.00',
    // 档口点评状态
    reviews: [],
    stars: [1, 2, 3, 4, 5],
    starLabels: STAR_LABELS,
    rating: 5,
    tasteScore: 5,
    deliveryScore: 5,
    reviewContent: '',
    replyMap: {},
    editingReviewId: null,
    editRating: 5,
    editTaste: 5,
    editDelivery: 5,
    editReviewContent: ''
  },

  async onLoad(options) {
    const user = wx.getStorageSync('campus_user') || {}
    const cachedStall = wx.getStorageSync('campus_selected_stall')
    const cid = Number(options.canteenId || options.id || (cachedStall && cachedStall.canteenId) || 0)
    const stallName = options.stall
      ? decodeURIComponent(options.stall)
      : ((cachedStall && cachedStall.stallName) || '')
    const initialTab = options.tab === 'reviews' ? 'reviews' : 'menu'

    this.setData({
      user,
      pageTab: initialTab,
      stallName,
      stallImageUrl: (cachedStall && (cachedStall.stallImageUrl || cachedStall.coverImg)) || ''
    })
    if (stallName) {
      wx.setNavigationBarTitle({ title: stallName })
    }

    try {
      const [canteens, dishes] = await Promise.all([
        api.canteens(),
        api.dishes(cid || null)
      ])
      const canteen = (canteens || []).find(c => Number(c.id) === cid) || (canteens && canteens[0]) || null
      if (!stallName && canteen) {
        wx.setNavigationBarTitle({ title: canteen.name || '档口点餐' })
      }

      let filtered = (dishes || []).map(d => ({
        ...d,
        fullImageUrl: api.resolveImg(d.image_url),
        stallFullImageUrl: d.stall_image_url ? api.resolveImg(d.stall_image_url) : '',
        priceStr: Number(d.price || 0).toFixed(2),
        shopName: (d.stall_name || '特色档口').trim(),
        shopSub: d.canteen_name || (canteen && canteen.name) || '本校食堂',
        displayPrice: Number(d.price || 0).toFixed(2),
        origPriceStr: Number(d.price || 0).toFixed(2)
      }))

      if (stallName) {
        filtered = filtered.filter(d => d.shopName === stallName)
      }

      const stallImg = (filtered.find(d => d.stallFullImageUrl) || {}).stallFullImageUrl || this.data.stallImageUrl

      // 商家档口模式下左侧按菜品分类展示；整食堂模式下按档口展示
      const tabValues = stallName
        ? Array.from(new Set(filtered.map(d => d.category || '招牌美食')))
        : Array.from(new Set(filtered.map(d => d.shopName || '特色档口')))
      const sideTabs = ['全部菜品', ...tabValues]

      this.setData({
        canteen,
        stallImageUrl: stallImg,
        sideTabs,
        activeTab: '全部菜品',
        allDishes: filtered,
        deliveryFee: Number((canteen && canteen.delivery_fee) || 2).toFixed(2)
      })
      this.filterDishes()
      this.loadReviews()
    } catch (e) {}
  },

  switchPageTab(e) {
    const tab = e.currentTarget.dataset.tab
    this.setData({ pageTab: tab })
    if (tab === 'reviews') {
      this.loadReviews()
    }
  },

  async loadReviews() {
    try {
      const all = await api.reviews()
      const cid = this.data.canteen ? Number(this.data.canteen.id) : 0
      const uid = Number(this.data.user.id || 0)
      const isAdmin = this.data.user.role === 'ADMIN'
      const list = (all || [])
        .filter(r => !cid || Number(r.canteen_id) === cid)
        .map(r => {
          const score = Math.max(1, Math.min(5, Number(r.rating || 5)))
          return {
            ...r,
            starsText: '★'.repeat(score) + '☆'.repeat(5 - score),
            isMine: isAdmin || Number(r.user_id) === uid
          }
        })
      this.setData({ reviews: list })
    } catch (e) {}
  },

  setStar(e) {
    const { field, score } = e.currentTarget.dataset
    this.setData({ [field]: Number(score) })
  },

  onReviewInput(e) {
    this.setData({ reviewContent: e.detail.value })
  },

  async submitReview() {
    const canteen = this.data.canteen
    const rawText = (this.data.reviewContent || '').trim()
    if (!canteen || !rawText) return wx.showToast({ title: '请输入点评内容', icon: 'none' })
    const prefix = this.data.stallName ? `【${this.data.stallName}】` : ''
    const content = rawText.startsWith('【') ? rawText : `${prefix}${rawText}`
    try {
      await api.createReview({
        canteenId: canteen.id,
        userId: this.data.user.id,
        userNickname: this.data.user.nickname,
        rating: this.data.rating,
        tasteScore: this.data.tasteScore,
        deliveryScore: this.data.deliveryScore,
        content
      })
      this.setData({ reviewContent: '', rating: 5, tasteScore: 5, deliveryScore: 5 })
      wx.showToast({ title: '点评发布成功', icon: 'success' })
      await this.loadReviews()
    } catch (e) {}
  },

  startEditReview(e) {
    const r = e.currentTarget.dataset.review
    this.setData({
      editingReviewId: r.id,
      editRating: Number(r.rating || 5),
      editTaste: Number(r.taste_score || r.rating || 5),
      editDelivery: Number(r.delivery_score || r.rating || 5),
      editReviewContent: r.content || ''
    })
  },

  cancelEditReview() {
    this.setData({ editingReviewId: null })
  },

  onEditReviewInput(e) {
    this.setData({ editReviewContent: e.detail.value })
  },

  async saveEditReview() {
    const text = (this.data.editReviewContent || '').trim()
    if (!text) return wx.showToast({ title: '点评内容不能为空', icon: 'none' })
    try {
      await api.updateReview(this.data.editingReviewId, {
        rating: this.data.editRating,
        tasteScore: this.data.editTaste,
        deliveryScore: this.data.editDelivery,
        content: text
      })
      this.setData({ editingReviewId: null })
      wx.showToast({ title: '评论修改成功', icon: 'success' })
      await this.loadReviews()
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
            await this.loadReviews()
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
      await this.loadReviews()
    } catch (err) {}
  },

  selectSideTab(e) {
    const tab = e.currentTarget.dataset.tab
    this.setData({ activeTab: tab })
    this.filterDishes()
  },

  filterDishes() {
    const { allDishes, activeTab, cartMap, stallName } = this.data
    const base = activeTab === '全部菜品'
      ? allDishes
      : allDishes.filter(d => (stallName ? (d.category || '招牌美食') : d.shopName) === activeTab)
    const visibleDishes = base.map(d => ({
      ...d,
      qty: cartMap[d.id] || 0
    }))
    this.setData({ visibleDishes })
  },

  setDeliveryType(e) {
    this.setData({ deliveryType: e.currentTarget.dataset.type })
    this.recalcCart()
  },

  incCart(e) {
    const id = Number(e.currentTarget.dataset.id)
    const cartMap = { ...this.data.cartMap }
    cartMap[id] = (cartMap[id] || 0) + 1
    this.setData({ cartMap })
    this.filterDishes()
    this.recalcCart()
  },

  decCart(e) {
    const id = Number(e.currentTarget.dataset.id)
    const cartMap = { ...this.data.cartMap }
    if (!cartMap[id]) return
    if (cartMap[id] <= 1) delete cartMap[id]
    else cartMap[id] -= 1
    this.setData({ cartMap })
    this.filterDishes()
    this.recalcCart()
  },

  clearCart() {
    this.setData({ cartMap: {}, cartCount: 0, cartTotal: '0.00' })
    this.filterDishes()
  },

  recalcCart() {
    const { cartMap, allDishes, canteen, deliveryType } = this.data
    let count = 0
    let subtotal = 0
    allDishes.forEach(d => {
      const q = cartMap[d.id] || 0
      if (q > 0) {
        count += q
        subtotal += Number(d.price || 0) * q
      }
    })
    const fee = deliveryType === 'PICKUP' ? 0 : Number((canteen && canteen.delivery_fee) || 2)
    this.setData({
      cartCount: count,
      deliveryFee: fee.toFixed(2),
      cartTotal: count > 0 ? (subtotal + fee).toFixed(2) : '0.00'
    })
  },

  openDishDetail(e) {
    const dish = e.currentTarget.dataset.dish
    if (!dish) return
    wx.setStorageSync('campus_selected_dish', dish)
    wx.navigateTo({ url: `/pages/dish/dish?id=${dish.id}` })
  },

  async submitOrder() {
    const { cartMap, allDishes, canteen, user, deliveryType } = this.data
    const items = []
    allDishes.forEach(d => {
      const q = cartMap[d.id] || 0
      if (q > 0) items.push({ dishId: d.id, quantity: q })
    })
    if (!items.length || !canteen) return
    try {
      const res = await api.createOrder({
        userId: user.id,
        canteenId: canteen.id,
        studentName: user.nickname,
        studentPhone: user.phone || '13800000000',
        deliveryType,
        deliveryAddress: deliveryType === 'PICKUP'
          ? '到店自取（免配送费）'
          : (user.dorm_address || `${user.university_short || '本校'}学生公寓`),
        items
      })
      this.clearCart()
      wx.showToast({ title: `下单成功 ${res.orderNo}`, icon: 'success' })
      setTimeout(() => {
        wx.switchTab({ url: '/pages/orders/orders' })
      }, 600)
    } catch (e) {}
  }
})
