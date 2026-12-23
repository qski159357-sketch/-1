const api = require('../../utils/api')

Page({
  data: {
    messages: [
      {
        role: 'bot',
        text: '同学你好！我是「智膳校园」AI 智能客服（已接入百度千帆 ERNIE-5.1 大模型），已同步本校食堂菜单、档口与您的最新订单送达时间，请问有什么可以帮您？'
      }
    ],
    quickPrompts: [
      '📦 查一下我的最新订单和预计送达时间',
      '🔥 推荐本校销量最高、最实惠的招牌菜',
      '⏱️ 餐柜打不开或配送超时怎么办？',
      '🛍️ 怎么使用预约自提免配送费？'
    ],
    history: [],
    input: '',
    loading: false
  },

  onInput(e) {
    this.setData({ input: e.detail.value })
  },

  tapQuick(e) {
    const q = e.currentTarget.dataset.q
    if (!q || this.data.loading) return
    this.setData({ input: q })
    this.send()
  },

  async send() {
    if (this.data.loading) return
    const q = (this.data.input || '').trim()
    if (!q) return
    const msgs = [...this.data.messages, { role: 'user', text: q }]
    this.setData({ messages: msgs, input: '', loading: true })
    try {
      const res = await api.aiChat(q, this.data.history)
      this.setData({
        messages: [...msgs, { role: 'bot', text: res.response }],
        history: res.history || []
      })
    } catch (e) {
      this.setData({
        messages: [...msgs, { role: 'bot', text: '网络开小差了，请稍后重试。' }]
      })
    } finally {
      this.setData({ loading: false })
    }
  }
})
