Page({
  onShow() {
    getApp().ensureLogin();
  },
  go(e) {
    const path = e.currentTarget.dataset.path;
    wx.navigateTo({ url: path, fail: () => wx.switchTab({ url: path }) });
  }
});
