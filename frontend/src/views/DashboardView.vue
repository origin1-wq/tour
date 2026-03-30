<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import dayjs from 'dayjs'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { auditApi, orderApi, productApi, recommendationApi } from '../api'
import {
  syncPassengerRows,
  validatePassengers,
  type PassengerRow
} from '../utils/passengers'
import { useAuthStore } from '../stores/auth'
import AppHeader from '../components/AppHeader.vue'
import ProductShow from '../components/ProductShow.vue'
import RecommendationStrip from '../components/RecommendationStrip.vue'
import PaymentDialog from '../components/PaymentDialog.vue'

type Product = {
  productId: number
  productName: string
  category: string
  tags?: string
  price: number
  stock: number
  refundRule: string
  status: 'PENDING' | 'ON_SHELF' | 'OFF_SHELF'
}

type StripItem = Product & { recommendReason?: string; recommendScore?: number | null }

type Order = {
  orderId: number
  userId: number
  productId: number
  quantity: number
  totalAmount: number
  orderStatus: string
  createdAt: string
}

const authStore = useAuthStore()
const router = useRouter()
const products = ref<Product[]>([])
const personalizedItems = ref<StripItem[]>([])
const trendingItems = ref<StripItem[]>([])
const orders = ref<Order[]>([])
const audits = ref<any[]>([])
const loading = ref(false)
const orderPage = ref(1)
const orderPageSize = ref(8)
const auditPage = ref(1)
const auditPageSize = ref(8)
const auditTotal = ref(0)
const passengerRows = ref<PassengerRow[]>([{ realName: '', idCard: '' }])

const orderForm = reactive({
  productId: 0,
  quantity: 1,
  travelDate: dayjs().format('YYYY-MM-DD')
})

watch(
  () => orderForm.quantity,
  (q) => syncPassengerRows(passengerRows.value, q),
  { immediate: true }
)
const paymentVisible = ref(false)
const paymentOrder = ref<any>(null)
const paymentProductName = ref('')
const productForm = reactive({
  productName: '',
  category: '',
  destination: '',
  tags: '',
  price: 0,
  stock: 0,
  refundRule: '',
  status: 'PENDING'
})

const isAdmin = computed(() => authStore.user?.roleType === 'ADMIN')
const canManageProduct = computed(() => authStore.user?.roleType === 'ADMIN' || authStore.user?.roleType === 'PROVIDER')
const pagedOrders = computed(() =>
  orders.value.slice((orderPage.value - 1) * orderPageSize.value, orderPage.value * orderPageSize.value)
)
const formatAuditTime = (ts: string) =>
  ts && dayjs(ts).isValid() ? dayjs(ts).format('YYYY-MM-DD HH:mm:ss') : (ts || '—')

const loadAudits = async () => {
  if (!isAdmin.value) return
  try {
    const { data } = await auditApi.list({
      page: auditPage.value - 1,
      size: auditPageSize.value
    })
    audits.value = data.content ?? []
    auditTotal.value = data.totalElements ?? 0
  } catch {
    audits.value = []
    auditTotal.value = 0
  }
}

const loadBase = async () => {
  loading.value = true
  try {
    await authStore.fetchMe()
    const [p, per, tr, o] = await Promise.all([
      productApi.list(),
      recommendationApi.personalized(),
      recommendationApi.trending(),
      orderApi.list()
    ])
    products.value = p.data
    personalizedItems.value = per.data
    trendingItems.value = tr.data
    orders.value = o.data
    if (isAdmin.value) {
      auditPage.value = 1
      await loadAudits()
    } else {
      audits.value = []
      auditTotal.value = 0
    }
    orderPage.value = 1
  } finally {
    loading.value = false
  }
}

const createOrder = async () => {
  syncPassengerRows(passengerRows.value, orderForm.quantity)
  const err = validatePassengers(passengerRows.value)
  if (err) {
    ElMessage.warning(err)
    return
  }
  try {
    const { data } = await orderApi.create({
      ...orderForm,
      passengers: passengerRows.value.map((r) => ({
        realName: r.realName.trim(),
        idCard: r.idCard.trim()
      }))
    })
    paymentOrder.value = data
    const p = products.value.find((x: Product) => x.productId === data.productId)
    paymentProductName.value = p?.productName || `产品 #${data.productId}`
    paymentVisible.value = true
    await loadBase()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '下单失败')
  }
}

const onPaymentPaid = () => {
  void loadBase()
  void router.push('/orders')
}

const createProduct = async () => {
  try {
    await productApi.create(productForm)
    ElMessage.success('产品创建成功')
    await loadBase()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '创建失败')
  }
}

const logout = async () => {
  authStore.logout()
  await router.push('/login')
}

const bookRecommend = (productId: number) => {
  router.push(`/order/create/${productId}`)
}

onMounted(loadBase)
</script>

<template>
  <div class="layout" v-loading="loading">
    <AppHeader :username="authStore.user?.username" :role="authStore.user?.roleType" @logout="logout" />
    <el-main class="content-wrap">
      <div class="content">
      <RecommendationStrip
        title="为你专属定制"
        emoji="💖"
        :items="personalizedItems"
        :loading="loading"
        @book="bookRecommend"
      />
      <RecommendationStrip
        title="近期热门必去"
        emoji="🔥"
        :items="trendingItems"
        :loading="loading"
        @book="bookRecommend"
      />

      <el-row :gutter="16" class="section-gap">
        <el-col :xs="24" :md="12">
          <el-card class="section-card">
            <template #header>下单</template>
            <el-form label-width="88px">
              <el-form-item label="产品ID">
                <el-input-number v-model="orderForm.productId" :min="1" />
              </el-form-item>
              <el-form-item label="数量">
                <el-input-number v-model="orderForm.quantity" :min="1" />
              </el-form-item>
              <el-form-item label="出行日期">
                <el-date-picker
                  v-model="orderForm.travelDate"
                  type="date"
                  value-format="YYYY-MM-DD"
                  placeholder="选择出行日"
                  style="width: 100%"
                  :disabled-date="(d: Date) => dayjs(d).isBefore(dayjs(), 'day')"
                />
              </el-form-item>
              <template v-for="(row, idx) in passengerRows" :key="idx">
                <el-divider content-position="left">出行人 {{ idx + 1 }}</el-divider>
                <el-form-item label="姓名">
                  <el-input v-model="row.realName" placeholder="真实姓名" maxlength="50" />
                </el-form-item>
                <el-form-item label="身份证">
                  <el-input v-model="row.idCard" placeholder="18 位身份证号" maxlength="18" />
                </el-form-item>
              </template>
              <el-form-item>
                <el-button type="primary" @click="createOrder">提交订单</el-button>
              </el-form-item>
            </el-form>
          </el-card>
        </el-col>
        <el-col :xs="24" :md="12">
          <el-card class="section-card hint-card">
            <template #header>更多选择</template>
            <p class="hint-text">想对比更多线路？前往产品大厅按分类、价格筛选。</p>
            <el-button type="primary" plain @click="router.push('/products')">去逛逛产品</el-button>
          </el-card>
        </el-col>
      </el-row>

      <div class="section-gap">
        <ProductShow title="产品展示" :products="products" :page-size="8" />
      </div>

      <el-card class="section-card section-gap" v-if="canManageProduct">
        <template #header>产品维护</template>
        <el-form inline>
          <el-form-item label="名称"><el-input v-model="productForm.productName" /></el-form-item>
          <el-form-item label="分类"><el-input v-model="productForm.category" /></el-form-item>
          <el-form-item label="目的地"><el-input v-model="productForm.destination" placeholder="如：三亚、北京" /></el-form-item>
          <el-form-item label="标签">
            <el-input v-model="productForm.tags" placeholder="逗号分隔，如：海岛,民宿,亲子" style="width: 280px" />
          </el-form-item>
          <el-form-item label="价格"><el-input-number v-model="productForm.price" :min="0" /></el-form-item>
          <el-form-item label="库存"><el-input-number v-model="productForm.stock" :min="0" /></el-form-item>
          <el-form-item label="状态">
            <el-select v-model="productForm.status" style="width: 140px">
              <el-option label="待审核" value="PENDING" />
              <el-option label="已上架" value="ON_SHELF" />
              <el-option label="已下架" value="OFF_SHELF" />
            </el-select>
          </el-form-item>
          <el-form-item label="退改规则"><el-input v-model="productForm.refundRule" style="width: 200px" /></el-form-item>
          <el-form-item><el-button type="primary" @click="createProduct">新增产品</el-button></el-form-item>
        </el-form>
      </el-card>

      <el-card class="section-card section-gap">
        <template #header>订单列表</template>
        <el-table :data="pagedOrders" size="small">
          <el-table-column prop="orderId" label="订单号" width="120" />
          <el-table-column prop="productId" label="产品ID" width="100" />
          <el-table-column prop="quantity" label="数量" width="80" />
          <el-table-column label="出行日期" width="120">
            <template #default="{ row }">{{ row.travelDate || '—' }}</template>
          </el-table-column>
          <el-table-column prop="totalAmount" label="金额" width="120" />
          <el-table-column prop="orderStatus" label="状态" width="100" />
          <el-table-column prop="createdAt" label="创建时间" />
        </el-table>
        <el-pagination
          v-model:current-page="orderPage"
          v-model:page-size="orderPageSize"
          class="pager"
          layout="total, prev, pager, next"
          :total="orders.length"
        />
      </el-card>

      <el-card class="section-card section-gap" v-if="isAdmin">
        <template #header>审计日志</template>
        <el-table :data="audits" size="small">
          <el-table-column prop="auditId" label="日志ID" width="100" />
          <el-table-column prop="action" label="动作" width="150" />
          <el-table-column prop="username" label="操作者" width="120" />
          <el-table-column prop="details" label="明细" show-overflow-tooltip />
          <el-table-column label="时间" width="180">
            <template #default="{ row }">{{ formatAuditTime(row.timestamp) }}</template>
          </el-table-column>
        </el-table>
        <el-pagination
          v-model:current-page="auditPage"
          v-model:page-size="auditPageSize"
          class="pager"
          layout="total, prev, pager, next"
          :total="auditTotal"
          @current-change="loadAudits"
          @size-change="loadAudits"
        />
      </el-card>
      </div>
      <PaymentDialog
        v-model="paymentVisible"
        :order="paymentOrder"
        :product-name="paymentProductName"
        @paid="onPaymentPaid"
      />
    </el-main>
  </div>
</template>

<style scoped>
.layout {
  min-height: 100vh;
  background: #f1f7ff;
}
.content-wrap {
  padding: 20px;
}
.content {
  max-width: 1200px;
  margin: 0 auto;
}
.section-card {
  border-radius: 8px;
  border: 1px solid #e5eefb;
}
.section-gap {
  margin-top: 16px;
}
.pager {
  margin-top: 12px;
  justify-content: flex-end;
}

.hint-card .hint-text {
  margin: 0 0 12px;
  color: #606266;
  font-size: 14px;
  line-height: 1.6;
}
</style>
