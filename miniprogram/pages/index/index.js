const api = require('../../utils/api')

const ROLE_LABELS = {
  STUDENT: '学生专属',
  RIDER: '配送员接单端',
  MERCHANT: '商家管理端',
  ADMIN: '管理员视角'
}

const SHOP_COLORS = ['#dc2626', '#ea580c', '#d97706', '#059669', '#2563eb', '#7c3aed']

function formatShopInfo(d, idx) {
  const rawStall = (d.stall_name || '校园美食档口').trim()
  // 提取更有店铺感的店名（去掉楼层前缀保留主店名用于角标）
  const cleanName = rawStall.replace(/^[0-9A-Za-z]+F[-—\s]*/i, '') || rawStall
  const badge = cleanName.slice(0, 2)
  const color = SHOP_COLORS[(d.id || idx) % SHOP_COLORS.length]
  // 为部分热门菜品配置限时秒杀折扣（展示用，9折 / 8.5折）
  const isFlash = idx < 6
  const discountRate = idx % 2 === 0 ? 0.9 : 0.85
  const discountLabel = idx % 2 === 0 ? '9折' : '8.5折'
  const origPrice = Number(d.price || 15)
  const flashPrice = (origPrice * discountRate).toFixed(2)
  return {
    ...d,
    fullImageUrl: api.resolveImg(d.image_url),
    shopName: rawStall,
    shopBadge: badge,
    shopColor: color,
    shopSub: d.canteen_name || '本校品质食堂',
    isFlash,
    discountLabel: isFlash ? discountLabel : '',
    origPriceStr: origPrice.toFixed(2),
    flashPriceStr: flashPrice,
    displayPrice: isFlash ? flashPrice : origPrice.toFixed(2),
    salesCount: Number(d.monthly_sales || 120) + ((d.id || 1) * 137)
  }
}

Page({
  data: {
    user: {},
    viewRole: 'STUDENT',
    roleText: '学生专属',
    statusMap: { PENDING: '待接单', PREPARING: '制作中', DELIVERING: '配送中', COMPLETED: '已送达', CANCELLED: '已取消' },
    // 顶部轮播（约1秒自动滚动一次，也可手动点击切换）
    bannerCurrent: 0,
    banners: [
      {
        id: 1,
        type: 'notice',
        tag: '校园贴士',
        title: '温馨提示',
        desc: '请在收到送达信息后，2小时内到餐柜取餐，如遇特殊情况不能开柜，可联系骑手为您远程开柜。',
        bg: 'linear-gradient(135deg, #2563eb 0%, #3b82f6 55%, #60a5fa 100%)'
      },
      {
        id: 2,
        type: 'promo',
        tag: '限时秒杀 8.5折起',
        title: '哈尔滨老式锅包肉盖饭',
        desc: '现炸酥脆 · 酸甜可口 · 校园午高峰人气王',
        image: '',
        rawImg: '/prod-api/uploads/dish_guobaorou.jpg',
        bg: 'linear-gradient(135deg, #e4532c 0%, #f97316 100%)'
      },
      {
        id: 3,
        type: 'promo',
        tag: '热推食堂招牌',
        title: '秘制大块牛肉手工拉面',
        desc: '现拉筋道面条 · 浓香牛骨原汤 · 20分钟极速送达',
        image: '',
        rawImg: '/prod-api/uploads/dish_beef_noodle.jpg',
        bg: 'linear-gradient(135deg, #b91c1c 0%, #ef4444 100%)'
      },
      {
        id: 4,
        type: 'promo',
        tag: '预约自提免配送费',
        title: '招牌农家小炒肉盖饭',
        desc: '锅气现炒下饭神器 · 支持宿舍送餐与堂食自提',
        image: '',
        rawImg: '/prod-api/uploads/dish_stirfry_pork.jpg',
        bg: 'linear-gradient(135deg, #0f766e 0%, #14b8a6 100%)'
      }
    ],
    // 滚动公告
    announcements: [
      { title: '招募学生兼职配送员！每单高额补贴，课余时间自由接单！', detail: '本校在校生均可申请成为校园配送员，校内短距配送安全便捷，每单享配送费全额补贴+午晚高峰冲单奖。' },
      { title: '今日限时秒杀已开启！精选食堂招牌菜品 8.5 折起！', detail: '每日午晚饭点开启校园限时秒杀专区，本校实名认证学生下单立享特惠价，先到先得。' },
      { title: '温馨提示：午高峰 11:30-12:30 建议提前使用「预约自提」免排队！', detail: '点击首页「预约自提」即可切换到店自取模式，免配送费且预计 10 分钟即可取餐。' }
    ],
    // 五宫格金刚区
    quickNavs: [
      { key: 'all', label: '食堂档口', icon: '🍲', bg: '#4fc3f7' },
      { key: 'flash', label: '限时秒杀', icon: '⚡', bg: '#ff5252' },
      { key: 'hot', label: '热推餐厅', icon: '🔥', bg: '#ff7043' },
      { key: 'light', label: '轻食饮品', icon: '🥤', bg: '#fbbf24' },
      { key: 'pickup', label: '预约自提', icon: '🛍️', bg: '#34d399' }
    ],
    // 校园生活服务（一键跳转第三方校园小程序）
    campusApps: [
      { key: 'pangguai', name: '胖乖生活', desc: '洗衣 / 洗浴', icon: '🧺', bg: '#fef3c7', appId: 'wx52cfa5fc8d32a43d' },
      { key: 'wanmei', name: '完美校园', desc: '校园卡 / 缴费', icon: '🎓', bg: '#e0f2fe', appId: 'wx081d27880a575cb3' }
    ],
    aiX: 300,
    aiY: 500,
    // 限时秒杀倒计时
    countdown: { h: '01', m: '45', s: '30' },
    // 搜索与筛选状态
    searchKeyword: '',
    activeTab: 'recommend', // recommend | sales | flash
    deliveryType: 'DELIVERY', // DELIVERY | PICKUP
    canteens: [],
    selectedCanteenId: 0, // 0 表示全部食堂
    allDishes: [],
    flashSales: [],
    filteredDishes: [],
    // 购物车
    cart: [],
    cartCount: 0,
    cartTotal: '0.00',
    // 配送员数据
    riderPool: [],
    riderDelivering: [],
    riderDoneCount: 0,
    // 商家上架菜品表单
    dishes: [],
    categories: ['主食', '面食', '轻食', '饮品', '小吃'],
    categoryIdx: 0,
    merchantCanteenIdx: 0,
    dishForm: {
      stallName: '1F-东北风味小炒店',
      name: '',
      price: '15.00',
      stock: '100',
      description: '',
      imageUrl: '',
      previewUrl: ''
    }
  },

  countdownTimer: null,
  remainSeconds: 6330,

  onLoad() {
    const banners = this.data.banners.map(b => ({
      ...b,
      image: b.rawImg ? api.resolveImg(b.rawImg) : ''
    }))
    let aiX = 300, aiY = 500
    try {
      const info = wx.getWindowInfo ? wx.getWindowInfo() : wx.getSystemInfoSync()
      aiX = Math.max(12, info.windowWidth - 72)
      aiY = Math.max(80, info.windowHeight - 135)
    } catch (e) {}
    this.setData({ banners, aiX, aiY })
  },

  async onShow() {
    const user = wx.getStorageSync('campus_user')
    if (!user) return wx.reLaunch({ url: '/pages/login/login' })
    const initialRole = user.role === 'ADMIN' ? (this.data.viewRole || 'STUDENT') : user.role
    this.setData({
      user,
      viewRole: initialRole,
      roleText: ROLE_LABELS[user.role] || user.role,
      ...(user.shop_name ? { 'dishForm.stallName': user.shop_name } : {})
    })
    this.startCountdown()
    await this.refreshAll()
  },

  onHide() {
    this.stopCountdown()
  },

  onUnload() {
    this.stopCountdown()
  },

  startCountdown() {
    this.stopCountdown()
    const update = () => {
      if (this.remainSeconds <= 0) this.remainSeconds = 7200
      this.remainSeconds -= 1
      const h = String(Math.floor(this.remainSeconds / 3600)).padStart(2, '0')
      const m = String(Math.floor((this.remainSeconds % 3600) / 60)).padStart(2, '0')
      const s = String(this.remainSeconds % 60).padStart(2, '0')
      this.setData({ countdown: { h, m, s } })
    }
    update()
    this.countdownTimer = setInterval(update, 1000)
  },

  stopCountdown() {
    if (this.countdownTimer) {
      clearInterval(this.countdownTimer)
      this.countdownTimer = null
    }
  },

  // 轮播图自动/手动切换
  onBannerChange(e) {
    this.setData({ bannerCurrent: e.detail.current })
  },
  selectBanner(e) {
    const idx = Number(e.currentTarget.dataset.index)
    this.setData({ bannerCurrent: idx })
  },
  prevBanner() {
    const len = this.data.banners.length
    const next = (this.data.bannerCurrent - 1 + len) % len
    this.setData({ bannerCurrent: next })
  },
  nextBanner() {
    const len = this.data.banners.length
    const next = (this.data.bannerCurrent + 1) % len
    this.setData({ bannerCurrent: next })
  },
  onTapBanner(e) {
    const item = e.currentTarget.dataset.item
    if (!item) return
    if (item.type === 'notice') {
      wx.switchTab({ url: '/pages/orders/orders' })
      return
    }
    const targetDish = item.dish || (this.data.allDishes && this.data.allDishes[0])
    if (targetDish) {
      wx.setStorageSync('campus_selected_dish', targetDish)
      wx.navigateTo({ url: `/pages/dish/dish?id=${targetDish.id}` })
    } else {
      wx.navigateTo({ url: '/pages/canteens/canteens' })
    }
  },

  openDishDetail(e) {
    const dish = e.currentTarget.dataset.dish
    if (!dish) return
    wx.setStorageSync('campus_selected_dish', dish)
    wx.navigateTo({ url: `/pages/dish/dish?id=${dish.id}` })
  },

  // 公告点击查看详情
  onTapNotice(e) {
    const item = e.currentTarget.dataset.item
    wx.showModal({
      title: '📢 校园公告',
      content: `${item.title}\n\n${item.detail}`,
      showCancel: false,
      confirmText: '我知道了'
    })
  },

  // 搜索输入
  onSearchInput(e) {
    this.setData({ searchKeyword: e.detail.value })
    this.applyFilters()
  },
  clearSearch() {
    this.setData({ searchKeyword: '' })
    this.applyFilters()
  },

  openCanteensList() {
    wx.navigateTo({ url: '/pages/canteens/canteens' })
  },

  resetFilters() {
    this.setData({ selectedCanteenId: 0, activeTab: 'recommend', searchKeyword: '' })
    this.applyFilters()
  },

  // 五宫格快捷导航点击
  onQuickNavTap(e) {
    const key = e.currentTarget.dataset.key
    if (key === 'all') {
      wx.navigateTo({ url: '/pages/canteens/canteens' })
    } else if (key === 'flash') {
      this.setData({ activeTab: 'flash', selectedCanteenId: 0 })
      this.applyFilters()
      wx.showToast({ title: '已筛选限时秒杀菜品', icon: 'none' })
    } else if (key === 'hot') {
      this.setData({ activeTab: 'sales', selectedCanteenId: 0 })
      this.applyFilters()
    } else if (key === 'light') {
      this.setData({ searchKeyword: '', activeTab: 'light', selectedCanteenId: 0 })
      this.applyFilters()
    } else if (key === 'pickup') {
      const nextType = this.data.deliveryType === 'PICKUP' ? 'DELIVERY' : 'PICKUP'
      this.setData({ deliveryType: nextType })
      this.recalcCart()
      wx.showToast({
        title: nextType === 'PICKUP' ? '已切换预约自提（免配送费）' : '已切换校园送餐',
        icon: 'none'
      })
    }
  },

  // 推荐区域标签切换
  switchSectionTab(e) {
    const tab = e.currentTarget.dataset.tab
    this.setData({ activeTab: tab })
    this.applyFilters()
  },

  // 悬浮 AI小助手按钮
  openAiAssistant() {
    wx.navigateTo({ url: '/pages/ai/ai' })
  },

  async switchViewRole(e) {
    const role = e.currentTarget.dataset.role
    this.setData({ viewRole: role })
    await this.refreshAll()
  },

  async refreshAll() {
    try {
      const canteens = await api.canteens()
      let mIdx = this.data.merchantCanteenIdx
      if (this.data.user.canteen_id) {
        const found = canteens.findIndex(c => Number(c.id) === Number(this.data.user.canteen_id))
        if (found >= 0) mIdx = found
      }
      this.setData({ canteens, merchantCanteenIdx: mIdx })

      if (this.data.viewRole === 'RIDER') {
        const orders = await api.orders()
        const riderPool = orders.filter(o => o.delivery_type !== 'PICKUP' && (o.status === 'PENDING' || o.status === 'PREPARING'))
        const riderDelivering = orders.filter(o => o.status === 'DELIVERING')
        const riderDoneCount = orders.filter(o => o.status === 'COMPLETED').length
        this.setData({ riderPool, riderDelivering, riderDoneCount })
      } else if (this.data.viewRole === 'MERCHANT') {
        const mc = canteens[mIdx]
        const raw = await api.dishes(mc ? mc.id : null)
        this.setData({ dishes: (raw || []).map((d, i) => formatShopInfo(d, i)) })
      } else {
        const rawAll = await api.dishes()
        const decorated = (rawAll || []).map((d, i) => formatShopInfo(d, i))
        const flashSales = decorated.filter(d => d.isFlash)
        // 将轮播宣传图动态关联到本校真实菜品，确保点击图片可直达对应菜品详情页
        const promoTags = ['限时秒杀 8.5折起', '热推食堂招牌', '预约自提免配送费']
        const promoBgs = [
          'linear-gradient(135deg, #e4532c 0%, #f97316 100%)',
          'linear-gradient(135deg, #b91c1c 0%, #ef4444 100%)',
          'linear-gradient(135deg, #0f766e 0%, #14b8a6 100%)'
        ]
        const updatedBanners = [
          this.data.banners[0],
          ...decorated.slice(0, 3).map((dish, idx) => ({
            id: 100 + dish.id,
            type: 'promo',
            tag: promoTags[idx] || '校园精选美食',
            title: dish.name,
            desc: `${dish.shopName} · ${dish.shopSub} · 点击查看详情 ›`,
            image: dish.fullImageUrl,
            bg: promoBgs[idx % promoBgs.length],
            dish
          }))
        ]
        this.setData({
          allDishes: decorated,
          flashSales,
          banners: updatedBanners.length > 1 ? updatedBanners : this.data.banners
        })
        this.applyFilters()
      }
    } catch (e) {}
  },

  // 筛选并排序美食推荐列表
  applyFilters() {
    const { allDishes, selectedCanteenId, searchKeyword, activeTab } = this.data
    let list = [...allDishes]
    if (selectedCanteenId && Number(selectedCanteenId) > 0) {
      list = list.filter(d => Number(d.canteen_id) === Number(selectedCanteenId))
    }
    const kw = (searchKeyword || '').trim().toLowerCase()
    if (kw) {
      list = list.filter(d =>
        (d.name || '').toLowerCase().includes(kw) ||
        (d.shopName || '').toLowerCase().includes(kw) ||
        (d.canteen_name || '').toLowerCase().includes(kw) ||
        (d.category || '').toLowerCase().includes(kw)
      )
    }
    if (activeTab === 'flash') {
      list = list.filter(d => d.isFlash)
    } else if (activeTab === 'light') {
      const light = list.filter(d => ['轻食', '饮品', '小吃'].includes(d.category))
      if (light.length) list = light
    } else if (activeTab === 'sales') {
      list.sort((a, b) => b.salesCount - a.salesCount)
    }
    this.setData({ filteredDishes: list })
  },

  // ===== 学生端操作 =====
  pickCanteen(e) {
    const cid = Number(e.currentTarget.dataset.id)
    this.setData({ selectedCanteenId: cid })
    this.applyFilters()
  },

  addCart(e) {
    const d = e.currentTarget.dataset.dish
    const cart = [...this.data.cart]
    const f = cart.find(i => i.dishId === d.id)
    const unitPrice = Number(d.displayPrice || d.price)
    if (f) f.quantity += 1
    else {
      cart.push({
        dishId: d.id,
        canteenId: d.canteen_id,
        name: d.name,
        price: unitPrice,
        quantity: 1
      })
    }
    this.setData({ cart })
    this.recalcCart()
    wx.showToast({ title: `已加入：${d.name}`, icon: 'none', duration: 900 })
  },

  recalcCart() {
    const { cart, canteens, deliveryType } = this.data
    if (!cart.length) {
      this.setData({ cartCount: 0, cartTotal: '0.00' })
      return
    }
    const targetCid = cart[0].canteenId
    const c = canteens.find(x => Number(x.id) === Number(targetCid)) || { delivery_fee: 2 }
    const fee = deliveryType === 'PICKUP' ? 0 : Number(c.delivery_fee || 0)
    const count = cart.reduce((a, b) => a + b.quantity, 0)
    const total = cart.reduce((a, b) => a + b.price * b.quantity, 0) + fee
    this.setData({ cartCount: count, cartTotal: total.toFixed(2) })
  },

  clearCart() {
    this.setData({ cart: [], cartCount: 0, cartTotal: '0.00' })
  },

  async submitOrder() {
    const u = this.data.user
    if (!this.data.cart.length) return
    const targetCanteenId = this.data.cart[0].canteenId || (this.data.canteens[0] && this.data.canteens[0].id)
    try {
      const res = await api.createOrder({
        userId: u.id,
        canteenId: targetCanteenId,
        studentName: u.nickname,
        studentPhone: u.phone || '13800000000',
        deliveryType: this.data.deliveryType,
        deliveryAddress: this.data.deliveryType === 'PICKUP'
          ? '到店自取（免配送费）'
          : (u.dorm_address || `${u.university_short || '本校'}学生公寓`),
        items: this.data.cart.map(i => ({ dishId: i.dishId, quantity: i.quantity }))
      })
      this.setData({ cart: [], cartCount: 0, cartTotal: '0.00' })
      wx.showToast({ title: `下单成功 ${res.orderNo}`, icon: 'success' })
      wx.switchTab({ url: '/pages/orders/orders' })
    } catch (e) {}
  },

  // ===== 配送员操作：抢单配送 & 确认送达 =====
  async riderTakeOrder(e) {
    const id = e.currentTarget.dataset.id
    const rid = this.data.user.rider_id || 1
    try {
      await api.updateOrderStatus(id, { status: 'DELIVERING', riderId: rid })
      wx.showToast({ title: '抢单成功，请尽快取餐配送', icon: 'success' })
      await this.refreshAll()
    } catch (e) {}
  },
  async riderFinishOrder(e) {
    const id = e.currentTarget.dataset.id
    try {
      await api.updateOrderStatus(id, { status: 'COMPLETED' })
      wx.showToast({ title: '已确认送达！', icon: 'success' })
      await this.refreshAll()
    } catch (e) {}
  },

  // ===== 商家操作：选择上传图片、上架菜品 & 下架删除 =====
  async onMerchantCanteenChange(e) {
    const idx = Number(e.detail.value)
    const mc = this.data.canteens[idx]
    this.setData({
      merchantCanteenIdx: idx,
      'dishForm.canteenName': mc ? mc.name : ''
    })
    if (mc) {
      const raw = await api.dishes(mc.id)
      this.setData({ dishes: (raw || []).map((d, i) => formatShopInfo(d, i)) })
    }
  },
  onCategoryChange(e) {
    const idx = Number(e.detail.value)
    this.setData({
      categoryIdx: idx,
      'dishForm.category': this.data.categories[idx] || '主食'
    })
  },
  onDishInput(e) {
    const field = e.currentTarget.dataset.field
    this.setData({ [`dishForm.${field}`]: e.detail.value })
  },
  chooseDishImage() {
    wx.chooseMedia({
      count: 1,
      mediaType: ['image'],
      sourceType: ['album', 'camera'],
      success: async (res) => {
        const tempPath = res.tempFiles[0].tempFilePath
        wx.showLoading({ title: '上传图片中...' })
        try {
          const uploaded = await api.uploadFile(tempPath)
          this.setData({
            'dishForm.imageUrl': uploaded.url,
            'dishForm.previewUrl': uploaded.fullUrl
          })
          wx.showToast({ title: '图片上传成功', icon: 'success' })
        } catch (e) {
        } finally {
          wx.hideLoading()
        }
      }
    })
  },
  async submitNewDish() {
    const f = this.data.dishForm
    const mc = this.data.canteens[this.data.merchantCanteenIdx]
    const customCanteenName = String(f.canteenName || '').trim()
    const customCategory = String(f.category || '').trim() || this.data.categories[this.data.categoryIdx] || '主食'
    if (!mc && !customCanteenName) return wx.showToast({ title: '请选择或填写所属食堂', icon: 'none' })
    if (!f.name || !f.name.trim()) return wx.showToast({ title: '请输入菜品名称', icon: 'none' })
    try {
      const matchedCanteen = customCanteenName ? this.data.canteens.find(c => c.name === customCanteenName) : mc
      await api.createDish({
        canteenId: matchedCanteen ? matchedCanteen.id : (mc ? mc.id : 1),
        canteenName: matchedCanteen ? '' : customCanteenName,
        stallName: f.stallName || '1F-特色风味店',
        name: f.name.trim(),
        category: customCategory,
        price: Number(f.price || 15),
        stock: Number(f.stock || 100),
        description: f.description || '',
        imageUrl: f.imageUrl || null,
        stallImageUrl: this.data.user.shop_image_url || null
      })
      wx.showToast({ title: '菜品上架成功！', icon: 'success' })
      this.setData({
        'dishForm.name': '',
        'dishForm.description': '',
        'dishForm.imageUrl': '',
        'dishForm.previewUrl': ''
      })
      await this.refreshAll()
    } catch (e) {}
  },
  removeDish(e) {
    const { id, name } = e.currentTarget.dataset
    wx.showModal({
      title: '确认下架',
      content: `确定要下架「${name}」吗？`,
      success: async (res) => {
        if (res.confirm) {
          await api.deleteDish(id)
          wx.showToast({ title: '已下架', icon: 'success' })
          await this.refreshAll()
        }
      }
    })
  },

  logout() {
    wx.removeStorageSync('campus_token')
    wx.removeStorageSync('campus_user')
    wx.reLaunch({ url: '/pages/login/login' })
  },

  openCampusApp(e) {
    const item = e.currentTarget.dataset.app
    if (!item) return
    if (!item.appId) {
      return wx.showModal({
        title: `暂未配置「${item.name}」`,
        content: '在微信中打开对应小程序 → 右上角「···」→ 点击名称 →「更多资料」查看 AppID，填入 pages/index/index.js 的 campusApps 中即可一键直达。',
        showCancel: false
      })
    }
    wx.navigateToMiniProgram({
      appId: item.appId,
      envVersion: 'release',
      fail(err) {
        if (err && err.errMsg && err.errMsg.includes('cancel')) return
        wx.showToast({ title: '跳转失败，请在手机微信中打开体验', icon: 'none' })
      }
    })
  }
})
