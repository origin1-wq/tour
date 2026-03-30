<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import dayjs from 'dayjs'
import { notificationApi } from '../api'
import { useNotificationStore } from '../stores/notifications'

type NotificationItem = {
  id: number
  userId: number
  title: string
  content: string
  read?: boolean
  isRead?: boolean
  createdAt: string | number[] | null
}

const notificationStore = useNotificationStore()
const loading = ref(false)
const list = ref<NotificationItem[]>([])

function parseTime(createdAt: NotificationItem['createdAt']): string {
  if (createdAt == null) return '—'
  if (typeof createdAt === 'string') {
    const d = dayjs(createdAt)
    return d.isValid() ? d.format('YYYY-MM-DD HH:mm') : createdAt
  }
  if (Array.isArray(createdAt) && createdAt.length >= 3) {
    const [y, m = 1, d = 1, h = 0, mi = 0, s = 0] = createdAt
    return dayjs(new Date(y, m - 1, d, h, mi, s)).format('YYYY-MM-DD HH:mm')
  }
  return '—'
}

function isUnread(row: NotificationItem): boolean {
  if (typeof row.isRead === 'boolean') return !row.isRead
  if (typeof row.read === 'boolean') return !row.read
  return true
}

const loadList = async () => {
  loading.value = true
  try {
    const { data } = await notificationApi.list()
    list.value = Array.isArray(data) ? data : []
  } catch {
    list.value = []
    ElMessage.error('加载消息失败')
  } finally {
    loading.value = false
  }
}

const markOne = async (row: NotificationItem) => {
  try {
    await notificationApi.markRead(row.id)
    row.isRead = true
    row.read = true
    await notificationStore.fetchUnread()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '操作失败')
  }
}

const markAll = async () => {
  try {
    await notificationApi.readAll()
    ElMessage.success('已全部标为已读')
    list.value.forEach((n) => {
      n.isRead = true
      n.read = true
    })
    await notificationStore.fetchUnread()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '操作失败')
  }
}

onMounted(async () => {
  await loadList()
  await notificationStore.fetchUnread()
})
</script>

<template>
  <div class="notifications-page" v-loading="loading">
    <div class="page-head">
      <h2>消息中心</h2>
      <el-button type="primary" plain :disabled="!list.some((n) => isUnread(n))" @click="markAll">
        全部标为已读
      </el-button>
    </div>

    <el-empty v-if="!loading && !list.length" description="暂无消息" />

    <el-timeline v-else class="msg-timeline">
      <el-timeline-item
        v-for="item in list"
        :key="item.id"
        :timestamp="parseTime(item.createdAt)"
        placement="top"
        :type="isUnread(item) ? 'primary' : 'info'"
        :hollow="!isUnread(item)"
      >
        <el-card shadow="hover" :class="['msg-card', { unread: isUnread(item) }]">
          <div class="msg-title-row">
            <span class="dot" v-if="isUnread(item)" aria-hidden="true" />
            <span class="msg-title" :class="{ strong: isUnread(item) }">{{ item.title }}</span>
            <el-button
              v-if="isUnread(item)"
              type="primary"
              link
              size="small"
              @click="markOne(item)"
            >
              标为已读
            </el-button>
          </div>
          <p class="msg-body">{{ item.content }}</p>
        </el-card>
      </el-timeline-item>
    </el-timeline>
  </div>
</template>

<style scoped>
.notifications-page {
  max-width: 880px;
  margin: 0 auto;
  padding: 8px 4px 24px;
}

.page-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20px;
}

.page-head h2 {
  margin: 0;
  font-size: 20px;
  color: #1f3550;
}

.msg-timeline {
  padding-left: 4px;
}

.msg-card {
  border-radius: 10px;
  border: 1px solid #e7eff9;
}

.msg-card.unread {
  border-color: #b3d8ff;
  background: linear-gradient(135deg, #f5faff 0%, #fff 100%);
}

.msg-title-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}

.dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #409eff;
  flex-shrink: 0;
}

.msg-title {
  flex: 1;
  font-size: 15px;
  color: #303133;
}

.msg-title.strong {
  font-weight: 700;
}

.msg-body {
  margin: 0;
  font-size: 14px;
  line-height: 1.65;
  color: #606266;
  white-space: pre-wrap;
  word-break: break-word;
}
</style>
