<script setup lang="ts">
import ProductFavoriteButton from './ProductFavoriteButton.vue'
import { splitProductTags } from '../utils/productTags'

export type GuessItem = {
  productId: number
  productName?: string
  price?: number
  category?: string
  stock?: number
  refundRule?: string
  imageUrl?: string
  tags?: string
  recommendReason?: string
}

withDefaults(
  defineProps<{
    items: GuessItem[]
    loading?: boolean
  }>(),
  { loading: false }
)

const emit = defineEmits<{
  book: [productId: number]
}>()

const tagType = (reason?: string) => {
  if (!reason) return 'info' as const
  if (reason.includes('偏好')) return 'success' as const
  if (reason.includes('热销')) return 'danger' as const
  return 'warning' as const
}

const coverSrc = (item: GuessItem) =>
  item.imageUrl || `https://picsum.photos/seed/guess-${item.productId}/420/240`
</script>

<template>
  <section class="guess-wrap" v-loading="loading">
    <div class="guess-head">
      <div class="guess-title-row">
        <span class="emoji" aria-hidden="true">💖</span>
        <h2 class="guess-title">猜你喜欢</h2>
        <span class="guess-sub">根据您的浏览与订单，智能挑选适合您的线路</span>
      </div>
      <div class="guess-accent" />
    </div>

    <el-empty v-if="!loading && (!items || items.length === 0)" description="暂无推荐，先去逛逛产品吧" />

    <el-row v-else :gutter="16" class="guess-row">
      <el-col
        v-for="item in items"
        :key="item.productId"
        :xs="24"
        :sm="12"
        :md="8"
        :lg="6"
      >
        <el-card class="guess-card" shadow="hover" :body-style="{ padding: '0' }">
          <div class="cover-wrap">
            <img class="cover" :src="coverSrc(item)" :alt="item.productName || '旅游产品'" />
            <el-tag
              v-if="item.recommendReason"
              class="reason-tag"
              :type="tagType(item.recommendReason)"
              size="small"
              effect="dark"
            >
              {{ item.recommendReason }}
            </el-tag>
          </div>
          <div class="card-inner">
            <div class="name-row">
              <div class="name">{{ item.productName || '精选产品' }}</div>
              <ProductFavoriteButton :product-id="item.productId" />
            </div>
            <div v-if="splitProductTags(item.tags).length" class="tags-row">
              <el-tag
                v-for="t in splitProductTags(item.tags)"
                :key="t"
                size="small"
                type="info"
                class="tag-chip"
              >
                {{ t }}
              </el-tag>
            </div>
            <div class="meta">
              <span class="price">¥ {{ item.price ?? 0 }}</span>
              <span v-if="item.category" class="cat">{{ item.category }}</span>
            </div>
            <p class="desc">{{ item.refundRule || '可灵活安排的旅行产品。' }}</p>
            <el-button type="primary" class="book" round @click="emit('book', item.productId)">
              立即预订
            </el-button>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </section>
</template>

<style scoped>
.guess-wrap {
  background: linear-gradient(180deg, #fff5fb 0%, #ffffff 48%);
  border-radius: 12px;
  border: 1px solid #f9d9ea;
  padding: 20px 20px 24px;
  margin-bottom: 8px;
  box-shadow: 0 8px 28px rgba(236, 72, 153, 0.08);
}

.guess-head {
  margin-bottom: 18px;
}

.guess-title-row {
  display: flex;
  flex-wrap: wrap;
  align-items: baseline;
  gap: 10px 14px;
}

.emoji {
  font-size: 28px;
  line-height: 1;
}

.guess-title {
  margin: 0;
  font-size: 24px;
  font-weight: 700;
  color: #ad1457;
  letter-spacing: 0.02em;
}

.guess-sub {
  font-size: 13px;
  color: #9a6b7d;
  flex: 1 1 100%;
}

.guess-accent {
  height: 4px;
  margin-top: 12px;
  border-radius: 4px;
  background: linear-gradient(90deg, #ec4899, #f472b6 40%, #fda4af 70%, transparent);
  max-width: 320px;
}

.guess-row {
  margin-top: 4px;
}

.guess-card {
  border-radius: 12px;
  overflow: hidden;
  margin-bottom: 16px;
  border-color: #fce7f3;
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.guess-card:hover {
  transform: translateY(-3px);
}

.cover-wrap {
  position: relative;
}

.cover {
  width: 100%;
  height: 132px;
  object-fit: cover;
  display: block;
}

.reason-tag {
  position: absolute;
  left: 10px;
  bottom: 10px;
  max-width: calc(100% - 20px);
  white-space: normal;
  line-height: 1.35;
  border: none;
}

.card-inner {
  padding: 12px 14px 14px;
}

.name-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
}

.name {
  font-size: 15px;
  font-weight: 600;
  color: #1f2937;
  line-height: 1.45;
  flex: 1;
  min-width: 0;
}

.meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 8px;
}

.price {
  font-size: 18px;
  font-weight: 700;
  color: #db2777;
}

.cat {
  font-size: 12px;
  color: #6b7280;
  background: #fdf2f8;
  padding: 2px 8px;
  border-radius: 999px;
}

.desc {
  margin: 10px 0 12px;
  font-size: 12px;
  color: #6b7280;
  line-height: 1.55;
  min-height: 36px;
}

.book {
  width: 100%;
  font-weight: 600;
}

.tags-row {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
  margin-top: 8px;
}

.tag-chip {
  margin: 0;
}
</style>
