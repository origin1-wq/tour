<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const route = useRoute()
const authStore = useAuthStore()

const activeMenu = computed(() => {
  const path = route.path
  const role = authStore.user?.roleType
  const isProviderLike = role === 'PROVIDER' || role === 'MERCHANT'
  if (isProviderLike) {
    if (path.startsWith('/order/create')) return '/provider/products'
    return path
  }
  /** 管理员访问 / 会重定向到看板，菜单高亮与「数据看板」一致 */
  if (role === 'ADMIN' && (path === '/' || path === '')) {
    return '/admin/dashboard'
  }
  if (path === '/' || path === '') return '/'
  if (path.startsWith('/order/create')) return '/products'
  return path
})

const roleBadge = computed(() => {
  const roleType = authStore.user?.roleType
  if (roleType === 'ADMIN') return '管理员'
  if (roleType === 'PROVIDER') return '服务提供商'
  if (roleType === 'MERCHANT') return '商户'
  return '普通用户'
})

const roleBadgeClass = computed(() => {
  const roleType = authStore.user?.roleType
  if (roleType === 'ADMIN') return 'is-admin'
  if (roleType === 'PROVIDER' || roleType === 'MERCHANT') return 'is-merchant'
  return 'is-user'
})

const menuItems = computed(() => {
  const roleType = authStore.user?.roleType
  
  if (!roleType) return []
  
  const commonItems = [
    { path: '/', name: '首页推荐', icon: '🏠' },
    { path: '/products', name: '产品列表', icon: '📦' },
    { path: '/orders', name: '我的订单', icon: '📋' },
    { path: '/notifications', name: '消息中心', icon: '🔔' },
    ...(roleType === 'USER' ? [{ path: '/favorites', name: '我的收藏', icon: '⭐' }] : []),
    { path: '/profile', name: '个人中心', icon: '👤' }
  ]
  
  /** 管理员工作台：不设「首页推荐」（与数据看板路由重复）；数据看板为唯一首页入口 */
  if (roleType === 'ADMIN') {
    return [
      { path: '/admin/dashboard', name: '数据看板', icon: '📊' },
      { path: '/products', name: '产品大厅', icon: '🛒' },
      { path: '/admin/products', name: '产品管理', icon: '📦' },
      { path: '/orders', name: '全部订单', icon: '📋' },
      { path: '/admin/orders', name: '订单监控', icon: '📈' },
      { path: '/users', name: '用户管理', icon: '👥' },
      { path: '/admin/logs', name: '操作日志', icon: '📝' },
      { path: '/admin/recommend-rules', name: '推荐引擎', icon: '🧠' },
      { path: '/notifications', name: '消息中心', icon: '🔔' },
      { path: '/profile', name: '个人中心', icon: '👤' }
    ]
  }
  
  if (roleType === 'PROVIDER' || roleType === 'MERCHANT') {
    return [
      { path: '/provider/dashboard', name: '数据看板', icon: '📊' },
      { path: '/provider/products', name: '我的产品', icon: '📦' },
      { path: '/provider/orders', name: '订单处理', icon: '📋' },
      { path: '/notifications', name: '消息中心', icon: '🔔' },
      { path: '/profile', name: '个人中心', icon: '👤' }
    ]
  }
  
  return commonItems
})
</script>

<template>
  <aside class="sidebar">
    <div class="sidebar-brand">
      <div class="brand-mark" aria-hidden="true">✈</div>
      <div class="brand-text">
        <span class="brand-name">Tour</span>
        <span class="brand-sub">旅行推荐</span>
      </div>
    </div>
    <div class="sidebar-header">
      <span class="role-badge" :class="roleBadgeClass">{{ roleBadge }}</span>
    </div>
    <el-scrollbar class="sidebar-scroll" height="100%">
      <nav class="sidebar-nav" aria-label="主导航">
        <el-menu
          :default-active="activeMenu"
          router
          :unique-opened="true"
          class="sidebar-menu"
          text-color="#475569"
          active-text-color="#ffffff"
          background-color="transparent"
        >
          <el-menu-item
            v-for="item in menuItems"
            :key="item.path"
            :index="item.path"
            class="menu-item"
          >
            <span class="icon">{{ item.icon }}</span>
            <span class="name">{{ item.name }}</span>
          </el-menu-item>
        </el-menu>
      </nav>
    </el-scrollbar>
  </aside>
</template>

<style scoped>
.sidebar {
  width: 228px;
  background: linear-gradient(180deg, #ffffff 0%, #f8fafc 100%);
  border-right: 1px solid rgba(13, 148, 136, 0.1);
  height: 100vh;
  position: fixed;
  left: 0;
  top: 0;
  padding-top: 0;
  box-shadow: 4px 0 24px rgba(15, 23, 42, 0.04);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.sidebar-brand {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 20px 18px 16px;
  border-bottom: 1px solid rgba(13, 148, 136, 0.08);
  flex-shrink: 0;
}

.brand-mark {
  width: 44px;
  height: 44px;
  border-radius: 14px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 22px;
  background: linear-gradient(145deg, #14b8a6 0%, #0d9488 50%, #0f766e 100%);
  box-shadow: 0 8px 20px rgba(13, 148, 136, 0.35);
}

.brand-text {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.brand-name {
  font-size: 20px;
  font-weight: 800;
  letter-spacing: -0.03em;
  background: linear-gradient(90deg, #0f766e, #0ea5e9);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}

.brand-sub {
  font-size: 11px;
  color: #64748b;
  font-weight: 500;
}

.sidebar-header {
  padding: 12px 18px 16px;
  border-bottom: 1px solid rgba(226, 232, 240, 0.9);
  flex-shrink: 0;
}

/** 菜单区：占满侧栏剩余高度，仅纵向滚动，背景与侧栏渐变一致 */
.sidebar-scroll {
  flex: 1 1 0;
  min-height: 0;
  background: transparent;
}

.sidebar-scroll :deep(.el-scrollbar) {
  height: 100%;
  background: transparent;
}

.sidebar-scroll :deep(.el-scrollbar__wrap) {
  overflow-x: hidden !important;
  background: transparent;
}

.sidebar-scroll :deep(.el-scrollbar__view) {
  background: transparent;
}

/** 隐藏横向滚动条轨道（若内容偶发撑宽） */
.sidebar-scroll :deep(.el-scrollbar__bar.is-horizontal) {
  display: none;
}

.role-badge {
  display: inline-block;
  padding: 6px 14px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 600;
}

.role-badge.is-user {
  background: linear-gradient(135deg, #ccfbf1 0%, #99f6e4 100%);
  color: #0f766e;
  border: 1px solid rgba(13, 148, 136, 0.2);
}

.role-badge.is-admin {
  background: linear-gradient(135deg, #fee2e2 0%, #fecaca 100%);
  color: #b91c1c;
  border: 1px solid rgba(239, 68, 68, 0.25);
}

.role-badge.is-merchant {
  background: linear-gradient(135deg, #fef3c7 0%, #fde68a 100%);
  color: #b45309;
  border: 1px solid rgba(245, 158, 11, 0.35);
}

.sidebar-nav {
  padding: 10px 0 20px;
  min-height: min-content;
}

.sidebar-menu {
  border: none;
  background: transparent;
}

.sidebar-menu:deep(.el-menu-item) {
  height: 46px;
  line-height: 46px;
  padding: 0 14px;
  margin: 0 10px 6px;
  border-radius: 12px;
  transition: all 0.2s ease;
}

.sidebar-menu:deep(.el-menu-item:hover) {
  background: rgba(13, 148, 136, 0.08) !important;
  transform: translateX(3px);
}

.sidebar-menu:deep(.el-menu-item.is-active) {
  background: linear-gradient(135deg, #0d9488 0%, #0f766e 100%) !important;
  color: #fff !important;
  box-shadow: 0 6px 16px rgba(13, 148, 136, 0.35);
}

.sidebar-menu:deep(.el-menu-item.is-active .icon) {
  color: #fff !important;
}

.icon {
  font-size: 18px;
  margin-right: 8px;
  color: inherit;
}

.name {
  font-size: 14px;
  font-weight: 500;
}
</style>
