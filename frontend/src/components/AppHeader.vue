<script setup lang="ts">
defineProps<{
  username?: string
  role?: string
}>()

defineEmits<{
  (e: 'logout'): void
}>()
</script>

<template>
  <header class="app-header">
    <div class="header-inner">
      <div class="left-area">
        <div class="brand">在线旅游产品推荐系统</div>
        <nav class="nav-links">
          <router-link to="/">首页</router-link>
          <router-link to="/products">产品查询</router-link>
          <router-link to="/orders">订单中心</router-link>
          <router-link to="/users" v-if="role === 'ADMIN'">用户管理</router-link>
          <router-link to="/provider-register" v-if="role !== 'ADMIN' && role !== 'PROVIDER'">商家注册</router-link>
          <router-link to="/profile">帮助中心</router-link>
        </nav>
      </div>
      <div class="user-menu">
        <span class="user-name">{{ username || '访客' }}<span class="role">{{ role || 'USER' }}</span></span>
        <button class="logout-btn" @click="$emit('logout')">退出</button>
      </div>
    </div>
  </header>
</template>

<style scoped>
.app-header {
  background: rgba(255, 255, 255, 0.92);
  backdrop-filter: blur(12px);
  border-bottom: 1px solid rgba(13, 148, 136, 0.1);
  border-radius: 0 0 16px 16px;
  box-shadow: 0 8px 28px rgba(15, 23, 42, 0.05);
}

.header-inner {
  max-width: 1200px;
  margin: 0 auto;
  padding: 14px 20px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
}

.left-area {
  display: flex;
  align-items: center;
  gap: 28px;
  min-width: 0;
}

.brand {
  font-size: 22px;
  font-weight: 700;
  color: #1c2b3a;
  white-space: nowrap;
}

.nav-links {
  display: flex;
  align-items: center;
  gap: 18px;
}

.nav-links a {
  text-decoration: none;
  color: #4b5a6a;
  font-size: 15px;
  line-height: 1.6;
  transition: color 0.2s ease;
}

.nav-links a.router-link-active {
  color: #0d9488;
  font-weight: 600;
}

.nav-links a:hover {
  color: #0f766e;
}

.user-menu {
  margin-left: auto;
  display: inline-flex;
  align-items: center;
  gap: 12px;
  background: #f5f9ff;
  border: 1px solid #dce9fb;
  border-radius: 8px;
  padding: 8px 12px;
}

.user-name {
  font-size: 14px;
  color: #1c2b3a;
}

.role {
  margin-left: 8px;
  color: #007bff;
  font-weight: 600;
}

.logout-btn {
  border: 0;
  background: linear-gradient(135deg, #0d9488 0%, #0f766e 100%);
  color: #fff;
  border-radius: 10px;
  padding: 8px 14px;
  cursor: pointer;
  font-size: 13px;
  font-weight: 600;
  box-shadow: 0 4px 14px rgba(13, 148, 136, 0.35);
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.logout-btn:hover {
  transform: translateY(-1px);
  box-shadow: 0 6px 18px rgba(13, 148, 136, 0.45);
}
</style>
