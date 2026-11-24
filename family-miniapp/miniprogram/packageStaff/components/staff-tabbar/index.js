// 员工端五个一级入口；员工页在分包内，原生 tabBar 只能挂主包页面，所以用自绘底栏 + reLaunch
const TABS = [
  { key: 'home', text: '工作台', icon: 'home', path: '/packageStaff/pages/staff-home/index' },
  { key: 'elders', text: '长者', icon: 'elder', path: '/packageStaff/pages/staff-elder-card/index' },
  { key: 'tasks', text: '待办', icon: 'tasks', path: '/packageStaff/pages/staff-tasks/index' },
  { key: 'messages', text: '消息', icon: 'messages', path: '/packageStaff/pages/staff-notices/index' },
  { key: 'me', text: '我的', icon: 'me', path: '/packageStaff/pages/staff-profile/index' }
];

Component({
  properties: {
    current: { type: String, value: 'home' }
  },
  data: { tabs: TABS },
  methods: {
    onTap(e) {
      const { key, path } = e.currentTarget.dataset;
      if (key !== this.data.current) {
        wx.reLaunch({ url: path });
      }
    }
  }
});
