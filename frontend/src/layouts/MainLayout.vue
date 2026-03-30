<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { useNotificationStore } from '../stores/notifications'
import Sidebar from '../components/Sidebar.vue'
import { UserFilled, Bell } from '@element-plus/icons-vue'

const router = useRouter()
const authStore = useAuthStore()
const notificationStore = useNotificationStore()

const username = computed(() => authStore.user?.username || '未登录用户')
const userAvatar = computed(() => authStore.user?.avatar || '')

const goNotifications = () => {
  void router.push('/notifications')
}

const logout = async () => {
  authStore.logout()
  await router.push('/login')
}

onMounted(async () => {
  if (!authStore.user && localStorage.getItem('token')) {
    await authStore.fetchMe()
  }
  await notificationStore.fetchUnread()
})
</script>

<template>
  <div class="dashboard-layout">
    <Sidebar />
    <section class="main">
      <header class="main-header">
        <div class="header-title">在线旅游产品推荐系统</div>
        <div class="user-area">
          <el-badge
            :value="notificationStore.unreadCount"
            :hidden="notificationStore.unreadCount === 0"
            :max="99"
            class="bell-badge"
          >
            <el-button circle class="bell-btn" title="消息中心" @click="goNotifications">
              <el-icon :size="20"><Bell /></el-icon>
            </el-button>
          </el-badge>
          <el-avatar
            :size="40"
            :src="userAvatar"
            :icon="UserFilled"
            class="header-avatar"
          >
            <el-icon :size="20"><UserFilled /></el-icon>
          </el-avatar>
          <span class="username">{{ username }}</span>
          <button class="logout-btn" @click="logout">退出</button>
        </div>
      </header>
      <main class="content-area">
        <router-view />
      </main>
    </section>
  </div>
</template>

<style scoped>
.dashboard-layout {
  min-height: 100vh;
  display: flex;
  background: linear-gradient(145deg, #f0fdfa 0%, #f8fafc 35%, #f1f5f9 100%);
}

.sidebar {
  width: 228px;
  flex-shrink: 0;
  position: fixed;
  left: 0;
  top: 0;
  height: 100vh;
  z-index: 100;
}

.main {
  flex: 1;
  min-width: 0;
  margin-left: 228px;
  display: flex;
  flex-direction: column;
}

.main-header {
  height: 64px;
  margin: 16px 16px 0;
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.88);
  backdrop-filter: blur(12px);
  border: 1px solid rgba(13, 148, 136, 0.12);
  box-shadow: 0 8px 32px rgba(15, 23, 42, 0.06);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 22px;
}

.header-title {
  background: linear-gradient(105deg, #0f766e 0%, #0d9488 40%, #0ea5e9 100%);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
  font-size: 18px;
  font-weight: 700;
  letter-spacing: -0.02em;
}

.user-area {
  display: inline-flex;
  align-items: center;
  gap: 12px;
}

.bell-badge :deep(.el-badge__content) {
  border: 2px solid #fff;
}

.bell-btn {
  border: 1px solid #e7eff9;
  background: #f8fafc;
  color: #1f3550;
}

.bell-btn:hover {
  background: #eef6ff;
  border-color: #b3d8ff;
  color: #007bff;
}

.header-avatar {
  border: 2px solid #e7eff9;
  cursor: pointer;
  transition: all 0.2s ease;
}

.header-avatar:hover {
  transform: scale(1.05);
  border-color: #1f3550;
}

.username {
  font-size: 14px;
  color: #2d4661;
  font-weight: 500;
}

.logout-btn {
  border: 0;
  background: linear-gradient(135deg, #0d9488 0%, #0f766e 100%);
  color: #fff;
  border-radius: 10px;
  padding: 8px 16px;
  cursor: pointer;
  font-size: 13px;
  font-weight: 600;
  transition: transform 0.2s ease, box-shadow 0.2s ease;
  box-shadow: 0 4px 14px rgba(13, 148, 136, 0.35);
}

.logout-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(13, 148, 136, 0.45);
}

.content-area {
  padding: 16px 20px 28px;
  flex: 1;
  background: transparent;
  border-radius: 16px;
  min-height: calc(100vh - 96px);
}
</style>
