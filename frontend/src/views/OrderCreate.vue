<script setup lang="ts">
import { onMounted, onUnmounted, ref, reactive, computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import DOMPurify from 'dompurify'
import dayjs from 'dayjs'
import { orderApi, productApi } from '../api'
import ProductSimilarRail from '../components/ProductSimilarRail.vue'
import PaymentDialog from '../components/PaymentDialog.vue'
import { parseProductImageUrls } from '../utils/productImages'
import {
  syncPassengerRows,
  validatePassengers,
  type PassengerRow
} from '../utils/passengers'
import { useAuthStore } from '../stores/auth'

const authStore = useAuthStore()
const route = useRoute()
const router = useRouter()

const productId = ref<number>(0)
const product = ref<any>(null)
const loading = ref(false)

/** 静默浏览埋点：停留约 3 秒后再上报，避免误触 */
let silentViewTimer: ReturnType<typeof setTimeout> | null = null

const passengerRows = ref<PassengerRow[]>([{ realName: '', idCard: '' }])

const orderForm = reactive({
  productId: 0,
  quantity: 1,
  travelDate: dayjs().format('YYYY-MM-DD')
})

watch(
  () => orderForm.quantity,
  (q) => {
    syncPassengerRows(passengerRows.value, q)
  },
  { immediate: true }
)

const order = ref<any>(null)
const showPayDialog = ref(false)

const carouselImages = computed(() => {
  if (!product.value) return []
  const urls = parseProductImageUrls(product.value.imageUrls || '')
  if (urls.length) return urls
  if (product.value.imageUrl) return [product.value.imageUrl]
  return [`https://picsum.photos/seed/p${product.value.productId}/960/400`]
})

const safeRichHtml = computed(() => {
  const raw = product.value?.richDescription
  if (!raw?.trim()) return ''
  return DOMPurify.sanitize(raw, {
    ADD_TAGS: [
      'img',
      'p',
      'br',
      'strong',
      'b',
      'em',
      'i',
      'u',
      'h1',
      'h2',
      'h3',
      'h4',
      'ul',
      'ol',
      'li',
      'blockquote',
      'span',
      'div',
      'a',
      'table',
      'thead',
      'tbody',
      'tr',
      'th',
      'td'
    ],
    ADD_ATTR: ['style', 'class', 'src', 'alt', 'href', 'target', 'rel', 'width', 'height', 'colspan', 'rowspan']
  })
})

const loadProduct = async () => {
  const id = Number(route.params.productId)
  if (!id) {
    ElMessage.error('产品ID无效')
    router.push('/')
    return
  }
  productId.value = id
  orderForm.productId = id

  loading.value = true
  try {
    const { data } = await productApi.get(id)
    product.value = data
    if (silentViewTimer) {
      clearTimeout(silentViewTimer)
      silentViewTimer = null
    }
    if (authStore.user?.roleType === 'USER') {
      silentViewTimer = setTimeout(() => {
        silentViewTimer = null
        void productApi.recordView(id).catch(() => {})
      }, 3000)
    }
  } catch (e: any) {
    ElMessage.error('产品加载失败')
  } finally {
    loading.value = false
  }
}

const createOrder = async () => {
  if (!product.value) {
    ElMessage.error('产品信息加载失败')
    return
  }

  syncPassengerRows(passengerRows.value, orderForm.quantity)
  const err = validatePassengers(passengerRows.value)
  if (err) {
    ElMessage.warning(err)
    return
  }

  loading.value = true
  try {
    const { data } = await orderApi.create({
      ...orderForm,
      passengers: passengerRows.value.map((r) => ({
        realName: r.realName.trim(),
        idCard: r.idCard.trim()
      }))
    })
    order.value = data
    showPayDialog.value = true
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '创建订单失败')
  } finally {
    loading.value = false
  }
}

const onPaidSuccess = () => {
  router.push('/orders')
}

const goBack = () => {
  router.back()
}

onMounted(loadProduct)

onUnmounted(() => {
  if (silentViewTimer) clearTimeout(silentViewTimer)
})
</script>

<template>
  <div class="order-create-page" v-loading="loading">
    <el-card v-if="product" class="hero-card" shadow="never">
      <el-carousel height="400px" indicator-position="outside" :interval="5200" arrow="hover">
        <el-carousel-item v-for="(url, idx) in carouselImages" :key="idx">
          <img :src="url" class="carousel-img" alt="" />
        </el-carousel-item>
      </el-carousel>
    </el-card>

    <el-card class="section-card">
      <template #header>
        <div class="header-actions">
          <span>创建订单</span>
          <el-button @click="goBack">返回列表</el-button>
        </div>
      </template>

      <div v-if="product" class="product-info">
        <h4>产品信息</h4>
        <el-descriptions :column="2" border>
          <el-descriptions-item label="产品ID">{{ product.productId }}</el-descriptions-item>
          <el-descriptions-item label="产品名称">{{ product.productName }}</el-descriptions-item>
          <el-descriptions-item label="分类">{{ product.category }}</el-descriptions-item>
          <el-descriptions-item label="目的地">{{ product.destination || '—' }}</el-descriptions-item>
          <el-descriptions-item label="标签" :span="2">{{ product.tags || '—' }}</el-descriptions-item>
          <el-descriptions-item label="价格">¥{{ product.price }}</el-descriptions-item>
          <el-descriptions-item label="库存">{{ product.stock }}</el-descriptions-item>
          <el-descriptions-item label="退改规则">{{ product.refundRule }}</el-descriptions-item>
          <el-descriptions-item label="状态">{{ product.status }}</el-descriptions-item>
          <el-descriptions-item label="综合评分" :span="2">
            <template v-if="(product.reviewCount ?? 0) > 0">
              <el-rate
                :model-value="Number(product.averageRating ?? 0)"
                disabled
                show-score
                score-template="{value} 分"
              />
              <span class="review-meta">{{ product.reviewCount }} 人评价</span>
            </template>
            <span v-else>暂无评价</span>
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <section v-if="safeRichHtml" class="itinerary-section">
        <h3 class="itinerary-title">行程详情</h3>
        <div class="rich-html" v-html="safeRichHtml" />
      </section>

      <el-form v-if="product" :model="orderForm" label-width="100px" class="order-form">
        <el-form-item label="产品ID">
          <el-input-number v-model="orderForm.productId" :min="1" disabled />
        </el-form-item>
        <el-form-item label="数量">
          <el-input-number v-model="orderForm.quantity" :min="1" :max="product.stock" />
        </el-form-item>
        <el-form-item label="出行日期" required>
          <el-date-picker
            v-model="orderForm.travelDate"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="请选择计划出行日"
            style="width: 100%"
            :disabled-date="(d: Date) => dayjs(d).isBefore(dayjs(), 'day')"
          />
        </el-form-item>
        <template v-for="(row, idx) in passengerRows" :key="idx">
          <el-divider content-position="left">出行人 {{ idx + 1 }}</el-divider>
          <el-form-item label="姓名">
            <el-input v-model="row.realName" placeholder="与证件一致的真实姓名" maxlength="50" show-word-limit />
          </el-form-item>
          <el-form-item label="身份证">
            <el-input v-model="row.idCard" placeholder="18 位大陆身份证号" maxlength="18" />
          </el-form-item>
        </template>
        <el-form-item v-if="!order">
          <el-button type="primary" @click="createOrder" :loading="loading" style="width: 100%">
            提交订单
          </el-button>
          <el-button @click="goBack">取消</el-button>
        </el-form-item>
        <el-form-item v-else>
          <el-alert type="info" show-icon :closable="false" title="订单已创建，请在弹窗中完成模拟支付" />
          <el-button type="primary" class="reopen-pay" @click="showPayDialog = true">打开支付窗口</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card v-if="productId" class="section-card similar-wrap">
      <ProductSimilarRail :product-id="productId" />
    </el-card>

    <PaymentDialog
      v-model="showPayDialog"
      :order="order"
      :product-name="product?.productName"
      @paid="onPaidSuccess"
    />
  </div>
</template>

<style scoped>
.order-create-page {
  width: 100%;
  min-height: 100vh;
  background: linear-gradient(180deg, #f0fdfa 0%, #f8fafc 50%, #f1f5f9 100%);
  padding: 24px 20px 40px;
}

.hero-card {
  border-radius: 18px;
  border: 1px solid rgba(13, 148, 136, 0.12);
  overflow: hidden;
  margin-bottom: 18px;
  box-shadow: 0 12px 40px rgba(15, 23, 42, 0.08);
}

.hero-card :deep(.el-card__body) {
  padding: 0;
}

.carousel-img {
  width: 100%;
  height: 400px;
  object-fit: cover;
  display: block;
}

.section-card {
  border-radius: 16px;
  border: 1px solid rgba(13, 148, 136, 0.1);
  box-shadow: 0 4px 24px rgba(15, 23, 42, 0.05);
}

.similar-wrap {
  margin-top: 16px;
}

.header-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.product-info {
  margin-bottom: 20px;
  padding: 20px;
  background: #fff;
  border-radius: 8px;
}

.product-info h4 {
  margin: 0 0 16px 0;
  color: #1e2f43;
}

.itinerary-section {
  margin: 0 0 24px;
  padding: 20px;
  background: linear-gradient(180deg, #f8fbff 0%, #fff 100%);
  border-radius: 10px;
  border: 1px solid #e8f0fc;
}

.itinerary-title {
  margin: 0 0 16px;
  font-size: 18px;
  font-weight: 600;
  color: #1e3a5f;
}

.rich-html {
  font-size: 15px;
  line-height: 1.75;
  color: #303133;
  word-break: break-word;
}

.rich-html :deep(img) {
  max-width: 100%;
  height: auto;
  display: block;
  border-radius: 8px;
  margin: 12px 0;
}

.rich-html :deep(p) {
  margin: 0 0 12px;
}

.rich-html :deep(h1),
.rich-html :deep(h2),
.rich-html :deep(h3) {
  margin: 16px 0 10px;
  color: #1e3a5f;
}

.rich-html :deep(a) {
  color: #409eff;
}

.review-meta {
  margin-left: 12px;
  font-size: 13px;
  color: #64748b;
}

.order-form {
  max-width: 600px;
}

.reopen-pay {
  margin-top: 12px;
}
</style>
