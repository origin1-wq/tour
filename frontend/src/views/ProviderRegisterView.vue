<script setup lang="ts">
import { ref, reactive } from 'vue'
import { ElMessage } from 'element-plus'
import { authApi } from '../api'
import { useRouter } from 'vue-router'

const router = useRouter()

const loading = ref(false)
const form = reactive({
  username: '',
  password: '',
  phone: '',
  confirmPassword: ''
})

const validateForm = () => {
  if (!form.username) {
    ElMessage.error('请输入用户名')
    return false
  }
  if (!form.password) {
    ElMessage.error('请输入密码')
    return false
  }
  if (!form.phone) {
    ElMessage.error('请输入手机号')
    return false
  }
  if (form.password !== form.confirmPassword) {
    ElMessage.error('两次密码输入不一致')
    return false
  }
  return true
}

const register = async () => {
  if (!validateForm()) return
  
  loading.value = true
  try {
    await authApi.register({
      username: form.username,
      password: form.password,
      phone: form.phone,
      role: 'PROVIDER'
    })
    ElMessage.success('注册成功，请登录')
    router.push('/login')
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '注册失败')
  } finally {
    loading.value = false
  }
}

const goBack = () => {
  router.push('/login')
}
</script>

<template>
  <div class="register-page">
    <el-card class="register-card">
      <template #header>商家注册</template>
      <el-form :model="form" label-width="100px" class="register-form">
        <el-form-item label="用户名">
          <el-input v-model="form.username" placeholder="请输入用户名" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="form.phone" placeholder="请输入手机号" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="form.password" type="password" placeholder="请输入密码" show-password />
        </el-form-item>
        <el-form-item label="确认密码">
          <el-input v-model="form.confirmPassword" type="password" placeholder="请再次输入密码" show-password />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="register" :loading="loading" style="width: 100%">注册</el-button>
          <el-button @click="goBack">返回登录</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<style scoped>
.register-page {
  width: 100%;
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.register-card {
  width: 400px;
  border-radius: 10px;
}

.register-form {
  padding: 20px 0;
}
</style>