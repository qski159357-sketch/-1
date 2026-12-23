App({
  globalData: {
    baseUrl: 'http://47.96.13.215/prod-api',
    user: null
  },
  onLaunch() {
    const user = wx.getStorageSync('campus_user')
    if (user) {
      this.globalData.user = user
    }
  }
})
