<script setup lang="ts">
import { ref, watch, onUnmounted } from 'vue'
import { ElMessage } from 'element-plus'
import { orderApi } from '../api'

export type PaymentOrderPayload = {
  orderId: number
  totalAmount: number
  quantity: number
  createdAt?: string | number[] | null
  productId?: number
}

const props = defineProps<{
  modelValue: boolean
  order: PaymentOrderPayload | null
  productName?: string
}>()

const emit = defineEmits<{
  'update:modelValue': [boolean]
  paid: []
  timeout: []
}>()

const paying = ref(false)
const countdownText = ref('15分00秒')

/** 占位：模拟聚合收款码 */
const qrPlaceholder =
  'https://api.qrserver.com/v1/create-qr-code/?size=200x200&data=' +
  encodeURIComponent('TourMockPay://order')

let timerId: number | null = null

function parseCreatedMs(createdAt: PaymentOrderPayload['createdAt']): number {
  if (createdAt == null) return Date.now()
  if (typeof createdAt === 'string') {
    const t = new Date(createdAt).getTime()
    return Number.isNaN(t) ? Date.now() : t
  }
  if (Array.isArray(createdAt)) {
    const [y, m = 1, d = 1, h = 0, mi = 0, s = 0] = createdAt
    return new Date(y, m - 1, d, h, mi, s).getTime()
  }
  return Date.now()
}

function formatRemaining(ms: number): string {
  if (ms <= 0) return '0分00秒'
  const sec = Math.ceil(ms / 1000)
  const m = Math.floor(sec / 60)
  const s = sec % 60
  return `${m}分${String(s).padStart(2, '0')}秒`
}

function clearTimer() {
  if (timerId != null) {
    clearInterval(timerId)
    timerId = null
  }
}

function tick() {
  const order = props.order
  if (!order) return
  const deadline = parseCreatedMs(order.createdAt) + 15 * 60 * 1000
  const rem = deadline - Date.now()
  countdownText.value = formatRemaining(rem)
  if (rem <= 0) {
    clearTimer()
    emit('update:modelValue', false)
    ElMessage.warning('支付超时')
    emit('timeout')
  }
}

function startTimer() {
  clearTimer()
  if (!props.modelValue || !props.order) return
  tick()
  timerId = window.setInterval(tick, 1000)
}

watch(
  () => [props.modelValue, props.order?.orderId, props.order?.createdAt] as const,
  () => {
    if (props.modelValue && props.order) {
      startTimer()
    } else {
      clearTimer()
    }
  }
)

onUnmounted(() => clearTimer())

const close = () => {
  emit('update:modelValue', false)
}

const mockPay = async () => {
  if (!props.order) return
  paying.value = true
  try {
    await orderApi.pay(props.order.orderId)
    clearTimer()
    emit('update:modelValue', false)
    ElMessage.success('支付成功！祝您旅途愉快')
    emit('paid')
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '支付失败')
  } finally {
    paying.value = false
  }
}
</script>

<template>
  <el-dialog
    :model-value="modelValue"
    title="收银台 · 模拟支付"
    width="420px"
    align-center
    destroy-on-close
    class="pay-dialog"
    @update:model-value="emit('update:modelValue', $event)"
  >
    <div v-if="order" class="pay-body">
      <p class="hint">请在 <strong class="cd">{{ countdownText }}</strong> 内完成支付</p>
      <div class="amount-block">
        <span class="currency">¥</span>
        <span class="amount">{{ Number(order.totalAmount).toFixed(2) }}</span>
      </div>
      <p class="sub">{{ productName || '旅游产品' }} × {{ order.quantity }}</p>

      <div class="qr-wrap">
        <el-image :src="qrPlaceholder" fit="contain" class="qr-img">
          <template #error>
            <div class="qr-fallback">扫码支付（演示）</div>
          </template>
        </el-image>
        <p class="qr-tip">微信 / 支付宝（模拟）</p>
      </div>

      <el-button
        type="success"
        size="large"
        class="mock-btn"
        :loading="paying"
        @click="mockPay"
      >
        模拟支付成功
      </el-button>
      <el-button text type="info" class="later-btn" @click="close">稍后再付</el-button>
    </div>
  </el-dialog>
</template>

<style scoped>
.pay-body {
  text-align: center;
  padding: 8px 4px 0;
}

.hint {
  margin: 0 0 16px;
  font-size: 14px;
  color: #606266;
}

.cd {
  color: #e6a23c;
  font-size: 16px;
}

.amount-block {
  margin-bottom: 8px;
  line-height: 1;
}

.currency {
  font-size: 22px;
  color: #f56c6c;
  font-weight: 600;
  vertical-align: super;
}

.amount {
  font-size: 40px;
  font-weight: 800;
  color: #f56c6c;
  letter-spacing: -1px;
}

.sub {
  margin: 0 0 20px;
  font-size: 13px;
  color: #909399;
}

.qr-wrap {
  margin: 0 auto 20px;
  padding: 16px;
  background: linear-gradient(180deg, #f0f9ff 0%, #fff 100%);
  border-radius: 12px;
  border: 1px solid #e4e7ed;
}

.qr-img {
  width: 200px;
  height: 200px;
  margin: 0 auto;
  display: block;
  border-radius: 8px;
}

.qr-fallback {
  width: 200px;
  height: 200px;
  margin: 0 auto;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f5f7fa;
  color: #909399;
  font-size: 14px;
  border-radius: 8px;
}

.qr-tip {
  margin: 10px 0 0;
  font-size: 12px;
  color: #909399;
}

.mock-btn {
  width: 100%;
  font-weight: 600;
  margin-bottom: 8px;
}

.later-btn {
  width: 100%;
}
</style>
