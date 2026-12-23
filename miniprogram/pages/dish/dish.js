const api = require('../../utils/api')

Page({
  data: {
    dish: null,
    canteen: null,
    reviews: [],
    quantity: 1,
    deliveryType: 'DELIVERY',
    totalPrice: '0.00',
    deliveryFee: '2.00',
    user: {}
  },

  async onLoad(options) {
    const user = wx.getStorageSync('campus_user') || {}
    const cached = wx.getStorageSync('campus_selected_dish')
    const targetId = Number(options.id || (cached && cached.id) || 0)

    this.setData({ user })
    if (cached && (!targetId || Number(cached.id) === targetId)) {
      this.setData({ dish: cached })
      this.recalcTotal()
    }

    try {
      const [allDishes, canteens, allReviews] = await Promise.all([
        api.dishes(),
        api.canteens(),
        api.reviews()
      ])
      const found = (allDishes || []).find(d => Number(d.id) === targetId) || (allDishes && allDishes[0])
      if (found) {
        const merged = {
          ...(cached && Number(cached.id) === Number(found.id) ? cached : {}),
          ...found,
          fullImageUrl: api.resolveImg(found.image_url),
          shopName: found.stall_name || '校园美食档口',
          shopSub: found.canteen_name || '本校品质食堂',
          origPriceStr: Number(found.price || 0).toFixed(2),
          displayPrice: (cached && Number(cached.id) === Number(found.id) && cached.displayPrice)
            ? cached.displayPrice
            : Number(found.price || 0).toFixed(2)
        }
        const canteen = (canteens || []).find(c => Number(c.id) === Number(merged.canteen_id)) || (canteens && canteens[0]) || null
        const reviews = (allReviews || []).filter(r => Number(r.canteen_id) === Number(merged.canteen_id)).slice(0, 3)
        this.setData({
          dish: merged,
          canteen,
          reviews,
          deliveryFee: canteen ? Number(canteen.delivery_fee || 0).toFixed(2) : '2.00'
        })
        this.recalcTotal()
      }
    } catch (e) {}
  },

  previewHeroImage() {
    const url = this.data.dish && this.data.dish.fullImageUrl
    if (url) wx.previewImage({ current: url, urls: [url] })
  },

  setDeliveryType(e) {
    this.setData({ deliveryType: e.currentTarget.dataset.type })
    this.recalcTotal()
  },

  changeQty(e) {
    const delta = Number(e.currentTarget.dataset.delta)
    const next = Math.max(1, Math.min(20, this.data.quantity + delta))
    this.setData({ quantity: next })
    this.recalcTotal()
  },

  recalcTotal() {
    const { dish, quantity, deliveryType, canteen } = this.data
    if (!dish) return
    const unit = Number(dish.displayPrice || dish.price || 0)
    const fee = deliveryType === 'PICKUP' ? 0 : Number((canteen && canteen.delivery_fee) || 2)
    this.setData({
      deliveryFee: fee.toFixed(2),
      totalPrice: (unit * quantity + fee).toFixed(2)
    })
  },

  goReviews() {
    const dish = this.data.dish
    if (dish && dish.canteen_id) {
      const stall = encodeURIComponent(dish.shopName || dish.stall_name || '')
      wx.navigateTo({ url: `/pages/canteen/canteen?canteenId=${dish.canteen_id}&stall=${stall}&tab=reviews` })
    } else {
      wx.navigateTo({ url: '/pages/canteens/canteens' })
    }
  },

  goAi() {
    wx.navigateTo({ url: '/pages/ai/ai' })
  },

  async submitQuickOrder() {
    const { dish, quantity, deliveryType, user } = this.data
    if (!dish) return
    try {
      const res = await api.createOrder({
        userId: user.id,
        canteenId: dish.canteen_id,
        studentName: user.nickname,
        studentPhone: user.phone || '13800000000',
        deliveryType,
        deliveryAddress: deliveryType === 'PICKUP'
          ? '到店自取（免配送费）'
          : (user.dorm_address || `${user.university_short || '本校'}学生公寓`),
        items: [{ dishId: dish.id, quantity }]
      })
      wx.showToast({ title: `下单成功 ${res.orderNo}`, icon: 'success' })
      setTimeout(() => {
        wx.switchTab({ url: '/pages/orders/orders' })
      }, 600)
    } catch (e) {}
  }
})
