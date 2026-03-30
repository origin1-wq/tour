<script setup lang="ts">
import { ref, onMounted, onUnmounted, nextTick, computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import * as echarts from 'echarts'
import { auditApi, orderApi, statsApi } from '../api'
import { useAuthStore } from '../stores/auth'

type Trend = { dates: string[]; counts: number[] }

type AdminDashboardData = {
  role: 'ADMIN'
  totalUsers: number
  totalOrders: number
  totalRevenue: number
  trend: Trend
}

type MerchantDashboardData = {
  role: 'MERCHANT' | 'PROVIDER'
  onShelfProductCount: number
  merchantOrderCount: number
  merchantRevenue: number
  trend: Trend
}

const authStore = useAuthStore()
const router = useRouter()
const loading = ref(false)
const dash = ref<AdminDashboardData | MerchantDashboardData | null>(null)
const recentOrders = ref<any[]>([])
const recentAudits = ref<any[]>([])
const chartRef = ref<HTMLDivElement | null>(null)
let chart: echarts.ECharts | null = null

const isAdmin = computed(() => authStore.user?.roleType === 'ADMIN')
const isMerchantDash = computed(() => {
  const r = dash.value?.role
  return r === 'MERCHANT' || r === 'PROVIDER'
})

const pageTitle = computed(() => (isAdmin.value ? '管理员数据看板' : '商户数据看板'))

const renderChart = () => {
  const trend = dash.value?.trend
  if (!trend || !chartRef.value) return

  if (!chart) {
    chart = echarts.init(chartRef.value)
  }

  const counts = trend.counts.map((c) => Number(c))
  chart.setOption({
    tooltip: { trigger: 'axis' },
    grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: trend.dates,
      name: '日期(MM-DD)'
    },
    yAxis: { type: 'value', name: '订单数', minInterval: 1 },
    series: [
      {
        name: '订单量',
        type: 'line',
        smooth: true,
        areaStyle: { opacity: 0.12 },
        data: counts,
        itemStyle: { color: '#409eff' },
        lineStyle: { width: 3 }
      }
    ]
  })
}

const onResize = () => chart?.resize()

const loadRecentAdmin = async () => {
  if (!isAdmin.value) {
    recentOrders.value = []
    recentAudits.value = []
    return
  }
  try {
    const [ordersRes, auditsRes] = await Promise.all([
      orderApi.list(),
      auditApi.list({ page: 0, size: 10 })
    ])
    const orders = ordersRes.data
    recentOrders.value = orders.slice(-5).reverse()
    recentAudits.value = auditsRes.data.content ?? []
  } catch {
    recentOrders.value = []
    recentAudits.value = []
  }
}

const loadDashboard = async () => {
  loading.value = true
  try {
    const { data, status } = await statsApi.dashboard()
    if (status === 200) {
      dash.value = data
      await nextTick()
      renderChart()
    }
    await loadRecentAdmin()
  } catch (e: any) {
    const code = e?.response?.status
    if (code === 403) {
      ElMessage.warning('无权访问数据看板')
      await router.replace('/')
      return
    }
    ElMessage.error(e?.response?.data?.message || '加载统计数据失败')
    dash.value = null
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  if (!authStore.user && localStorage.getItem('token')) {
    await authStore.fetchMe()
  }
  if (authStore.user?.roleType === 'USER') {
    await router.replace('/')
    return
  }
  await loadDashboard()
  window.addEventListener('resize', onResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', onResize)
  chart?.dispose()
  chart = null
})
</script>

<template>
  <div class="admin-dashboard" v-loading="loading">
    <div class="page-header">
      <h2>{{ pageTitle }}</h2>
      <p class="subtitle">最近 7 天订单趋势与核心指标</p>
    </div>

    <template v-if="dash && isAdmin">
      <el-row :gutter="20" class="stats-row">
        <el-col :xs="24" :sm="12" :lg="6">
          <el-card class="stat-card" shadow="hover">
            <div class="stat-content">
              <div class="stat-icon">👥</div>
              <div class="stat-info">
                <div class="stat-value">{{ (dash as AdminDashboardData).totalUsers }}</div>
                <div class="stat-label">总用户数</div>
              </div>
            </div>
          </el-card>
        </el-col>
        <el-col :xs="24" :sm="12" :lg="6">
          <el-card class="stat-card" shadow="hover">
            <div class="stat-content">
              <div class="stat-icon">📋</div>
              <div class="stat-info">
                <div class="stat-value">{{ (dash as AdminDashboardData).totalOrders }}</div>
                <div class="stat-label">总订单数</div>
              </div>
            </div>
          </el-card>
        </el-col>
        <el-col :xs="24" :sm="12" :lg="6">
          <el-card class="stat-card" shadow="hover">
            <div class="stat-content">
              <div class="stat-icon">💰</div>
              <div class="stat-info">
                <div class="stat-value accent">
                  ¥{{ Number((dash as AdminDashboardData).totalRevenue).toFixed(2) }}
                </div>
                <div class="stat-label">总交易额</div>
              </div>
            </div>
          </el-card>
        </el-col>
        <el-col :xs="24" :sm="12" :lg="6">
          <el-card class="stat-card stat-card-dim" shadow="hover">
            <div class="stat-content">
              <div class="stat-icon">📈</div>
              <div class="stat-info">
                <div class="stat-value sm">全平台</div>
                <div class="stat-label">数据范围</div>
              </div>
            </div>
          </el-card>
        </el-col>
      </el-row>
    </template>

    <template v-else-if="dash && isMerchantDash">
      <el-row :gutter="20" class="stats-row">
        <el-col :xs="24" :sm="8">
          <el-card class="stat-card" shadow="hover">
            <div class="stat-content">
              <div class="stat-icon">📦</div>
              <div class="stat-info">
                <div class="stat-value">{{ (dash as MerchantDashboardData).onShelfProductCount }}</div>
                <div class="stat-label">在售产品数</div>
              </div>
            </div>
          </el-card>
        </el-col>
        <el-col :xs="24" :sm="8">
          <el-card class="stat-card" shadow="hover">
            <div class="stat-content">
              <div class="stat-icon">📋</div>
              <div class="stat-info">
                <div class="stat-value">{{ (dash as MerchantDashboardData).merchantOrderCount }}</div>
                <div class="stat-label">商家总订单数</div>
              </div>
            </div>
          </el-card>
        </el-col>
        <el-col :xs="24" :sm="8">
          <el-card class="stat-card" shadow="hover">
            <div class="stat-content">
              <div class="stat-icon">💰</div>
              <div class="stat-info">
                <div class="stat-value accent">
                  ¥{{ Number((dash as MerchantDashboardData).merchantRevenue).toFixed(2) }}
                </div>
                <div class="stat-label">商家总收入</div>
              </div>
            </div>
          </el-card>
        </el-col>
      </el-row>
    </template>

    <el-card v-if="dash" class="chart-card" shadow="never">
      <template #header>
        <span class="chart-title">最近 7 天每日订单量</span>
      </template>
      <div ref="chartRef" class="chart-wrap"></div>
    </el-card>

    <el-row v-if="isAdmin" :gutter="20" class="content-row">
      <el-col :span="12">
        <el-card class="content-card">
          <template #header>
            <div class="card-header">
              <span>最近订单</span>
              <el-button type="primary" link @click="$router.push('/admin/orders')">查看全部</el-button>
            </div>
          </template>
          <el-table :data="recentOrders" size="small">
            <el-table-column prop="orderId" label="订单号" width="100" />
            <el-table-column prop="productId" label="产品ID" width="80" />
            <el-table-column prop="quantity" label="数量" width="60" />
            <el-table-column prop="totalAmount" label="金额" width="100">
              <template #default="{ row }">¥{{ row.totalAmount.toFixed(2) }}</template>
            </el-table-column>
            <el-table-column prop="orderStatus" label="状态" width="80" />
          </el-table>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card class="content-card">
          <template #header>
            <div class="card-header">
              <span>操作日志</span>
              <el-button type="primary" link @click="$router.push('/admin/logs')">查看全部</el-button>
            </div>
          </template>
          <el-table :data="recentAudits" size="small">
            <el-table-column prop="action" label="操作" width="120" />
            <el-table-column prop="username" label="操作者" width="100" />
            <el-table-column prop="details" label="详情" show-overflow-tooltip />
          </el-table>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<style scoped>
.admin-dashboard {
  padding: 20px;
}

.page-header {
  margin-bottom: 24px;
}

.page-header h2 {
  margin: 0 0 8px 0;
  font-size: 24px;
  color: #303133;
}

.subtitle {
  margin: 0;
  color: #909399;
  font-size: 14px;
}

.stats-row {
  margin-bottom: 20px;
}

.stat-card {
  border-radius: 10px;
  border: 1px solid #e5eefb;
}

.stat-card-dim .stat-value {
  font-size: 22px;
}

.stat-content {
  display: flex;
  align-items: center;
  gap: 16px;
}

.stat-icon {
  font-size: 40px;
}

.stat-info {
  flex: 1;
  min-width: 0;
}

.stat-value {
  font-size: 32px;
  font-weight: 800;
  line-height: 1.2;
  color: #1a1a1a;
  letter-spacing: -0.02em;
}

.stat-value.sm {
  font-size: 22px;
  font-weight: 700;
}

.stat-value.accent {
  color: #e6a23c;
  font-size: 28px;
}

.stat-label {
  font-size: 14px;
  color: #909399;
  margin-top: 6px;
}

.chart-card {
  margin-bottom: 20px;
  border-radius: 10px;
  border: 1px solid #e5eefb;
}

.chart-title {
  font-weight: 600;
  color: #303133;
}

.chart-wrap {
  width: 100%;
  height: 400px;
}

.content-row {
  margin-top: 8px;
}

.content-card {
  border-radius: 8px;
  border: 1px solid #e5eefb;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>
