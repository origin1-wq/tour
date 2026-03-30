<script setup lang="ts">
import { computed, onMounted, ref, reactive, watch } from 'vue'
import dayjs from 'dayjs'
import { ElMessage, ElMessageBox } from 'element-plus'
import { auditApi, orderApi, productApi, reviewApi } from '../api'
import {
  syncPassengerRows,
  validatePassengers,
  type PassengerRow
} from '../utils/passengers'
import { useAuthStore } from '../stores/auth'
import PaymentDialog from '../components/PaymentDialog.vue'

const authStore = useAuthStore()
const orders = ref<any[]>([])
const audits = ref<any[]>([])
const products = ref<any[]>([])
const loading = ref(false)
const page = ref(1)
const pageSize = ref(10)
const auditPage = ref(1)
const auditPageSize = ref(8)
const auditTotal = ref(0)
const isAdmin = computed(() => authStore.user?.roleType === 'ADMIN')
const isUser = computed(() => authStore.user?.roleType === 'USER')
type ReviewMineItem = {
  reviewId: number
  orderId: number
  productId: number
  rating: number
  comment: string | null
  isAppended: boolean
  createdAt: string
}

const reviewedOrderIds = ref<Set<number>>(new Set())
const myReviews = ref<ReviewMineItem[]>([])
const reviewDialogVisible = ref(false)
const reviewSubmitting = ref(false)
const reviewForm = reactive({
  orderId: 0,
  productId: 0,
  rating: 5,
  comment: ''
})
const editReviewVisible = ref(false)
const editReviewSubmitting = ref(false)
const editReviewForm = reactive({
  reviewId: 0,
  productId: 0,
  rating: 5,
  comment: ''
})
const appendReviewVisible = ref(false)
const appendReviewSubmitting = ref(false)
const appendReviewForm = reactive({
  reviewId: 0,
  appendComment: '',
  appendImages: ''
})
const dialogVisible = ref(false)
const dialogTitle = ref('')
const productDialogVisible = ref(false)
const orderForm = reactive({
  orderId: 0,
  orderStatus: ''
})
const createOrderPassengers = ref<PassengerRow[]>([{ realName: '', idCard: '' }])

const createOrderForm = reactive({
  productId: 0,
  quantity: 1,
  travelDate: dayjs().format('YYYY-MM-DD')
})

watch(
  () => createOrderForm.quantity,
  (q) => syncPassengerRows(createOrderPassengers.value, q),
  { immediate: true }
)

const paymentVisible = ref(false)
const paymentOrder = ref<any>(null)
const paymentProductName = ref('')

const orderTableRef = ref<{ clearSelection: () => void } | null>(null)
const selectedOrders = ref<any[]>([])

const selectableOnlyUnpaid = (row: any) => row.orderStatus === 'UNPAID'

const onOrderSelectionChange = (rows: any[]) => {
  selectedOrders.value = rows
}

/** 仅当所选订单全部为待支付时可用（选择列已限制只能选 UNPAID） */
const canBatchCancel = computed(
  () =>
    isUser.value &&
    selectedOrders.value.length > 0 &&
    selectedOrders.value.every((r) => r.orderStatus === 'UNPAID')
)

const batchCancelOrders = async () => {
  if (!canBatchCancel.value) return
  try {
    await ElMessageBox.confirm(
      `确定批量取消选中的 ${selectedOrders.value.length} 笔待支付订单？库存将释放。`,
      '批量取消订单',
      { type: 'warning', confirmButtonText: '确定取消', cancelButtonText: '关闭' }
    )
    const ids = selectedOrders.value.map((r) => r.orderId)
    await orderApi.batchCancel(ids)
    ElMessage.success('批量取消成功')
    orderTableRef.value?.clearSelection()
    selectedOrders.value = []
    await load()
  } catch (e: any) {
    if (e !== 'cancel') {
      ElMessage.error(e?.response?.data?.message || '批量取消失败')
    }
  }
}

const pagedOrders = computed(() => {
  const start = (page.value - 1) * pageSize.value
  return orders.value.slice(start, start + pageSize.value)
})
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


const loadMyReviews = async () => {
  if (!isUser.value) {
    myReviews.value = []
    reviewedOrderIds.value = new Set()
    return
  }
  try {
    const { data } = await reviewApi.mine()
    const list: ReviewMineItem[] = Array.isArray(data) ? data : []
    myReviews.value = list
    reviewedOrderIds.value = new Set(list.map((r) => r.orderId))
  } catch {
    myReviews.value = []
    reviewedOrderIds.value = new Set()
  }
}

const reviewMeta = (row: any) => myReviews.value.find((r) => r.orderId === row.orderId)

const canEditReviewWindow = (createdAt: string | undefined) => {
  if (!createdAt) return false
  return dayjs().diff(dayjs(createdAt), 'day') < 7
}

const canReviewOrder = (row: any) => {
  if (!isUser.value) return false
  const ok = row.orderStatus === 'PAID' || row.orderStatus === 'COMPLETED'
  if (!ok) return false
  return !reviewedOrderIds.value.has(row.orderId)
}

const openReviewDialog = (row: any) => {
  reviewForm.orderId = row.orderId
  reviewForm.productId = row.productId
  reviewForm.rating = 5
  reviewForm.comment = ''
  reviewDialogVisible.value = true
}

const submitReview = async () => {
  if (!reviewForm.rating || reviewForm.rating < 1) {
    ElMessage.warning('请选择星级评分')
    return
  }
  reviewSubmitting.value = true
  try {
    await reviewApi.create({
      orderId: reviewForm.orderId,
      productId: reviewForm.productId,
      rating: reviewForm.rating,
      comment: reviewForm.comment.trim() || undefined
    })
    ElMessage.success('评价提交成功')
    reviewDialogVisible.value = false
    await loadMyReviews()
    await load()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '评价失败')
  } finally {
    reviewSubmitting.value = false
  }
}

const openEditReviewDialog = (row: any) => {
  const m = reviewMeta(row)
  if (!m) return
  editReviewForm.reviewId = m.reviewId
  editReviewForm.productId = m.productId
  editReviewForm.rating = m.rating
  editReviewForm.comment = m.comment || ''
  editReviewVisible.value = true
}

const submitEditReview = async () => {
  if (!editReviewForm.rating || editReviewForm.rating < 1) {
    ElMessage.warning('请选择星级评分')
    return
  }
  editReviewSubmitting.value = true
  try {
    await reviewApi.update(editReviewForm.reviewId, {
      rating: editReviewForm.rating,
      comment: editReviewForm.comment.trim() || undefined
    })
    ElMessage.success('评价已更新')
    editReviewVisible.value = false
    await loadMyReviews()
    await load()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '修改失败')
  } finally {
    editReviewSubmitting.value = false
  }
}

const openAppendReviewDialog = (row: any) => {
  const m = reviewMeta(row)
  if (!m) return
  appendReviewForm.reviewId = m.reviewId
  appendReviewForm.appendComment = ''
  appendReviewForm.appendImages = ''
  appendReviewVisible.value = true
}

const submitAppendReview = async () => {
  if (!appendReviewForm.appendComment.trim()) {
    ElMessage.warning('请填写追评内容')
    return
  }
  appendReviewSubmitting.value = true
  try {
    await reviewApi.append(appendReviewForm.reviewId, {
      appendComment: appendReviewForm.appendComment.trim(),
      appendImages: appendReviewForm.appendImages.trim() || undefined
    })
    ElMessage.success('追评提交成功')
    appendReviewVisible.value = false
    await loadMyReviews()
    await load()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '追评失败')
  } finally {
    appendReviewSubmitting.value = false
  }
}

const load = async () => {
  loading.value = true
  try {
    if (localStorage.getItem('token') && !authStore.user) {
      await authStore.fetchMe()
    }
    const { data } = await orderApi.list()
    orders.value = data
    page.value = 1
    await loadMyReviews()
    if (isAdmin.value) {
      auditPage.value = 1
      await loadAudits()
    } else {
      audits.value = []
      auditTotal.value = 0
    }
    const productsData = await productApi.list()
    products.value = productsData.data
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '订单加载失败')
  } finally {
    loading.value = false
  }
}

const openEditDialog = (order: any) => {
  dialogTitle.value = '编辑订单'
  dialogVisible.value = true
  Object.assign(orderForm, {
    orderId: order.orderId,
    orderStatus: order.orderStatus
  })
}

const updateOrder = async () => {
  try {
    await orderApi.update(orderForm.orderId, { orderStatus: orderForm.orderStatus })
    ElMessage.success('订单更新成功')
    dialogVisible.value = false
    await load()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '更新失败')
  }
}

const deleteOrder = async (orderId: number) => {
  try {
    await ElMessageBox.confirm('确定要删除这个订单吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await orderApi.remove(orderId)
    ElMessage.success('订单删除成功')
    await load()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '删除失败')
  }
}

const submit = () => {
  updateOrder()
}

const openCreateOrderDialog = () => {
  productDialogVisible.value = true
  Object.assign(createOrderForm, {
    productId: 0,
    quantity: 1,
    travelDate: dayjs().format('YYYY-MM-DD')
  })
  createOrderPassengers.value = [{ realName: '', idCard: '' }]
  syncPassengerRows(createOrderPassengers.value, createOrderForm.quantity)
}

const selectProduct = (product: any) => {
  Object.assign(createOrderForm, {
    productId: product.productId,
    quantity: 1
  })
  productDialogVisible.value = false
}

const createOrder = async () => {
  syncPassengerRows(createOrderPassengers.value, createOrderForm.quantity)
  const err = validatePassengers(createOrderPassengers.value)
  if (err) {
    ElMessage.warning(err)
    return
  }
  try {
    const { data } = await orderApi.create({
      ...createOrderForm,
      passengers: createOrderPassengers.value.map((r) => ({
        realName: r.realName.trim(),
        idCard: r.idCard.trim()
      }))
    })
    paymentOrder.value = data
    const p = products.value.find((x: any) => x.productId === data.productId)
    paymentProductName.value = p?.productName || `产品 #${data.productId}`
    productDialogVisible.value = false
    Object.assign(createOrderForm, {
      productId: 0,
      quantity: 1,
      travelDate: dayjs().format('YYYY-MM-DD')
    })
    paymentVisible.value = true
    await load()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '创建失败')
  }
}

const openPayDialog = (row: any) => {
  paymentOrder.value = row
  const p = products.value.find((x: any) => x.productId === row.productId)
  paymentProductName.value = p?.productName || `产品 #${row.productId}`
  paymentVisible.value = true
}

const onPaymentPaid = async () => {
  await load()
}

onMounted(load)
</script>

<template>
  <div class="order-page" v-loading="loading">
    <el-card class="section-card">
      <template #header>
        <div class="header-actions">
          <span>我的订单</span>
          <div class="header-right">
            <el-button
              v-if="isUser"
              type="danger"
              plain
              :disabled="!canBatchCancel"
              @click="batchCancelOrders"
            >
              批量取消
            </el-button>
            <el-button type="primary" @click="openCreateOrderDialog">创建订单</el-button>
          </div>
        </div>
      </template>
      <p v-if="isUser" class="batch-hint">勾选待支付订单后可批量取消；仅 UNPAID 状态可选。</p>
      <el-table
        ref="orderTableRef"
        :data="pagedOrders"
        size="small"
        row-key="orderId"
        @selection-change="onOrderSelectionChange"
      >
        <el-table-column
          v-if="isUser"
          type="selection"
          width="48"
          :selectable="selectableOnlyUnpaid"
        />
        <el-table-column prop="orderId" label="订单号" width="120" />
        <el-table-column prop="productId" label="产品ID" width="100" />
        <el-table-column prop="quantity" label="数量" width="80" />
        <el-table-column label="出行日期" width="120">
          <template #default="{ row }">{{ row.travelDate || '—' }}</template>
        </el-table-column>
        <el-table-column prop="totalAmount" label="金额" width="120" />
        <el-table-column prop="orderStatus" label="状态" width="120" />
        <el-table-column prop="createdAt" label="创建时间" width="180" />
        <el-table-column label="操作" min-width="280" v-if="isUser">
          <template #default="{ row }">
            <el-button v-if="row.orderStatus === 'UNPAID'" type="success" link @click="openPayDialog(row)">
              去支付
            </el-button>
            <el-button v-if="canReviewOrder(row)" type="primary" link @click="openReviewDialog(row)">
              去评价
            </el-button>
            <template v-else-if="reviewedOrderIds.has(row.orderId)">
              <el-button
                v-if="reviewMeta(row) && canEditReviewWindow(reviewMeta(row)!.createdAt)"
                type="primary"
                link
                @click="openEditReviewDialog(row)"
              >
                修改评价
              </el-button>
              <el-button
                v-if="reviewMeta(row) && !reviewMeta(row)!.isAppended"
                type="warning"
                link
                @click="openAppendReviewDialog(row)"
              >
                追加评价
              </el-button>
              <span
                v-if="
                  reviewMeta(row) &&
                  !canEditReviewWindow(reviewMeta(row)!.createdAt) &&
                  reviewMeta(row)!.isAppended
                "
                class="op-muted"
              >
                已评价
              </span>
            </template>
            <span
              v-else-if="row.orderStatus !== 'UNPAID' && !canReviewOrder(row)"
              class="op-muted"
            >
              —
            </span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" v-if="isAdmin">
          <template #default="{ row }">
            <el-button type="primary" link @click="openEditDialog(row)">编辑</el-button>
            <el-button type="danger" link @click="deleteOrder(row.orderId)">删除</el-button>
          </template>
        </el-table-column>
        </el-table>
      <el-pagination
        v-model:current-page="page"
        v-model:page-size="pageSize"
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

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="500px">
      <el-form :model="orderForm" label-width="100px">
        <el-form-item label="订单状态">
          <el-select v-model="orderForm.orderStatus" style="width: 140px">
            <el-option label="待支付" value="UNPAID" />
            <el-option label="已支付" value="PAID" />
            <el-option label="已取消" value="CANCELLED" />
            <el-option label="已完成" value="COMPLETED" />
            <el-option label="已退款" value="REFUNDED" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="submit">确定</el-button>
          <el-button @click="dialogVisible = false">取消</el-button>
        </el-form-item>
      </el-form>
    </el-dialog>

    <el-dialog v-model="reviewDialogVisible" title="发表评价" width="480px" destroy-on-close>
      <el-form label-width="80px">
        <el-form-item label="评分">
          <el-rate v-model="reviewForm.rating" :max="5" show-score />
        </el-form-item>
        <el-form-item label="评价内容">
          <el-input v-model="reviewForm.comment" type="textarea" :rows="4" maxlength="500" show-word-limit placeholder="分享您的出行体验（选填）" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reviewDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="reviewSubmitting" @click="submitReview">提交评价</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="editReviewVisible" title="修改评价" width="480px" destroy-on-close>
      <p class="dialog-hint">评价发布后 7 天内可修改星级与文字。</p>
      <el-form label-width="80px">
        <el-form-item label="评分">
          <el-rate v-model="editReviewForm.rating" :max="5" show-score />
        </el-form-item>
        <el-form-item label="评价内容">
          <el-input
            v-model="editReviewForm.comment"
            type="textarea"
            :rows="4"
            maxlength="2000"
            show-word-limit
            placeholder="分享您的出行体验（选填）"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editReviewVisible = false">取消</el-button>
        <el-button type="primary" :loading="editReviewSubmitting" @click="submitEditReview">保存修改</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="appendReviewVisible" title="追加评价" width="480px" destroy-on-close>
      <p class="dialog-hint">每条订单仅可追评一次，提交后不可撤销。</p>
      <el-form label-width="100px">
        <el-form-item label="追评内容" required>
          <el-input
            v-model="appendReviewForm.appendComment"
            type="textarea"
            :rows="4"
            maxlength="2000"
            show-word-limit
            placeholder="补充使用体验、后续服务等"
          />
        </el-form-item>
        <el-form-item label="追评图片">
          <el-input
            v-model="appendReviewForm.appendImages"
            type="textarea"
            :rows="2"
            placeholder="图片 URL，多个请用英文逗号分隔（可选）"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="appendReviewVisible = false">取消</el-button>
        <el-button type="primary" :loading="appendReviewSubmitting" @click="submitAppendReview">提交追评</el-button>
      </template>
    </el-dialog>

    <PaymentDialog
      v-model="paymentVisible"
      :order="paymentOrder"
      :product-name="paymentProductName"
      @paid="onPaymentPaid"
    />

    <el-dialog v-model="productDialogVisible" title="选择产品创建订单" width="800px">
      <el-form :model="createOrderForm" label-width="100px">
        <el-form-item label="选择产品">
          <el-select v-model="createOrderForm.productId" placeholder="请选择产品" style="width: 100%">
            <el-option
              v-for="product in products"
              :key="product.productId"
              :label="product.productName"
              :value="product.productId"
            >
              <div style="display: flex; justify-content: space-between; align-items: center; width: 100%;">
                <span>{{ product.productName }}</span>
                <span style="color: #f56c6c; font-weight: bold;">¥{{ product.price }}</span>
              </div>
            </el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="数量">
          <el-input-number v-model="createOrderForm.quantity" :min="1" :max="10" />
        </el-form-item>
        <el-form-item label="出行日期">
          <el-date-picker
            v-model="createOrderForm.travelDate"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="选择出行日"
            style="width: 100%"
            :disabled-date="(d: Date) => dayjs(d).isBefore(dayjs(), 'day')"
          />
        </el-form-item>
        <template v-for="(row, idx) in createOrderPassengers" :key="idx">
          <el-divider content-position="left">出行人 {{ idx + 1 }}</el-divider>
          <el-form-item label="姓名">
            <el-input v-model="row.realName" placeholder="真实姓名" maxlength="50" />
          </el-form-item>
          <el-form-item label="身份证">
            <el-input v-model="row.idCard" placeholder="18 位身份证号" maxlength="18" />
          </el-form-item>
        </template>
        <el-form-item>
          <el-button type="primary" @click="createOrder">确定</el-button>
          <el-button @click="productDialogVisible = false">取消</el-button>
        </el-form-item>
      </el-form>
    </el-dialog>
  </div>
</template>

<style scoped>
.order-page {
  width: 100%;
}

.section-card {
  border-radius: 10px;
  border: 1px solid #e5eefb;
}

.section-gap {
  margin-top: 16px;
}

.pager {
  margin-top: 12px;
  justify-content: flex-end;
}

.header-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
  width: 100%;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 10px;
}

.batch-hint {
  margin: 0 0 10px;
  font-size: 12px;
  color: #909399;
}

.op-muted {
  color: #c0c4cc;
  font-size: 13px;
}

.dialog-hint {
  margin: 0 0 12px;
  font-size: 12px;
  color: #909399;
  line-height: 1.5;
}
</style>