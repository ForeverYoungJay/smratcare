import type { RouteRecordRaw } from 'vue-router'
import { redirectPreservingLocation } from './routeAliases'
import { ADMIN_CENTERS } from '../views/oa/center/adminTabs'

/**
 * 行政管理：菜单只保留 6 个主页面（工作台 + 5 个标签页），原有功能页保留路由（菜单隐藏），
 * 作为主页面的标签嵌入，权限仍以各自路由 meta.roles 为准。人事管理不在此模块。
 */
function adminCenter(key: string, name: string): RouteRecordRaw {
  const config = ADMIN_CENTERS[key]
  return { path: key, name, component: () => import('../views/medical/center/TabbedCenter.vue'), props: config, meta: { title: config.title } }
}

export const administrationRoutes: RouteRecordRaw[] = [
  {
        path: 'oa',
        name: 'OA',
        meta: {
          title: '行政管理',
          icon: 'ApartmentOutlined',
          navSection: 'support',
          navOrder: 100,
          navPinned: true,
          roles: [
            'STAFF',
            'HR_EMPLOYEE', 'HR_MINISTER',
            'MEDICAL_EMPLOYEE', 'MEDICAL_MINISTER',
            'NURSING_EMPLOYEE', 'NURSING_MINISTER',
            'FINANCE_EMPLOYEE', 'FINANCE_MINISTER',
            'LOGISTICS_EMPLOYEE', 'LOGISTICS_MINISTER',
            'MARKETING_EMPLOYEE', 'MARKETING_MINISTER',
            'DIRECTOR', 'SYS_ADMIN', 'ADMIN'
          ]
        },
        redirect: '/oa/workbench',
        // 审批中心、通知公告、文档中心同时是各部门「我的办公」入口，保持可见；其余原功能页菜单隐藏
        children: [
          {
            path: 'workbench',
            name: 'OaWorkbench',
            component: () => import('../views/oa/center/AdminWorkbench.vue'),
            meta: { title: '行政工作台' }
          },
          adminCenter('family', 'OaFamily'),
          adminCenter('collaboration', 'OaCollaboration'),
          adminCenter('services', 'OaServices'),
          adminCenter('culture', 'OaCulture'),
          adminCenter('library', 'OaLibrary'),
          {
            path: 'overview',
            name: 'OaOverview',
            redirect: '/oa/workbench',
            meta: { title: '行政中心（已并入行政工作台）', hidden: true }
          },
          {
            path: 'family-service',
            name: 'OaFamilyService',
            component: () => import('../views/operations/FamilyServiceCenter.vue'),
            meta: { title: '家属服务中心', hidden: true }
          },
          {
            path: 'family-binding-review',
            name: 'OaFamilyBindingReview',
            component: () => import('../views/elder/FamilyBindingReview.vue'),
            meta: { title: '家属绑定审核', hidden: true }
          },
          {
            path: 'family-users',
            name: 'OaFamilyUsers',
            component: () => import('../views/elder/Family.vue'),
            meta: { title: '家属账号与绑定', hidden: true }
          },
          {
            path: 'family-service-health',
            name: 'OaFamilyServiceHealth',
            component: () => import('../views/operations/FamilyServiceHealthCenter.vue'),
            meta: { title: '家属服务健康中心', hidden: true }
          },
          {
            path: 'family-recharge',
            name: 'OaFamilyRechargeLedger',
            component: () => import('../views/operations/FamilyRechargeLedgerCenter.vue'),
            meta: { title: '家属充值台账', hidden: true }
          },
          {
            path: 'work-execution',
            name: 'OaWorkExecution',
            meta: { title: '协同办公', hidden: true },
            redirect: '/oa/work-execution/task',
            children: [
              {
                path: 'task',
                name: 'OaTask',
                component: () => import('../views/oa/Task.vue'),
                meta: { title: '任务管理', hidden: true }
              },
              {
                path: 'family-communication',
                name: 'OaFamilyCommunication',
                component: () => import('../views/oa/FamilyCommunication.vue'),
                meta: { title: '家属反馈与沟通', hidden: true }
              },
              {
                path: 'calendar',
                name: 'OaCalendar',
                redirect: redirectPreservingLocation('/workbench/schedule'),
                meta: { title: '行政日历 / 协同日历', hidden: true, legacy: true, searchable: false }
              },
              {
                path: 'daily-report',
                name: 'OaDailyReport',
                component: () => import('../views/oa/DailyReport.vue'),
                meta: { title: '日总结', hidden: true }
              },
              {
                path: 'weekly-report',
                name: 'OaWeeklyReport',
                component: () => import('../views/oa/WeeklyReport.vue'),
                meta: { title: '周总结', hidden: true }
              },
              {
                path: 'monthly-report',
                name: 'OaMonthlyReport',
                component: () => import('../views/oa/MonthlyReport.vue'),
                meta: { title: '月总结', hidden: true }
              },
              {
                path: 'yearly-report',
                name: 'OaYearlyReport',
                component: () => import('../views/oa/YearlyReport.vue'),
                meta: { title: '年总结', hidden: true }
              },
              {
                path: 'attendance-leave',
                name: 'OaWorkExecutionAttendanceLeave',
                redirect: '/oa/attendance-leave',
                meta: { title: '考勤与请假（兼容）', hidden: true }
              }
            ]
          },
          {
            path: 'life',
            name: 'OaLife',
            meta: { title: '生活服务', hidden: true },
            redirect: '/oa/life/birthday',
            children: [
              {
                path: 'birthday',
                name: 'OaLifeBirthday',
                component: () => import('../views/life/Birthday.vue'),
                meta: { title: '会员生日', hidden: true }
              },
              {
                path: 'room-cleaning',
                name: 'OaLifeRoomCleaning',
                component: () => import('../views/life/RoomCleaning.vue'),
                meta: { title: '房间打扫', hidden: true }
              },
              {
                path: 'maintenance',
                name: 'OaLifeMaintenance',
                component: () => import('../views/life/Maintenance.vue'),
                meta: { title: '维修管理', hidden: true }
              }
            ]
          },
          {
            path: 'staff',
            name: 'OaStaff',
            redirect: '/hr/profile/basic',
            meta: { title: '员工档案（兼容）', hidden: true }
          },
          {
            path: 'card',
            name: 'OaCard',
            meta: { title: '一卡通', hidden: true },
            redirect: '/oa/card/account',
            children: [
              {
                path: 'account',
                name: 'OaCardAccount',
                component: () => import('../views/card/Account.vue'),
                meta: { title: '卡务管理', hidden: true }
              },
              {
                path: 'recharge',
                name: 'OaCardRecharge',
                component: () => import('../views/card/Recharge.vue'),
                meta: { title: '充值记录', hidden: true }
              },
              {
                path: 'consume',
                name: 'OaCardConsume',
                component: () => import('../views/card/Consume.vue'),
                meta: { title: '消费记录', hidden: true }
              }
            ]
          },
          {
            path: 'survey',
            name: 'OaSurvey',
            meta: { title: '满意度问卷（兼容）', hidden: true },
            redirect: '/oa/activity-center/survey-manage',
            children: [
              {
                path: 'manage',
                name: 'OaSurveyManage',
                redirect: redirectPreservingLocation('/oa/activity-center/survey-manage'),
                meta: { title: '问卷管理（兼容）', hidden: true, legacy: true, searchable: false }
              },
              {
                path: 'stats',
                name: 'OaSurveyStats',
                redirect: redirectPreservingLocation('/oa/activity-center/survey-stats'),
                meta: { title: '问卷统计（兼容）', hidden: true, legacy: true, searchable: false }
              }
            ]
          },
          {
            path: 'knowledge',
            name: 'OaKnowledge',
            component: () => import('../views/oa/Knowledge.vue'),
            meta: { title: '知识库', hidden: true }
          },
          {
            path: 'group-settings',
            name: 'OaGroupSettings',
            component: () => import('../views/oa/GroupSettings.vue'),
            meta: { title: '分组设置（兼容）', hidden: true }
          },
          {
            path: 'notice',
            name: 'OaNotice',
            component: () => import('../views/oa/Notice.vue'),
            meta: { title: '通知公告' }
          },
          {
            path: 'activity-center',
            name: 'OaActivityCenter',
            meta: { title: '活动与文化', hidden: true },
            redirect: '/oa/activity-center/plan',
            children: [
              {
                path: 'plan',
                name: 'OaActivityCenterPlan',
                component: () => import('../views/oa/ActivityPlan.vue'),
                meta: { title: '活动中心', hidden: true }
              },
              {
                path: 'records',
                name: 'OaActivityCenterRecords',
                component: () => import('../views/life/Activity.vue'),
                meta: { title: '活动记录', hidden: true }
              },
              {
                path: 'survey-manage',
                name: 'OaActivityCenterSurveyManage',
                component: () => import('../views/survey/Template.vue'),
                meta: { title: '满意度调查', hidden: true }
              },
              {
                path: 'survey-stats',
                name: 'OaActivityCenterSurveyStats',
                component: () => import('../views/survey/Stats.vue'),
                meta: { title: '调查统计', hidden: true }
              }
            ]
          },
          {
            path: 'activity',
            name: 'OaActivity',
            redirect: redirectPreservingLocation('/oa/activity-center/records'),
            meta: { title: '活动管理（兼容）', hidden: true, legacy: true, searchable: false }
          },
          {
            path: 'activity-plan',
            name: 'OaActivityPlan',
            redirect: redirectPreservingLocation('/oa/activity-center/plan'),
            meta: { title: '活动计划（兼容）', hidden: true, legacy: true, searchable: false }
          },
          {
            path: 'reward-punishment',
            name: 'OaRewardPunishment',
            redirect: '/hr/performance/reward-punishment',
            meta: { title: '奖惩管理（兼容）', hidden: true }
          },
          {
            path: 'training',
            name: 'OaTraining',
            redirect: '/hr/development/records',
            meta: { title: '培训管理（兼容）', hidden: true }
          },
          {
            path: 'portal',
            name: 'OaPortal',
            redirect: redirectPreservingLocation('/workbench'),
            meta: { title: '门户与待办（兼容）', hidden: true, legacy: true, searchable: false }
          },
          {
            path: 'my-info',
            name: 'OaMyInfo',
            redirect: redirectPreservingLocation('/workbench/my-info'),
            meta: { title: '我的信息（兼容）', hidden: true, legacy: true, searchable: false }
          },
          {
            path: 'todo',
            name: 'OaTodo',
            redirect: redirectPreservingLocation('/workbench/todo'),
            meta: { title: '待办事项（兼容）', hidden: true, legacy: true, searchable: false }
          },
          {
            path: 'approval',
            name: 'OaApproval',
            component: () => import('../views/oa/Approval.vue'),
            meta: { title: '审批中心' }
          },
          {
            path: 'staff-collaboration',
            name: 'OaStaffCollaboration',
            component: () => import('../views/oa/StaffCollaborationCenter.vue'),
            meta: { title: '跨部门协同流程', hidden: true }
          },
          {
            path: 'employee-suggestions',
            name: 'OaEmployeeSuggestions',
            component: () => import('../views/oa/EmployeeSuggestionCenter.vue'),
            meta: { title: '员工建议中心', hidden: true }
          },
          {
            path: 'attendance-leave',
            name: 'OaAttendanceLeave',
            redirect: redirectPreservingLocation('/workbench/attendance'),
            meta: { title: '考勤与请假（兼容）', hidden: true, legacy: true, searchable: false }
          },
          {
            path: 'document',
            name: 'OaDocument',
            component: () => import('../views/oa/Document.vue'),
            meta: { title: '文档中心' }
          },
          {
            path: 'work-report',
            name: 'OaWorkReport',
            redirect: redirectPreservingLocation('/workbench/reports'),
            meta: { title: '工作总结（兼容）', hidden: true, legacy: true, searchable: false }
          }
        ]
      }
]
