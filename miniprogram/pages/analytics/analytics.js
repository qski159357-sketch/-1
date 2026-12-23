const api = require('../../utils/api')

const PALETTE = ['#00a86b', '#10b981', '#84cc16', '#f59e0b', '#059669', '#22c55e', '#eab308', '#14b8a6']
const DONUT_COLORS = ['#00a86b', '#22c58b', '#84cc16', '#f59e0b', '#0d9488', '#38bdf8', '#fb923c']

Page({
  data: {
    typeOptions: [
      { value: 'price', label: '菜品价格分析（价格区间分布）' },
      { value: 'orders', label: '订单消费分析（金额区间分布）' },
      { value: 'rating', label: '口碑评分分析（1-5星分布）' },
      { value: 'delivery', label: '配送履约分析（订单状态分布）' }
    ],
    typeIdx: 0,
    univOptions: [{ id: 0, name: '全部高校' }],
    univIdx: 0,
    allCanteens: [],
    canteenOptions: [{ id: 0, name: '全部食堂' }],
    canteenIdx: 0,
    timeOptions: [
      { value: 'all', label: '全部时间' },
      { value: 'week', label: '近一周' },
      { value: 'month', label: '近一月' },
      { value: 'quarter', label: '近三月' }
    ],
    timeIdx: 0,
    loading: false,
    data: null,
    categoryLegend: []
  },

  async onLoad() {
    const user = wx.getStorageSync('campus_user')
    if (!user || user.role !== 'ADMIN') {
      wx.showToast({ title: '仅管理员可访问数据分析', icon: 'none' })
      setTimeout(() => wx.navigateBack(), 800)
      return
    }
    try {
      const [univs, canteens] = await Promise.all([api.universities(), api.canteens()])
      this.setData({
        univOptions: [{ id: 0, name: '全部高校' }, ...(univs || [])],
        allCanteens: canteens || [],
        canteenOptions: [{ id: 0, name: '全部食堂' }, ...(canteens || [])]
      })
    } catch (e) {}
    await this.runAnalysis()
  },

  onTypeChange(e) {
    this.setData({ typeIdx: Number(e.detail.value) })
  },

  onUnivChange(e) {
    const idx = Number(e.detail.value)
    const univ = this.data.univOptions[idx]
    const uid = univ ? Number(univ.id) : 0
    const filtered = uid > 0
      ? this.data.allCanteens.filter(c => Number(c.university_id) === uid)
      : this.data.allCanteens
    this.setData({
      univIdx: idx,
      canteenOptions: [{ id: 0, name: '全部食堂' }, ...filtered],
      canteenIdx: 0
    })
  },

  onCanteenChange(e) {
    this.setData({ canteenIdx: Number(e.detail.value) })
  },

  onTimeChange(e) {
    this.setData({ timeIdx: Number(e.detail.value) })
  },

  async runAnalysis() {
    if (this.data.loading) return
    this.setData({ loading: true })
    try {
      const analysisType = this.data.typeOptions[this.data.typeIdx].value
      const universityId = this.data.univOptions[this.data.univIdx]?.id || 0
      const canteenId = this.data.canteenOptions[this.data.canteenIdx]?.id || 0
      const timeRange = this.data.timeOptions[this.data.timeIdx].value
      const res = await api.adminAnalytics({ analysisType, universityId, canteenId, timeRange })

      const cats = res.categoryDist || []
      const totalCat = cats.reduce((s, c) => s + Number(c.value || 0), 0) || 1
      const categoryLegend = cats.map((c, i) => ({
        name: c.name,
        value: Number(c.value || 0),
        pct: ((Number(c.value || 0) * 100) / totalCat).toFixed(1),
        color: DONUT_COLORS[i % DONUT_COLORS.length]
      }))

      this.setData({ data: res, categoryLegend }, () => {
        setTimeout(() => {
          this.drawMainChart(res)
          this.drawCompareChart(res.canteenComparison || [])
          this.drawDonutChart(categoryLegend)
        }, 80)
      })
    } catch (e) {
    } finally {
      this.setData({ loading: false })
    }
  },

  withCanvas(selector, drawFn) {
    const query = wx.createSelectorQuery().in(this)
    query.select(selector).fields({ node: true, size: true }).exec((res) => {
      if (!res || !res[0] || !res[0].node) return
      const canvas = res[0].node
      const width = res[0].width
      const height = res[0].height
      const dpr = wx.getWindowInfo ? wx.getWindowInfo().pixelRatio : wx.getSystemInfoSync().pixelRatio
      canvas.width = width * dpr
      canvas.height = height * dpr
      const ctx = canvas.getContext('2d')
      ctx.scale(dpr, dpr)
      ctx.clearRect(0, 0, width, height)
      drawFn(ctx, width, height)
    })
  },

  drawMainChart(data) {
    const items = (data && data.mainChart) || []
    this.withCanvas('#mainChart', (ctx, w, h) => {
      if (!items.length) {
        ctx.fillStyle = '#94a3b8'
        ctx.font = '13px sans-serif'
        ctx.textAlign = 'center'
        ctx.fillText('当前筛选条件下暂无数据', w / 2, h / 2)
        return
      }
      const padL = 36, padR = 38, padT = 20, padB = 34
      const plotW = w - padL - padR
      const plotH = h - padT - padB
      const maxVal = Math.max(5, ...items.map(x => Number(x.count || 0)))
      const yMax = Math.ceil(maxVal / 5) * 5

      // 水平网格线 & 左右坐标轴刻度
      ctx.font = '10px sans-serif'
      for (let i = 0; i <= 4; i++) {
        const y = padT + (plotH * i) / 4
        ctx.strokeStyle = '#f1f5f9'
        ctx.lineWidth = 1
        ctx.beginPath()
        ctx.moveTo(padL, y)
        ctx.lineTo(w - padR, y)
        ctx.stroke()

        const leftVal = Math.round(yMax * (1 - i / 4))
        const rightVal = Math.round(100 * (1 - i / 4))
        ctx.fillStyle = '#64748b'
        ctx.textAlign = 'right'
        ctx.fillText(String(leftVal), padL - 6, y + 3)
        ctx.textAlign = 'left'
        ctx.fillText(`${rightVal}%`, w - padR + 5, y + 3)
      }

      // 柱状图
      const step = plotW / items.length
      const barW = Math.min(54, step * 0.56)
      const linePts = []

      items.forEach((item, idx) => {
        const cx = padL + step * idx + step / 2
        const cnt = Number(item.count || 0)
        const pct = Number(item.percent || 0)
        const barH = (cnt / yMax) * plotH
        const bx = cx - barW / 2
        const by = padT + plotH - barH

        ctx.fillStyle = '#00a86b'
        ctx.beginPath()
        ctx.rect(bx, by, barW, barH)
        ctx.fill()

        ctx.fillStyle = '#334155'
        ctx.font = '10px sans-serif'
        ctx.textAlign = 'center'
        const lbl = item.label.length > 8 ? item.label.slice(0, 8) : item.label
        ctx.fillText(lbl, cx, h - 12)

        const ly = padT + plotH - (pct / 100) * plotH
        linePts.push({ x: cx, y: ly })
      })

      // 占比折线
      ctx.strokeStyle = '#84cc16'
      ctx.lineWidth = 2.2
      ctx.beginPath()
      linePts.forEach((p, i) => {
        if (i === 0) ctx.moveTo(p.x, p.y)
        else ctx.lineTo(p.x, p.y)
      })
      ctx.stroke()

      linePts.forEach(p => {
        ctx.beginPath()
        ctx.arc(p.x, p.y, 4, 0, Math.PI * 2)
        ctx.fillStyle = '#ffffff'
        ctx.fill()
        ctx.strokeStyle = '#84cc16'
        ctx.lineWidth = 2
        ctx.stroke()
      })
    })
  },

  drawCompareChart(rows) {
    const list = rows.slice(0, 8)
    this.withCanvas('#compareChart', (ctx, w, h) => {
      if (!list.length) {
        ctx.fillStyle = '#94a3b8'
        ctx.font = '13px sans-serif'
        ctx.textAlign = 'center'
        ctx.fillText('暂无食堂对比数据', w / 2, h / 2)
        return
      }
      const padL = 36, padR = 14, padT = 20, padB = 42
      const plotW = w - padL - padR
      const plotH = h - padT - padB
      const maxPrice = Math.max(10, ...list.map(r => Number(r.avgPrice || 0)))
      const yMax = Math.ceil(maxPrice / 5) * 5

      ctx.font = '10px sans-serif'
      for (let i = 0; i <= 4; i++) {
        const y = padT + (plotH * i) / 4
        ctx.strokeStyle = '#f1f5f9'
        ctx.lineWidth = 1
        ctx.beginPath()
        ctx.moveTo(padL, y)
        ctx.lineTo(w - padR, y)
        ctx.stroke()
        ctx.fillStyle = '#64748b'
        ctx.textAlign = 'right'
        ctx.fillText(`¥${Math.round(yMax * (1 - i / 4))}`, padL - 5, y + 3)
      }

      const step = plotW / list.length
      const barW = Math.min(28, step * 0.58)
      list.forEach((r, idx) => {
        const cx = padL + step * idx + step / 2
        const val = Number(r.avgPrice || 0)
        const barH = (val / yMax) * plotH
        const bx = cx - barW / 2
        const by = padT + plotH - barH

        ctx.fillStyle = PALETTE[idx % PALETTE.length]
        ctx.beginPath()
        ctx.rect(bx, by, barW, barH)
        ctx.fill()

        ctx.fillStyle = '#0f172a'
        ctx.font = '9px sans-serif'
        ctx.textAlign = 'center'
        ctx.fillText(val.toFixed(1), cx, Math.max(padT + 8, by - 4))

        const shortName = (r.canteenName || '').replace(/（.*?）/g, '').slice(0, 4)
        ctx.fillStyle = '#475569'
        ctx.fillText(shortName, cx, h - 16)
      })
    })
  },

  drawDonutChart(legend) {
    this.withCanvas('#donutChart', (ctx, w, h) => {
      if (!legend.length) return
      const total = legend.reduce((s, x) => s + x.value, 0) || 1
      const cx = w / 2
      const cy = h / 2
      const outerR = Math.min(w, h) * 0.44
      const innerR = outerR * 0.56
      let start = -Math.PI / 2

      legend.forEach(item => {
        const angle = (item.value / total) * Math.PI * 2
        ctx.beginPath()
        ctx.moveTo(cx, cy)
        ctx.arc(cx, cy, outerR, start, start + angle)
        ctx.closePath()
        ctx.fillStyle = item.color
        ctx.fill()
        ctx.strokeStyle = '#ffffff'
        ctx.lineWidth = 2.5
        ctx.stroke()
        start += angle
      })

      ctx.beginPath()
      ctx.arc(cx, cy, innerR, 0, Math.PI * 2)
      ctx.fillStyle = '#ffffff'
      ctx.fill()

      ctx.fillStyle = '#065f46'
      ctx.font = 'bold 14px sans-serif'
      ctx.textAlign = 'center'
      ctx.fillText(`${total}道`, cx, cy + 5)
    })
  }
})
