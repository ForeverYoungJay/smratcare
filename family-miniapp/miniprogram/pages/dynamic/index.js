const { getMyElders, getPendingBindings } = require('../../services/family');

const ENTRIES = [
  { icon: '📖', name: '护理日志', desc: '每日护理项目、执行人员与备注', path: '/pages/care-log/index' },
  { icon: '📷', name: '生活相册', desc: '文娱活动纪实，可点赞评论', path: '/pages/activity-album/index' },
  { icon: '🍚', name: '膳食日历', desc: '每日三餐、膳食标签与进食情况', path: '/pages/diet-calendar/index' },
  { icon: '❤️', name: '健康概览', desc: '机构发布的体征趋势', path: '/pages/health/index' },
  { icon: '🚶', name: '外出记录', desc: '外出行程、陪同人员与归院状态', path: '/pages/outing-record/index' },
  { icon: '📅', name: '今日日程', desc: '长者当日照护与活动安排', path: '/pages/schedule/index' },
  { icon: '📄', name: '评估报告', desc: '入住与定期评估', path: '/pages/assessment-report/index' },
  { icon: '☎️', name: '紧急联系人', desc: '一键拨号', path: '/pages/emergency-contacts/index' }
];

Page({
  data: {
    entries: ENTRIES,
    loading: true,
    loadError: '',
    elders: [],
    pending: [],
    selectedElderId: null
  },
  onShow() {
    if (getApp().ensureLogin()) {
      this.loadData();
    }
  },
  onPullDownRefresh() {
    this.loadData().finally(() => wx.stopPullDownRefresh());
  },
  async loadData() {
    this.setData({ loadError: '' });
    try {
      const [elders, pending] = await Promise.all([
        getMyElders(),
        getPendingBindings().catch(() => [])
      ]);
      const list = Array.isArray(elders) ? elders : [];
      const app = getApp();
      const current = list.find((item) => Number(item.elderId) === Number(app.globalData.selectedElderId))
        || list.find((item) => item.isPrimary) || list[0];
      this.setData({
        loading: false,
        elders: list,
        pending: Array.isArray(pending) ? pending : [],
        selectedElderId: current ? current.elderId : null
      });
    } catch (error) {
      this.setData({ loading: false, loadError: error.message || '长者信息加载失败' });
    }
  },
  selectElder(e) {
    const elder = this.data.elders[e.currentTarget.dataset.index];
    if (!elder) {
      return;
    }
    // 保持接口原始类型，首页用 === 比较
    const { elderId } = elder;
    const app = getApp();
    app.globalData.selectedElderId = elderId;
    app.globalData.refreshHomeAfterBinding = true;
    this.setData({ selectedElderId: elderId });
  },
  goBind() {
    wx.navigateTo({ url: '/pages/bind/index' });
  },
  go(e) {
    if (!this.data.elders.length) {
      wx.showToast({ title: '绑定审核通过后才可查看', icon: 'none' });
      return;
    }
    const path = e.currentTarget.dataset.path;
    if (path) {
      wx.navigateTo({ url: path });
    }
  }
});
