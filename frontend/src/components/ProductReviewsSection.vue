<script setup lang="ts">
import { ref, watch } from 'vue'
import { productApi } from '../api'

export type ProductReviewItem = {
  reviewId: number
  productId: number
  maskedUsername: string
  rating: number
  comment: string | null
  createdAt: string
  isAppended?: boolean
  appendComment?: string | null
  appendImages?: string | null
  appendedAt?: string | null
}

export type StarDistributionItem = {
  star: number
  count: number
  percent: number
}

const props = withDefaults(
  defineProps<{
    productId: number | null
  }>(),
  {
    productId: null
  }
)

const loading = ref(false)
const statsLoading = ref(false)
const list = ref<ProductReviewItem[]>([])
const averageRating = ref(0)
const totalCount = ref(0)
const distribution = ref<StarDistributionItem[]>([])

const formatTime = (iso: string) => {
  if (!iso) return ''
  return new Date(iso).toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

const appendImageUrls = (raw: string | null | undefined) => {
  if (!raw?.trim()) return []
  return raw
    .split(',')
    .map((s) => s.trim())
    .filter(Boolean)
}

const loadStats = async () => {
  if (props.productId == null) {
    averageRating.value = 0
    totalCount.value = 0
    distribution.value = []
    return
  }
  statsLoading.value = true
  try {
    const { data } = await productApi.reviewStats(props.productId)
    averageRating.value = Number(data?.averageRating ?? 0)
    totalCount.value = Number(data?.totalCount ?? 0)
    const dist = data?.distribution
    distribution.value = Array.isArray(dist) ? dist : []
  } catch {
    averageRating.value = 0
    totalCount.value = 0
    distribution.value = []
  } finally {
    statsLoading.value = false
  }
}

const load = async () => {
  if (props.productId == null) {
    list.value = []
    return
  }
  loading.value = true
  try {
    await loadStats()
    const { data } = await productApi.reviews(props.productId)
    list.value = Array.isArray(data) ? data : []
  } catch {
    list.value = []
  } finally {
    loading.value = false
  }
}

watch(
  () => props.productId,
  () => {
    load()
  },
  { immediate: true }
)
</script>

<template>
  <div class="product-reviews-section" v-loading="loading">
    <div v-if="productId != null" class="stats-panel" v-loading="statsLoading">
      <div class="stats-left">
        <div class="avg-label">综合评分</div>
        <div class="avg-score">{{ averageRating.toFixed(1) }}</div>
        <div class="avg-sub">共 {{ totalCount }} 条评价</div>
      </div>
      <div class="stats-right">
        <div v-for="row in distribution" :key="row.star" class="star-row">
          <span class="star-label">{{ row.star }} 星</span>
          <el-progress
            :percentage="Math.min(100, row.percent)"
            :stroke-width="10"
            :show-text="false"
            class="star-bar"
          />
          <span class="star-pct">{{ row.percent }}%</span>
          <span class="star-cnt">{{ row.count }} 条</span>
        </div>
      </div>
    </div>

    <el-empty v-if="!list.length && !loading" description="暂无评价" />
    <div v-else class="review-list">
      <div v-for="r in list" :key="r.reviewId" class="review-item">
        <div class="review-meta">
          <span class="name">{{ r.maskedUsername }}</span>
          <el-rate :model-value="r.rating" disabled show-score score-template="{value} 分" />
          <span class="time">{{ formatTime(r.createdAt) }}</span>
        </div>
        <p class="comment">{{ r.comment?.trim() || '此用户未填写文字评价' }}</p>
        <div v-if="r.isAppended && (r.appendComment?.trim() || appendImageUrls(r.appendImages).length)" class="append-block">
          <div class="append-tag">用户追评</div>
          <p v-if="r.appendComment?.trim()" class="comment append-text">{{ r.appendComment.trim() }}</p>
          <div v-if="appendImageUrls(r.appendImages).length" class="append-images">
            <el-image
              v-for="(url, idx) in appendImageUrls(r.appendImages)"
              :key="idx"
              :src="url"
              :preview-src-list="appendImageUrls(r.appendImages)"
              :initial-index="idx"
              fit="cover"
              class="append-thumb"
            />
          </div>
          <div v-if="r.appendedAt" class="append-time">{{ formatTime(r.appendedAt) }}</div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.product-reviews-section {
  min-height: 80px;
}

.stats-panel {
  display: flex;
  flex-wrap: wrap;
  gap: 20px;
  padding: 16px 18px;
  margin-bottom: 20px;
  border: 1px solid #ebeef5;
  border-radius: 10px;
  background: linear-gradient(135deg, #fafbfc 0%, #f4f7fb 100%);
}

.stats-left {
  min-width: 120px;
  text-align: center;
}

.avg-label {
  font-size: 13px;
  color: #909399;
}

.avg-score {
  font-size: 42px;
  font-weight: 700;
  color: #ff6a00;
  line-height: 1.1;
  margin: 4px 0;
}

.avg-sub {
  font-size: 12px;
  color: #909399;
}

.stats-right {
  flex: 1;
  min-width: 220px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.star-row {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 13px;
}

.star-label {
  width: 36px;
  color: #606266;
}

.star-bar {
  flex: 1;
  min-width: 80px;
}

.star-pct {
  width: 44px;
  text-align: right;
  color: #606266;
}

.star-cnt {
  width: 52px;
  font-size: 12px;
  color: #909399;
}

.review-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.review-item {
  padding: 12px 14px;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  background: #fafbfc;
}

.review-meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px;
  margin-bottom: 8px;
}

.review-meta .name {
  font-weight: 600;
  color: #303133;
}

.review-meta .time {
  font-size: 12px;
  color: #909399;
  margin-left: auto;
}

.comment {
  margin: 0;
  color: #606266;
  line-height: 1.6;
  font-size: 14px;
}

.append-block {
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px dashed #dcdfe6;
}

.append-tag {
  display: inline-block;
  font-size: 12px;
  color: #e6a23c;
  background: #fdf6ec;
  border: 1px solid #f5dab1;
  border-radius: 4px;
  padding: 2px 8px;
  margin-bottom: 8px;
}

.append-text {
  margin-top: 0;
}

.append-images {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 8px;
}

.append-thumb {
  width: 72px;
  height: 72px;
  border-radius: 6px;
  border: 1px solid #ebeef5;
}

.append-time {
  font-size: 12px;
  color: #909399;
  margin-top: 8px;
}
</style>
