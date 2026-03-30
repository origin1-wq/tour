import { createRouter, createWebHistory } from 'vue-router'
import LoginView from '../views/LoginView.vue'
import ProviderRegisterView from '../views/ProviderRegisterView.vue'
import MainLayout from '../layouts/MainLayout.vue'
import RecommendView from '../views/RecommendView.vue'
import ProductQueryView from '../views/ProductQueryView.vue'
import OrderView from '../views/OrderView.vue'
import OrderCreateView from '../views/OrderCreate.vue'
import ProfileView from '../views/ProfileView.vue'
import UserManageView from '../views/UserManageView.vue'
import AdminDashboard from '../views/AdminDashboard.vue'
import ProductManage from '../views/ProductManage.vue'
import OrderManage from '../views/OrderManage.vue'
import AuditView from '../views/AuditView.vue'
import RecommendRulesView from '../views/RecommendRulesView.vue'
import ProviderProducts from '../views/ProviderProducts.vue'
import ProviderOrders from '../views/ProviderOrders.vue'
import FavoritesView from '../views/FavoritesView.vue'
import NotificationsView from '../views/NotificationsView.vue'
import { useAuthStore } from '../stores/auth'

/** 无需登录即可访问（与 router.beforeEach 中 token 判断一致） */
export const PUBLIC_PATHS = ['/login', '/provider-register'] as const

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/login', component: LoginView },
    { path: '/provider-register', component: ProviderRegisterView },
    {
      path: '/',
      component: MainLayout,
      children: [
        { path: '', component: RecommendView },
        { path: 'products', component: ProductQueryView },
        { path: 'orders', component: OrderView },
        { path: 'favorites', component: FavoritesView },
        { path: 'order/create/:productId', component: OrderCreateView },
        { path: 'profile', component: ProfileView },
        { path: 'notifications', component: NotificationsView },
        { path: 'users', component: UserManageView },
        { path: 'admin/dashboard', component: AdminDashboard },
        { path: 'admin/products', component: ProductManage },
        { path: 'admin/orders', component: OrderManage },
        { path: 'admin/logs', component: AuditView },
        { path: 'admin/recommend-rules', component: RecommendRulesView },
        { path: 'provider/dashboard', component: AdminDashboard },
        { path: 'provider/products', component: ProviderProducts },
        { path: 'provider/orders', component: ProviderOrders }
      ]
    }
  ]
})

router.beforeEach(async (to) => {
  const token = localStorage.getItem('token')
  const isPublic = PUBLIC_PATHS.includes(to.path as (typeof PUBLIC_PATHS)[number])

  if (!isPublic && !token) {
    return '/login'
  }
  if (isPublic && token) {
    return '/'
  }

  const authStore = useAuthStore()
  if (token && !authStore.user && !isPublic) {
    try {
      await authStore.fetchMe()
    } catch {
      localStorage.removeItem('token')
      localStorage.removeItem('user')
      return '/login'
    }
  }

  const roleType = authStore.user?.roleType
  if (!isPublic && !roleType) {
    return '/login'
  }

  const isProviderLike = roleType === 'PROVIDER' || roleType === 'MERCHANT'

  /** 商户/服务商：禁止进入 C 端「产品查询」「我的订单」，统一到商户工作台 */
  if (!isPublic && isProviderLike) {
    if (to.path === '/products') {
      return '/provider/products'
    }
    if (to.path === '/orders') {
      return '/provider/orders'
    }
  }

  const adminRoutes = ['/users', '/admin/']
  const providerRoutes = ['/provider/']

  if (roleType !== 'ADMIN' && adminRoutes.some((route) => to.path.startsWith(route))) {
    return '/'
  }
  if (
    roleType !== 'PROVIDER' &&
    roleType !== 'MERCHANT' &&
    providerRoutes.some((route) => to.path.startsWith(route))
  ) {
    return '/'
  }

  if (to.path === '/favorites' && roleType !== 'USER') {
    return '/'
  }

  if (to.path === '/') {
    if (roleType === 'ADMIN') return '/admin/dashboard'
    if (isProviderLike) return '/provider/dashboard'
    // 普通用户保留首页「推荐」视图，不再强制跳转到订单页（订单请从侧栏「我的订单」进入）
  }

  return true
})

export default router
