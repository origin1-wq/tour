<script setup lang="ts">
import { ref, onMounted, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import dayjs from 'dayjs'
import { auditApi } from '../api'
import { useAuthStore } from '../stores/auth'

type AuditLog = {
  auditId: number
  userId?: number | null
  username: string
  action: string
  details: string
  timestamp: string
}

const authStore = useAuthStore()
const loading = ref(false)
const logs = ref<AuditLog[]>([])
const totalElements = ref(0)
const currentPage = ref(1)
const pageSize = ref(20)
const actionFilter = ref('')

const ACTION_LABELS: Record<string, string> = {
  LOGIN: '登录',
  REGISTER: '注册',
  CREATE_PRODUCT: '创建产品',
  UPDATE_PRODUCT: '更新产品',
  DELETE_PRODUCT: '删除产品',
  AUDIT_PRODUCT: '审核产品',
  CREATE_ORDER: '创建订单',
  PAY_ORDER: '支付订单',
  CANCEL_ORDER: '取消订单',
  PROCESS_REFUND: '处理退款',
  UPDATE_ORDER: '更新订单',
  DELETE_ORDER: '删除订单',
  CREATE_USER: '创建用户',
  UPDATE_USER: '更新用户',
  DELETE_USER: '删除用户',
  UPDATE_PROFILE: '更新资料',
  CREATE_MERCHANT: '创建商户',
  UPDATE_MERCHANT: '更新商户',
  DELETE_MERCHANT: '删除商户',
  TOGGLE_FAVORITE: '收藏切换',
  CREATE_REVIEW: '发表评价'
}

const filteredLogs = computed(() => {
  if (!actionFilter.value.trim()) return logs.value
  const q = actionFilter.value.toLowerCase()
  return logs.value.filter(
    (row) =>
      row.action.toLowerCase().includes(q) ||
      (row.username && row.username.toLowerCase().includes(q)) ||
      (row.details && row.details.toLowerCase().includes(q))
  )
})

const loadLogs = async () => {
  loading.value = true
  try {
    const { data } = await auditApi.list({
      page: currentPage.value - 1,
      size: pageSize.value
    })
    logs.value = data.content ?? []
    totalElements.value = data.totalElements ?? 0
  } catch {
    ElMessage.error('加载日志失败')
  } finally {
    loading.value = false
  }
}

watch(
  [currentPage, pageSize],
  () => {
    if (authStore.user?.roleType === 'ADMIN') loadLogs()
  },
  { immediate: true }
)

const formatTs = (ts: string) => {
  if (!ts) return '—'
  const d = dayjs(ts)
  return d.isValid() ? d.format('YYYY-MM-DD HH:mm:ss') : String(ts)
}

const getActionTag = (action: string) => {
  const text = ACTION_LABELS[action] ?? action
  if (action === 'LOGIN' || action === 'REGISTER') {
    return { type: 'success' as const, text }
  }
  if (action.includes('DELETE') || action === 'CANCEL_ORDER') {
    return { type: 'danger' as const, text }
  }
  if (
    action.startsWith('UPDATE') ||
    action === 'PAY_ORDER' ||
    action === 'PROCESS_REFUND' ||
    action === 'AUDIT_PRODUCT' ||
    action === 'TOGGLE_FAVORITE'
  ) {
    return { type: 'warning' as const, text }
  }
  if (action.startsWith('CREATE') || action === 'CREATE_REVIEW') {
    return { type: 'primary' as const, text }
  }
  return { type: 'info' as const, text }
}

onMounted(() => {
  if (authStore.user?.roleType !== 'ADMIN') {
    ElMessage.warning('仅管理员可查看审计日志')
  }
})
</script>

<template>
  <div class="audit-view" v-loading="loading">
    <div class="page-header">
      <h2>操作日志</h2>
      <el-input
        v-model="actionFilter"
        placeholder="当前页内筛选：操作类型 / 操作者 / 详情"
        style="width: 320px"
        clearable
      >
        <template #prefix>
          <el-icon><Search /></el-icon>
        </template>
      </el-input>
    </div>

    <el-card class="table-card">
      <el-table :data="filteredLogs" stripe>
        <el-table-column prop="auditId" label="日志ID" width="100" />
        <el-table-column prop="action" label="操作类型" width="150">
          <template #default="{ row }">
            <el-tag :type="getActionTag(row.action).type">
              {{ getActionTag(row.action).text }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="userId" label="用户ID" width="90">
          <template #default="{ row }">{{ row.userId ?? '—' }}</template>
        </el-table-column>
        <el-table-column prop="username" label="操作者" width="120" />
        <el-table-column prop="details" label="操作详情" min-width="200" show-overflow-tooltip />
        <el-table-column prop="timestamp" label="操作时间" width="180">
          <template #default="{ row }">{{ formatTs(row.timestamp) }}</template>
        </el-table-column>
      </el-table>

      <div class="pagination">
        <el-pagination
          v-model:current-page="currentPage"
          v-model:page-size="pageSize"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next"
          :total="totalElements"
        />
      </div>
    </el-card>
  </div>
</template>

<style scoped>
.audit-view {
  padding: 20px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.page-header h2 {
  margin: 0;
  font-size: 24px;
  color: #303133;
}

.table-card {
  border-radius: 8px;
  border: 1px solid #e5eefb;
}

.pagination {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}
</style>
