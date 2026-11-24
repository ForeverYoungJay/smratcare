const { getMyElders, getProfile, getCapabilityStatus } = require('../../services/family');

const CAPABILITY_ALERT_STATUSES = new Set(['OFF', 'MOCK', 'BIND_REQUIRED', 'DEPRECATED']);

function canUseMockFallback() {
  const app = getApp();
  return !!(app
    && app.globalData
    && app.globalData.useMockFallback
    && typeof app.isLocalDevEnvironment === 'function'
    && app.isLocalDevEnvironment());
}

function countCapabilityAlerts(status) {
  if (!status || !Array.isArray(status.items)) {
    return 0;
  }
  return status.items.filter((item) => CAPABILITY_ALERT_STATUSES.has(String(item.status || '').toUpperCase())).length;
}

const MENUS = [
  { icon: '💗', title: '我的长者', desc: '已绑定长者与切换', path: '/pages/dynamic/index' },
  { icon: '🪪', title: '绑定审核', desc: '提交绑定申请、查看审核进度', path: '/pages/bind/index' },
  { icon: '👨‍👩‍👧', title: '我的家庭', desc: '绑定关系管理', path: '/pages/family-management/index' },
  { icon: '📅', title: '探访预约', desc: '到院探访与视频探视', path: '/pages/communication/index?mode=video' },
  { icon: '🧾', title: '服务订单', desc: '生活服务申请与处理进度', path: '/pages/service-orders/index' },
  { icon: '💳', title: '费用账单', desc: '授权账单与缴费记录', path: '/pages/payment/index' },
  { icon: '📰', title: '家属周报', desc: '一周健康、护理与活动总结', path: '/pages/weekly-brief/index' },
  { icon: '🔔', title: '消息设置', desc: '健康、费用、紧急通知订阅', path: '/pages/notification-settings/index' },
  { icon: '👤', title: '我的信息', desc: '联系方式维护', path: '/pages/profile-edit/index' },
  { icon: '🛡️', title: '隐私与授权', desc: '敏感信息访问验证', path: '/pages/settings-security/index' },
  { icon: '📶', title: '能力状态', desc: '通知、支付、安全链路状态', path: '/pages/capability-status/index' },
  { icon: '🗣️', title: '投诉建议', desc: '服务评价、投诉与处理进度', path: '/pages/feedback/index' },
  { icon: '❓', title: '帮助中心', desc: '常见问题与客服联系方式', path: '/pages/help-center/index' }
];

Page({
  data: {
    menus: MENUS,
    elderCount: 0,
    profile: null,
    capabilityAlertCount: 0,
    partialWarning: '',
    loadError: '',
    supportInfo: {}
  },
  onShow() {
    getApp().ensureLogin();
    if (getApp().globalData.userType === 'staff') {
      wx.navigateTo({ url: '/packageStaff/pages/staff-profile/index' });
      return;
    }
    this.loadData();
  },
  async loadData() {
    this.setData({ loadError: '', partialWarning: '', supportInfo: getApp().globalData.supportInfo || {} });
    try {
      const [elders, profile, capabilityStatusResult] = await Promise.all([
        getMyElders(),
        getProfile(),
        getCapabilityStatus()
          .then((status) => ({ status, error: null }))
          .catch((error) => ({ status: null, error }))
      ]);
      const capabilityStatus = capabilityStatusResult && capabilityStatusResult.status;
      const capabilityError = capabilityStatusResult && capabilityStatusResult.error;
      const capabilityAlertCount = countCapabilityAlerts(capabilityStatus);
      getApp().updateCapabilityAlerts(capabilityAlertCount);
      this.setData({
        elderCount: (elders || []).length,
        profile,
        capabilityAlertCount,
        partialWarning: capabilityError && !canUseMockFallback()
          ? '能力状态暂未刷新，支付、通知和安全链路请进入“能力状态”页后重试。'
          : ''
      });
    } catch (error) {
      this.setData({
        profile: null,
        elderCount: 0,
        loadError: error.message || '个人信息加载失败，请稍后重试'
      });
    }
  },
  go(e) {
    const path = e.currentTarget.dataset.path;
    wx.navigateTo({ url: path, fail: () => wx.switchTab({ url: path }) });
  },
  logout() {
    getApp().logout();
  }
});
