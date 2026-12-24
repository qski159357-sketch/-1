App({
  globalData: {
    baseUrl: 'http://47.114.56.213/prod-api',
    user: null
  },
  onLaunch() {
    const user = wx.getStorageSync('campus_user')
    if (user) {
      this.globalData.user = user
    }
  }
})
