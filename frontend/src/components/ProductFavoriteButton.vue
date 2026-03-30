<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Star, StarFilled } from '@element-plus/icons-vue'
import { favoriteApi } from '../api'
import { useAuthStore } from '../stores/auth'

const props = defineProps<{
  productId: number
}>()

const authStore = useAuthStore()
const favorited = ref(false)
const loading = ref(false)

const isUser = computed(() => authStore.user?.roleType === 'USER')

const loadCheck = async () => {
  if (!isUser.value || !props.productId) return
  try {
    const { data } = await favoriteApi.check(props.productId)
    favorited.value = !!data.favorited
  } catch {
    favorited.value = false
  }
}

const toggle = async () => {
  if (!isUser.value) {
    ElMessage.info('请使用普通用户账号登录后收藏')
    return
  }
  loading.value = true
  try {
    const { data } = await favoriteApi.toggle(props.productId)
    favorited.value = !!data.favorited
    ElMessage.success(favorited.value ? '收藏成功' : '已取消收藏')
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '操作失败')
  } finally {
    loading.value = false
  }
}

watch(
  () => [props.productId, authStore.user?.userId, authStore.user?.roleType] as const,
  () => {
    if (isUser.value) loadCheck()
    else favorited.value = false
  },
  { immediate: true }
)
</script>

<template>
  <el-button
    v-if="isUser"
    circle
    :loading="loading"
    class="fav-btn"
    @click="toggle"
  >
    <el-icon :size="18" :style="{ color: favorited ? '#E6A23C' : '#a8abb2' }">
      <StarFilled v-if="favorited" />
      <Star v-else />
    </el-icon>
  </el-button>
</template>

<style scoped>
.fav-btn {
  flex-shrink: 0;
  border-color: #e4e7ed;
}
</style>
