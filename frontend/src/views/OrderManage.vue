<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { InfoFilled } from '@element-plus/icons-vue'
import { orderApi, productApi, reviewApi } from '../api'
import { useAuthStore } from '../stores/auth'
import PaymentDialog from '../components/PaymentDialog.vue'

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
const loading = ref(false)
const orders = ref<Order[]>([])
const currentPage = ref(1)
const pageSize = ref(10)
const refundDialogVisible = ref(false)
const refundOrderId = ref<number | null>(null)
const refundApprove = ref(false)

const paymentVisible = ref(false)
const paymentOrder = ref<Order | null>(null)
const paymentProductName = ref('')
const productNameById = ref<Record<number, string>>({})

const reviewedOrderIds = ref<Set<number>>(new Set())
const reviewDialogVisible = ref(false)
const reviewSubmitting = ref(false)
const reviewForm = ref({
  orderId: 0,
  productId: 0,
  rating: 5,
  comment: ''
})

const isAdmin = computed(() => authStore.user?.roleType === 'ADMIN')
const isProvider = computed(() => authStore.user?.roleType === 'PROVIDER')
const isUser = computed(() => authStore.user?.roleType === 'USER')

const pagedOrders = computed(() => {
  const start = (currentPage.value - 1) * pageSize.value
  const end = start + pageSize.value
  return orders.value.slice(start, end)
})

const loadReviewedIds = async () => {
  if (!isUser.value) {
    reviewedOrderIds.value = new Set()
    return
  }
  try {
    const { data } = await reviewApi.reviewedOrderIds()
    const ids: number[] = data.orderIds ?? []
    reviewedOrderIds.value = new Set(ids.map(Number))
  } catch {
    reviewedOrderIds.value = new Set()
  }
}

const canReviewOrder = (order: Order) => {
  if (!isUser.value) return false
  const ok = order.orderStatus === 'PAID' || order.orderStatus === 'COMPLETED'
  return ok && !reviewedOrderIds.value.has(order.orderId)
}

const openReviewDialog = (row: Order) => {
  reviewForm.value = {
    orderId: row.orderId,
    productId: row.productId,
    rating: 5,
    comment: ''
  }
  reviewDialogVisible.value = true
}

const submitReview = async () => {
  const f = reviewForm.value
  if (!f.rating || f.rating < 1) {
    ElMessage.warning('请选择星级评分')
    return
  }
  reviewSubmitting.value = true
  try {
    await reviewApi.create({
      orderId: f.orderId,
      productId: f.productId,
      rating: f.rating,
      comment: f.comment.trim() || undefined
    })
    ElMessage.success('评价提交成功')
    reviewDialogVisible.value = false
    await loadReviewedIds()
    await loadOrders()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '评价失败')
  } finally {
    reviewSubmitting.value = false
  }
}

const loadOrders = async () => {
  loading.value = true
  try {
    const [ordRes, prodRes] = await Promise.all([
      orderApi.list(),
      productApi.list().catch(() => ({ data: [] as { productId: number; productName: string }[] }))
    ])
    orders.value = ordRes.data.sort((a: Order, b: Order) => b.orderId - a.orderId)
    const map: Record<number, string> = {}
    for (const p of prodRes.data || []) {
      map[p.productId] = p.productName
    }
    productNameById.value = map
    await loadReviewedIds()
  } catch (e: any) {
    ElMessage.error('加载订单列表失败')
  } finally {
    loading.value = false
  }
}

const getStatusTag = (status: string) => {
  const statusMap: Record<string, { type: string; text: string }> = {
    UNPAID: { type: 'warning', text: '待支付' },
    PAID: { type: 'success', text: '已支付' },
    COMPLETED: { type: 'info', text: '已完成' },
    REFUNDING: { type: 'warning', text: '退款申请中' },
    REFUNDED: { type: 'info', text: '已退款' },
    CANCELLED: { type: 'danger', text: '已取消' }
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

const canCancelOrder = (order: Order) => {
  return isUser.value && order.orderStatus === 'PAID'
}

const canProcessRefund = (order: Order) => {
  return (isProvider.value || isAdmin.value) && order.orderStatus === 'REFUNDING'
}

const handleCancelOrder = async (orderId: number) => {
  try {
    await ElMessageBox.confirm('确定要取消此订单吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    
    loading.value = true
    await orderApi.cancel(orderId)
    ElMessage.success('退款申请已提交')
    await loadOrders()
  } catch (e: any) {
    if (e !== 'cancel') {
      ElMessage.error(e?.response?.data?.message || '操作失败')
    }
  } finally {
    loading.value = false
  }
}

const openRefundDialog = (orderId: number) => {
  refundOrderId.value = orderId
  refundDialogVisible.value = true
}

const openPayDialog = (row: Order) => {
  paymentOrder.value = row
  paymentProductName.value = productNameById.value[row.productId] || `产品 #${row.productId}`
  paymentVisible.value = true
}

const handleRefund = async () => {
  if (!refundOrderId.value) return
  
  loading.value = true
  try {
    await orderApi.refund(refundOrderId.value, refundApprove.value)
    const message = refundApprove.value ? '退款已处理，库存已恢复' : '退款申请已拒绝'
    ElMessage.success(message)
    refundDialogVisible.value = false
    refundOrderId.value = null
    await loadOrders()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '操作失败')
  } finally {
    loading.value = false
  }
}

onMounted(loadOrders)
</script>

<template>
  <div class="order-manage" v-loading="loading">
    <div class="page-header">
      <h2>{{ isAdmin ? '订单监控' : isProvider ? '订单处理' : '我的订单' }}</h2>
    </div>

    <el-card class="table-card">
      <el-table :data="pagedOrders" stripe>
        <el-table-column prop="orderId" label="订单号" width="120" />
        <el-table-column prop="userId" label="用户ID" width="100" v-if="isAdmin" />
        <el-table-column prop="productId" label="产品ID" width="100" />
        <el-table-column prop="quantity" label="数量" width="80" />
        <el-table-column prop="totalAmount" label="金额" width="120">
          <template #default="{ row }">¥{{ row.totalAmount.toFixed(2) }}</template>
        </el-table-column>
        <el-table-column prop="orderStatus" label="状态" width="120">
          <template #default="{ row }">
            <el-tag :type="getStatusTag(row.orderStatus).type">
              {{ getStatusTag(row.orderStatus).text }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="180">
          <template #default="{ row }">{{ formatDate(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="260" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="isUser && row.orderStatus === 'UNPAID'"
              type="success"
              link
              @click="openPayDialog(row)"
            >
              去支付
            </el-button>
            <el-button
              v-if="canReviewOrder(row)"
              type="primary"
              link
              @click="openReviewDialog(row)"
            >
              去评价
            </el-button>
            <el-button 
              v-if="canCancelOrder(row)" 
              type="warning" 
              link 
              @click="handleCancelOrder(row.orderId)"
            >
              申请退款
            </el-button>
            <el-button 
              v-if="canProcessRefund(row)" 
              type="primary" 
              link 
              @click="openRefundDialog(row.orderId)"
            >
              处理退款
            </el-button>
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

    <PaymentDialog
      v-model="paymentVisible"
      :order="paymentOrder"
      :product-name="paymentProductName"
      @paid="loadOrders"
    />

    <el-dialog v-model="reviewDialogVisible" title="发表评价" width="480px" destroy-on-close>
      <el-form label-width="80px">
        <el-form-item label="评分">
          <el-rate v-model="reviewForm.rating" :max="5" show-score />
        </el-form-item>
        <el-form-item label="评价内容">
          <el-input
            v-model="reviewForm.comment"
            type="textarea"
            :rows="4"
            maxlength="500"
            show-word-limit
            placeholder="分享您的出行体验（选填）"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reviewDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="reviewSubmitting" @click="submitReview">提交评价</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="refundDialogVisible" title="处理退款" width="400px">
      <el-form label-width="80px">
        <el-form-item label="处理方式">
          <el-radio-group v-model="refundApprove">
            <el-radio :label="true">同意退款</el-radio>
            <el-radio :label="false">拒绝退款</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item>
          <div class="refund-tip">
            <el-icon><InfoFilled /></el-icon>
            <span v-if="refundApprove">同意后将恢复产品库存</span>
            <span v-else>拒绝后订单将恢复为已支付状态</span>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="refundDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleRefund">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.order-manage {
  padding: 20px;
}

.page-header {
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

.refund-tip {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: #909399;
}
</style>
