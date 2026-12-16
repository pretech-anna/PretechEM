import { createRouter, createWebHistory } from 'vue-router'
import type { RouteRecordRaw } from 'vue-router'
import { getToken, getUserInfo } from '@/utils/auth'

const routes: RouteRecordRaw[] = [
  { path: '/login', name: 'Login', component: () => import('@/views/login/Login.vue'), meta: { public: true } },
  {
    path: '/',
    component: () => import('@/layout/MainLayout.vue'),
    redirect: '/dashboard',
    children: [
      { path: 'dashboard', name: 'Dashboard', component: () => import('@/views/dashboard/Dashboard.vue') },
      { path: 'devices', name: 'DeviceList', component: () => import('@/views/device/DeviceList.vue') },
      { path: 'devices/:id', name: 'DeviceDetail', component: () => import('@/views/device/DeviceDetail.vue') },
      { path: 'sn-whitelist', name: 'SnWhitelist', component: () => import('@/views/sn/SnWhitelist.vue') },
      { path: 'enrollments', name: 'Enrollments', component: () => import('@/views/enrollment/EnrollmentList.vue') },
    ],
  },
  { path: '/change-password', name: 'ChangePassword', component: () => import('@/views/login/ChangePassword.vue') },
  { path: '/403', name: 'Forbidden', component: () => import('@/views/error/Forbidden.vue') },
  { path: '/:pathMatch(.*)*', name: 'NotFound', component: () => import('@/views/error/NotFound.vue') },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach((to) => {
  if (!to.meta.public && !getToken()) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  const user = getUserInfo()
  if (user?.firstLogin === 1 && to.path !== '/change-password') {
    return { path: '/change-password' }
  }
  if (user?.firstLogin !== 1 && to.path === '/change-password') {
    return { path: '/dashboard' }
  }
  return true
})

export default router
