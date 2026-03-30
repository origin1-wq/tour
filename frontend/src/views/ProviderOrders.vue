<script setup lang="ts">
import { ref, onMounted, onUnmounted, computed, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import { InfoFilled } from '@element-plus/icons-vue'
import * as echarts from 'echarts'
import { orderApi } from '../api'

type Order = {
  orderId: number
  userId: number
  productId: number
  quantity: number
  totalAmount: number
  orderStatus: string
  createdAt: string
}

type RevenueStatsPayload = {
  summary: { totalRevenue: number; totalOrders: number }
  trendData: { date: string; amount: number }[]
  productSales: { name: string; value: number }[]
}

const loading = ref(false)
const orders = ref<Order[]>([])
const currentPage = ref(1)
const pageSize = ref(10)

const revenueStats = ref<RevenueStatsPayload>({
  summary: { totalRevenue: 0, totalOrders: 0 },
  trendData: [],
  productSales: []
})

const editVisible = ref(false)
const editLoading = ref(false)
const editForm = ref({ orderId: 0, orderStatus: '' })

const trendChartRef = ref<HTMLDivElement | null>(null)
const pieChartRef = ref<HTMLDivElement | null>(null)
let trendChart: echarts.ECharts | null = null
let pieChart: echarts.ECharts | null = null

const pagedOrders = computed(() => {
  const start = (currentPage.value - 1) * pageSize.value
  const end = start + pageSize.value
  return orders.value.slice(start, end)
})

const emptyStats = (): RevenueStatsPayload => ({
  summary: { totalRevenue: 0, totalOrders: 0 },
  trendData: [],
  productSales: []
})

const renderCharts = () => {
  const trend = revenueStats.value.trendData
  const pie = revenueStats.value.productSales

  if (trendChartRef.value) {
    if (!trendChart) {
      trendChart = echarts.init(trendChartRef.value)
    }
    const dates = trend.map((t) => t.date)
    const amounts = trend.map((t) => Number(t.amount) || 0)
    trendChart.setOption(
      {
        color: ['#409eff'],
        tooltip: {
          trigger: 'axis',
          backgroundColor: 'rgba(255,255,255,0.96)',
          borderColor: '#e4e7ed',
          borderWidth: 1,
          textStyle: { color: '#303133' },
          axisPointer: { type: 'line', lineStyle: { color: '#409eff', type: 'dashed' } },
          formatter: (params: unknown) => {
            const arr = params as { axisValue: string; data: number }[]
            const p = arr[0]
            if (!p) return ''
            return `${p.axisValue}<br/>收入 <b>¥${Number(p.data).toFixed(2)}</b>`
          }
        },
        grid: { left: '3%', right: '4%', bottom: '10%', top: '12%', containLabel: true },
        xAxis: {
          type: 'category',
          boundaryGap: false,
          data: dates,
          axisLine: { lineStyle: { color: '#dcdfe6' } },
          axisLabel: { color: '#606266' }
        },
        yAxis: {
          type: 'value',
          name: '金额(元)',
          splitLine: { lineStyle: { type: 'dashed', color: '#ebeef5' } },
          axisLabel: { color: '#606266', formatter: (v: number) => (v >= 10000 ? `${v / 10000}万` : String(v)) }
        },
        series: [
          {
            name: '日收入',
            type: 'line',
            smooth: true,
            symbol: 'circle',
            symbolSize: 8,
            showSymbol: true,
            lineStyle: { width: 3, color: '#409eff' },
            itemStyle: { color: '#409eff', borderColor: '#fff', borderWidth: 2 },
            areaStyle: {
              color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                { offset: 0, color: 'rgba(64, 158, 255, 0.42)' },
                { offset: 0.55, color: 'rgba(64, 158, 255, 0.12)' },
                { offset: 1, color: 'rgba(64, 158, 255, 0.02)' }
              ])
            },
            data: amounts
          }
        ]
      },
      true
    )
  }

  if (pieChartRef.value) {
    if (!pieChart) {
      pieChart = echarts.init(pieChartRef.value)
    }
    const pieData = pie.map((s) => ({ name: s.name, value: Number(s.value) || 0 }))
    const richEmpty = !pieData.length

    pieChart.setOption(
      {
        color: ['#409eff', '#67c23a', '#e6a23c', '#f56c6c', '#909399', '#9b59b6', '#1abc9c', '#3498db'],
        tooltip: {
          trigger: 'item',
          backgroundColor: 'rgba(255,255,255,0.96)',
          borderColor: '#e4e7ed',
          borderWidth: 1,
          textStyle: { color: '#303133' },
          formatter: (p: { name: string; value: number; percent: number }) =>
            `${p.name}<br/>销售额 <b>¥${Number(p.value).toFixed(2)}</b>（${p.percent}%）`
        },
        legend: richEmpty
          ? { show: false }
          : {
              type: 'scroll',
              orient: 'horizontal',
              bottom: 0,
              itemGap: 12,
              textStyle: { color: '#606266', fontSize: 12 },
              pageIconColor: '#409eff',
              pageTextStyle: { color: '#909399' }
            },
        series: [
          {
            name: '产品收入',
            type: 'pie',
            radius: ['40%', '70%'],
            center: ['50%', richEmpty ? '50%' : '46%'],
            avoidLabelOverlap: true,
            itemStyle: {
              borderRadius: 6,
              borderColor: '#fff',
              borderWidth: 2
            },
            emphasis: {
              scale: true,
              scaleSize: 6,
              itemStyle: { shadowBlur: 16, shadowColor: 'rgba(64, 158, 255, 0.35)' },
              label: { show: true, fontWeight: 'bold' }
            },
            label: {
              show: !richEmpty,
              formatter: '{b}\n{d}%',
              color: '#606266',
              fontSize: 11
            },
            labelLine: { show: !richEmpty, length: 12, length2: 8 },
            data: pieData,
            silent: richEmpty
          }
        ],
        graphic: richEmpty
          ? [
              {
                type: 'text',
                left: 'center',
                top: '50%',
                style: {
                  text: '暂无已成交产品销售数据',
                  fill: '#909399',
                  fontSize: 14,
                  fontWeight: 500
                }
              }
            ]
          : []
      },
      true
    )
  }

  trendChart?.resize()
  pieChart?.resize()
}

const onResize = () => {
  trendChart?.resize()
  pieChart?.resize()
}

const loadStats = async () => {
  try {
    const { data } = await orderApi.statsRevenue()
    if (data?.summary && Array.isArray(data.trendData) && Array.isArray(data.productSales)) {
      revenueStats.value = {
        summary: {
          totalRevenue: Number(data.summary.totalRevenue) || 0,
          totalOrders: Number(data.summary.totalOrders) || 0
        },
        trendData: data.trendData.map((t: { date: string; amount: number }) => ({
          date: String(t.date),
          amount: Number(t.amount) || 0
        })),
        productSales: data.productSales.map((p: { name: string; value: number }) => ({
          name: String(p.name),
          value: Number(p.value) || 0
        }))
      }
    } else {
      revenueStats.value = emptyStats()
    }
  } catch {
    revenueStats.value = emptyStats()
  }
  await nextTick()
  renderCharts()
}

const loadOrders = async () => {
  loading.value = true
  try {
    const { data } = await orderApi.list()
    orders.value = data.sort((a: Order, b: Order) => b.orderId - a.orderId)
    await loadStats()
  } catch (e: any) {
    ElMessage.error('加载订单列表失败')
  } finally {
    loading.value = false
  }
}

const openEdit = (row: Order) => {
  editForm.value = { orderId: row.orderId, orderStatus: row.orderStatus }
  editVisible.value = true
}

const saveEdit = async () => {
  editLoading.value = true
  try {
    await orderApi.update(editForm.value.orderId, { orderStatus: editForm.value.orderStatus })
    ElMessage.success('订单已更新')
    editVisible.value = false
    await loadOrders()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '更新失败')
  } finally {
    editLoading.value = false
  }
}

const getStatusTag = (status: string) => {
  const statusMap: Record<string, { type: string; text: string }> = {
    PAID: { type: 'success', text: '已支付' },
    UNPAID: { type: 'warning', text: '待支付' },
    CANCELLED: { type: 'danger', text: '已取消' },
    COMPLETED: { type: 'info', text: '已完成' },
    PROCESSING: { type: 'primary', text: '处理中' },
    REFUNDING: { type: 'warning', text: '退款中' },
    REFUNDED: { type: 'info', text: '已退款' }
  }
  return statusMap[status] || { type: 'info', text: status }
}

const formatDate = (dateStr: string) => {
  const date = new Date(dateStr)
  return date.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

onMounted(() => {
  window.addEventListener('resize', onResize)
  void loadOrders()
})

onUnmounted(() => {
  window.removeEventListener('resize', onResize)
  trendChart?.dispose()
  pieChart?.dispose()
  trendChart = null
  pieChart = null
})
</script>

<template>
  <div class="provider-orders" v-loading="loading">
    <div class="page-header">
      <h2>订单处理</h2>
      <div class="header-tip">
        <el-icon><InfoFilled /></el-icon>
        <span>仅展示与处理归属本商户的订单</span>
      </div>
    </div>

    <el-row :gutter="20" class="stats-row">
      <el-col :xs="24" :sm="12">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-label">累计总订单数</div>
          <div class="stat-value">{{ revenueStats.summary.totalOrders }}</div>
          <div class="stat-desc">已支付与已完成订单笔数</div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12">
        <el-card shadow="hover" class="stat-card highlight">
          <div class="stat-label">累计总收入（元）</div>
          <div class="stat-value money">¥{{ revenueStats.summary.totalRevenue.toFixed(2) }}</div>
          <div class="stat-desc">已支付与已完成订单金额合计</div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" class="charts-section">
      <el-col :xs="24" :lg="14">
        <el-card shadow="hover" class="chart-card">
          <template #header>
            <span class="card-title">近 7 日收入趋势</span>
          </template>
          <div ref="trendChartRef" class="chart-box" />
        </el-card>
      </el-col>
      <el-col :xs="24" :lg="10">
        <el-card shadow="hover" class="chart-card">
          <template #header>
            <span class="card-title">产品收入占比</span>
          </template>
          <div ref="pieChartRef" class="chart-box chart-box-pie" />
        </el-card>
      </el-col>
    </el-row>

    <el-card class="table-card">
      <el-table :data="pagedOrders" stripe>
        <el-table-column prop="orderId" label="订单号" width="120" />
        <el-table-column prop="userId" label="用户ID" width="100" />
        <el-table-column prop="productId" label="产品ID" width="100" />
        <el-table-column prop="quantity" label="数量" width="80" />
        <el-table-column prop="totalAmount" label="金额" width="120">
          <template #default="{ row }">¥{{ row.totalAmount.toFixed(2) }}</template>
        </el-table-column>
        <el-table-column prop="orderStatus" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="getStatusTag(row.orderStatus).type">
              {{ getStatusTag(row.orderStatus).text }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="180">
          <template #default="{ row }">{{ formatDate(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click="openEdit(row)">编辑</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination">
        <el-pagination
          v-model:current-page="currentPage"
          v-model:page-size="pageSize"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next"
          :total="orders.length"
        />
      </div>
    </el-card>

    <el-dialog v-model="editVisible" title="编辑订单状态" width="420px" destroy-on-close>
      <el-form label-width="100px">
        <el-form-item label="订单号">
          <span>{{ editForm.orderId }}</span>
        </el-form-item>
        <el-form-item label="订单状态">
          <el-select v-model="editForm.orderStatus" style="width: 100%">
            <el-option label="待支付" value="UNPAID" />
            <el-option label="已支付" value="PAID" />
            <el-option label="已取消" value="CANCELLED" />
            <el-option label="已完成" value="COMPLETED" />
            <el-option label="处理中" value="PROCESSING" />
            <el-option label="退款中" value="REFUNDING" />
            <el-option label="已退款" value="REFUNDED" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" :loading="editLoading" @click="saveEdit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.provider-orders {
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

.header-tip {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #909399;
  font-size: 14px;
}

.stats-row {
  margin-bottom: 20px;
}

.charts-section {
  margin-bottom: 20px;
}

.chart-card {
  border-radius: 10px;
  border: 1px solid #e5eefb;
  min-height: 400px;
}

.chart-card :deep(.el-card__header) {
  padding: 14px 18px;
  font-weight: 600;
  color: #303133;
  border-bottom: 1px solid #ebeef5;
}

.card-title {
  font-size: 15px;
}

.chart-box {
  height: 320px;
  width: 100%;
}

.chart-box-pie {
  height: 340px;
}

.stat-card {
  border-radius: 8px;
  border: 1px solid #e5eefb;
}

.stat-card.highlight {
  border-color: #b3d8ff;
  background: linear-gradient(135deg, #f0f7ff 0%, #fff 100%);
}

.stat-label {
  font-size: 14px;
  color: #909399;
}

.stat-value {
  font-size: 28px;
  font-weight: 700;
  color: #303133;
  margin: 8px 0;
}

.stat-value.money {
  color: #e6a23c;
}

.stat-desc {
  font-size: 12px;
  color: #c0c4cc;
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
