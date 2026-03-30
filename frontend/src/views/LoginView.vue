<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../stores/auth'

const authStore = useAuthStore()
const router = useRouter()
const loading = ref(false)
const mode = ref<'login' | 'register'>('login')
const preferenceTags = ref<string[]>([])
const PREFERENCE_TAG_OPTIONS = ['海岛', '文化', '美食', '亲子', '自然风光', '冬季']
const form = reactive({
  username: '',
  password: '',
  phone: '',
  role: 'USER'
})

const submit = async () => {
  if (!form.username.trim()) {
    ElMessage.warning('请输入用户名')
    return
  }
  if (!form.password) {
    ElMessage.warning('请输入密码')
    return
  }
  if (mode.value === 'register') {
    if (!form.phone.trim()) {
      ElMessage.warning('请输入手机号')
      return
    }
    if (form.password.length < 6) {
      ElMessage.warning('密码长度至少 6 位')
      return
    }
  }

  loading.value = true
  try {
    if (mode.value === 'login') {
      await authStore.login(form.username, form.password)
      ElMessage.success('登录成功')
      await router.push('/')
    } else {
      const prefStr =
        form.role === 'USER' && preferenceTags.value.length > 0 ? preferenceTags.value.join(',') : undefined
      await authStore.register(form.username, form.password, form.phone, form.role, prefStr)
      ElMessage.success('注册成功')
      await router.push('/')
    }
  } catch (e: any) {
    console.error('操作失败:', e)
    ElMessage.error(e?.response?.data?.message || e?.message || '操作失败')
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="page">
    <div class="page-bg" aria-hidden="true" />
    <div class="shell">
      <aside class="hero-side">
        <div class="hero-badge">智能推荐 · 精选线路</div>
        <h1 class="hero-title">发现下一程<br /><span class="hero-accent">山海与远方</span></h1>
        <p class="hero-desc">
          根据偏好与热度为你组合推荐；安全下单、实名出行人、企业级服务稳定可靠。
        </p>
        <ul class="hero-points">
          <li>个性化推荐与热门榜单</li>
          <li>产品详情与评价一目了然</li>
          <li>订单与消息中心统一入口</li>
        </ul>
      </aside>
      <el-card class="card" shadow="never">
      <h2 class="card-title">{{ mode === 'login' ? '欢迎回来' : '创建账号' }}</h2>
      <p class="card-sub">{{ mode === 'login' ? '登录后继续你的旅程' : '填写信息，开启个性化推荐' }}</p>
      <el-form @submit.prevent="submit">
        <el-form-item label="用户名">
          <el-input v-model="form.username" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="form.password" type="password" show-password />
        </el-form-item>
        <el-form-item label="手机号" v-if="mode === 'register'">
          <el-input v-model="form.phone" placeholder="请输入手机号" />
        </el-form-item>
        <el-form-item label="角色" v-if="mode === 'register'">
          <el-radio-group v-model="form.role">
            <el-radio label="USER">普通用户</el-radio>
            <el-radio label="MERCHANT">商户</el-radio>
            <el-radio label="PROVIDER">服务提供商</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="mode === 'register' && form.role === 'USER'" label="旅游偏好">
          <el-checkbox-group v-model="preferenceTags" class="pref-group">
            <el-checkbox v-for="t in PREFERENCE_TAG_OPTIONS" :key="t" :label="t" border>
              {{ t }}
            </el-checkbox>
          </el-checkbox-group>
          <p class="pref-hint">可多选，用于冷启动个性化推荐（可选）</p>
        </el-form-item>
        <el-button :loading="loading" type="primary" @click="submit" style="width: 100%">
          {{ mode === 'login' ? '登录' : '注册' }}
        </el-button>
      </el-form>
      <el-button text type="primary" class="switch-mode" @click="mode = mode === 'login' ? 'register' : 'login'">
        {{ mode === 'login' ? '没有账号？去注册' : '已有账号？去登录' }}
      </el-button>
    </el-card>
    </div>
  </div>
</template>

<style scoped>
.page {
  min-height: 100vh;
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 32px 20px;
  position: relative;
  overflow: hidden;
}

.page-bg {
  position: absolute;
  inset: 0;
  background:
    radial-gradient(ellipse 80% 50% at 20% 0%, rgba(20, 184, 166, 0.25), transparent),
    radial-gradient(ellipse 60% 40% at 80% 60%, rgba(249, 115, 22, 0.12), transparent),
    linear-gradient(165deg, #0f766e 0%, #134e4a 45%, #0b1324 100%);
  z-index: 0;
}

.page-bg::after {
  content: '';
  position: absolute;
  inset: 0;
  background-image: url("data:image/svg+xml,%3Csvg width='60' height='60' viewBox='0 0 60 60' xmlns='http://www.w3.org/2000/svg'%3E%3Cg fill='none' fill-rule='evenodd'%3E%3Cg fill='%23ffffff' fill-opacity='0.04'%3E%3Cpath d='M36 34v-4h-2v4h-4v2h4v4h2v-4h4v-2h-4zm0-30V0h-2v4h-4v2h4v4h2V6h4V4h-4zM6 34v-4H4v4H0v2h4v4h2v-4h4v-2H6zM6 4V0H4v4H0v2h4v4h2V6h4V4H6z'/%3E%3C/g%3E%3C/g%3E%3C/svg%3E");
  opacity: 0.9;
}

.shell {
  position: relative;
  z-index: 1;
  display: flex;
  max-width: 960px;
  width: 100%;
  border-radius: 20px;
  overflow: hidden;
  box-shadow:
    0 25px 80px rgba(0, 0, 0, 0.35),
    0 0 0 1px rgba(255, 255, 255, 0.08);
}

.hero-side {
  flex: 1;
  min-width: 0;
  padding: 40px 36px;
  color: #ecfdf5;
  display: flex;
  flex-direction: column;
  justify-content: center;
  background: linear-gradient(160deg, rgba(15, 118, 110, 0.5) 0%, rgba(15, 23, 42, 0.35) 100%);
  backdrop-filter: blur(8px);
}

.hero-badge {
  display: inline-block;
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 0.08em;
  text-transform: uppercase;
  color: rgba(204, 251, 241, 0.95);
  margin-bottom: 16px;
}

.hero-title {
  margin: 0 0 16px;
  font-size: 28px;
  font-weight: 800;
  line-height: 1.25;
  letter-spacing: -0.02em;
}

.hero-accent {
  background: linear-gradient(90deg, #fde68a, #fb923c);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}

.hero-desc {
  margin: 0 0 20px;
  font-size: 14px;
  line-height: 1.7;
  color: rgba(226, 232, 240, 0.92);
  max-width: 320px;
}

.hero-points {
  margin: 0;
  padding-left: 18px;
  font-size: 13px;
  line-height: 1.9;
  color: rgba(167, 243, 208, 0.95);
}

.card {
  flex: 0 0 400px;
  max-width: 100%;
  border: none !important;
  border-radius: 0 !important;
  box-shadow: none !important;
}

.card :deep(.el-card__body) {
  padding: 32px 28px 28px;
  background: #ffffff;
}

.card-title {
  margin: 0 0 6px;
  font-size: 22px;
  font-weight: 700;
  color: #0f172a;
}

.card-sub {
  margin: 0 0 20px;
  font-size: 13px;
  color: #64748b;
}

.switch-mode {
  margin-top: 8px;
  width: 100%;
}

.pref-group {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.pref-hint {
  margin: 8px 0 0;
  font-size: 12px;
  color: #909399;
  line-height: 1.4;
}

@media (max-width: 768px) {
  .shell {
    flex-direction: column;
    max-width: 440px;
  }
  .hero-side {
    padding: 28px 24px;
  }
  .hero-title {
    font-size: 22px;
  }
  .card {
    flex: none;
    width: 100%;
  }
}

.role-tabs {
  margin-bottom: 20px;
  text-align: center;
}

.switch-links {
  margin-top: 20px;
  display: flex;
  gap: 12px;
  justify-content: center;
}

.switch-links .el-button.is-active {
  color: #409eff;
  border-color: #409eff;
  background-color: #ecf5ff;
}
</style>
