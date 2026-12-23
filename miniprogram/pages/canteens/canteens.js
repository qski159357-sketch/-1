const api = require('../../utils/api')

const SHOP_COLORS = ['#dc2626', '#ea580c', '#d97706', '#059669', '#2563eb', '#7c3aed']

Page({
  data: {
    user: {},
    searchKeyword: '',
    sortBy: 'default', // default | sales | speed | fee
    canteens: [],
    selectedCanteenId: 0, // 0 = 全部食堂
    allStalls: [],
    filteredStalls: []
  },

  async onShow() {
    const user = wx.getStorageSync('campus_user') || {}
    this.setData({ user })
    await this.loadStalls()
  },

  async loadStalls() {
    try {
      const [canteens, dishes] = await Promise.all([api.canteens(), api.dishes()])
      const canteenMap = {}
      ;(canteens || []).forEach(c => {
        canteenMap[Number(c.id)] = c
      })

      // 按「食堂 + 商家档口名称」聚合为各个独立商家档口
      const stallMap = {}
      ;(dishes || []).forEach((d, idx) => {
        const cid = Number(d.canteen_id)
        const stallName = (d.stall_name || '校园美食档口').trim()
        const key = `${cid}__${stallName}`
        const canteen = canteenMap[cid] || {}

        if (!stallMap[key]) {
          const cleanName = stallName.replace(/^[0-9A-Za-z]+F[-—\s]*/i, '') || stallName
          stallMap[key] = {
            key,
            canteenId: cid,
            stallName,
            shopBadge: cleanName.slice(0, 2),
            shopColor: SHOP_COLORS[Object.keys(stallMap).length % SHOP_COLORS.length],
            canteenName: d.canteen_name || canteen.name || '本校食堂',
            location: canteen.location || '',
            rating: canteen.rating || '4.9',
            avg_delivery_min: canteen.avg_delivery_min || 20,
            delivery_fee: canteen.delivery_fee != null ? canteen.delivery_fee : 2,
            stallImageUrl: d.stall_image_url ? api.resolveImg(d.stall_image_url) : '',
            dishes: [],
            categories: new Set(),
            totalSales: 0
          }
        }
        const entry = stallMap[key]
        if (!entry.stallImageUrl && d.stall_image_url) {
          entry.stallImageUrl = api.resolveImg(d.stall_image_url)
        }
        const decoratedDish = {
          ...d,
          fullImageUrl: api.resolveImg(d.image_url),
          priceStr: Number(d.price || 0).toFixed(2)
        }
        entry.dishes.push(decoratedDish)
        if (d.category) entry.categories.add(d.category)
        entry.totalSales += Number(d.monthly_sales || 100)
      })

      const allStalls = Object.values(stallMap).map(s => ({
        ...s,
        dishCount: s.dishes.length,
        categories: Array.from(s.categories).slice(0, 3),
        coverImg: s.stallImageUrl || (s.dishes[0] && s.dishes[0].fullImageUrl) || api.resolveImg('/prod-api/uploads/dish_guobaorou.jpg'),
        previewDishes: s.dishes.slice(0, 3)
      }))

      this.setData({ canteens: canteens || [], allStalls })
      this.applyFilters()
    } catch (e) {}
  },

  onSearchInput(e) {
    this.setData({ searchKeyword: e.detail.value })
    this.applyFilters()
  },

  clearSearch() {
    this.setData({ searchKeyword: '' })
    this.applyFilters()
  },

  pickCanteen(e) {
    this.setData({ selectedCanteenId: Number(e.currentTarget.dataset.id) })
    this.applyFilters()
  },

  setSort(e) {
    this.setData({ sortBy: e.currentTarget.dataset.sort })
    this.applyFilters()
  },

  applyFilters() {
    const { allStalls, selectedCanteenId, searchKeyword, sortBy } = this.data
    let list = [...allStalls]

    if (selectedCanteenId > 0) {
      list = list.filter(s => Number(s.canteenId) === Number(selectedCanteenId))
    }

    const kw = (searchKeyword || '').trim().toLowerCase()
    if (kw) {
      list = list.filter(s =>
        (s.stallName || '').toLowerCase().includes(kw) ||
        (s.canteenName || '').toLowerCase().includes(kw) ||
        (s.dishes || []).some(d => (d.name || '').toLowerCase().includes(kw))
      )
    }

    if (sortBy === 'sales') {
      list.sort((a, b) => b.totalSales - a.totalSales)
    } else if (sortBy === 'speed') {
      list.sort((a, b) => Number(a.avg_delivery_min || 30) - Number(b.avg_delivery_min || 30))
    } else if (sortBy === 'fee') {
      list.sort((a, b) => Number(a.delivery_fee || 0) - Number(b.delivery_fee || 0))
    }

    this.setData({ filteredStalls: list })
  },

  enterStall(e) {
    const stall = e.currentTarget.dataset.stall
    if (!stall) return
    wx.setStorageSync('campus_selected_stall', stall)
    wx.navigateTo({
      url: `/pages/canteen/canteen?canteenId=${stall.canteenId}&stall=${encodeURIComponent(stall.stallName)}`
    })
  }
})
