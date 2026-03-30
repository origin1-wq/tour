<script setup lang="ts">
import ProductFavoriteButton from './ProductFavoriteButton.vue'
import { splitProductTags } from '../utils/productTags'

export type StripItem = {
  productId: number
  productName?: string
  price?: number
  category?: string
  stock?: number
  refundRule?: string
  imageUrl?: string
  tags?: string
  recommendReason?: string
  recommendScore?: number | null
}

const props = withDefaults(
  defineProps<{
    title: string
    emoji?: string
    items: StripItem[]
    loading?: boolean
  }>(),
  { loading: false, emoji: '' }
)

const emit = defineEmits<{
  book: [productId: number]
}>()

const cover = (item: StripItem) =>
  item.imageUrl || `https://picsum.photos/seed/strip-${item.productId}/420/240`

const reasonTagType = (reason?: string) => {
  if (!reason) return 'info' as const
  if (reason.includes('专属')) return 'success' as const
  if (reason.includes('热门')) return 'danger' as const
  return 'warning' as const
}
</script>

<template>
  <section class="strip" v-loading="loading">
    <div class="strip-head">
      <span v-if="emoji" class="strip-emoji" aria-hidden="true">{{ emoji }}</span>
      <h2 class="strip-title">{{ title }}</h2>
    </div>
    <div class="strip-scroll">
      <div
        v-for="item in items"
        :key="item.productId"
        class="strip-card"
      >
        <div class="cover-box">
          <img class="cover" :src="cover(item)" :alt="item.productName || '产品'" />
          <el-tag
            v-if="item.recommendReason"
            class="reason-pill"
            size="small"
            :type="reasonTagType(item.recommendReason)"
            effect="dark"
          >
            {{ item.recommendReason }}
          </el-tag>
        </div>
        <div class="body">
          <div class="name-row">
            <div class="name">{{ item.productName || '精选线路' }}</div>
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
          <p class="desc">{{ item.refundRule || '灵活出行，详情见预订页。' }}</p>
          <el-button type="primary" size="small" round class="book" @click="emit('book', item.productId)">
            立即预订
          </el-button>
        </div>
      </div>
      <div v-if="!loading && !items.length" class="strip-empty">暂无数据</div>
    </div>
  </section>
</template>

<style scoped>
.strip {
  margin-bottom: 22px;
  background: linear-gradient(180deg, #ffffff 0%, #fafefe 100%);
  border-radius: 16px;
  border: 1px solid rgba(13, 148, 136, 0.1);
  padding: 18px 0 18px 18px;
  box-shadow: 0 8px 30px rgba(15, 23, 42, 0.06);
}

.strip-head {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 14px;
  padding-right: 16px;
}

.strip-emoji {
  font-size: 22px;
  line-height: 1;
}

.strip-title {
  margin: 0;
  font-size: 18px;
  font-weight: 700;
  color: #1e293b;
}

.strip-scroll {
  display: flex;
  gap: 14px;
  overflow-x: auto;
  padding-bottom: 6px;
  scroll-snap-type: x mandatory;
  -webkit-overflow-scrolling: touch;
}

.strip-scroll::-webkit-scrollbar {
  height: 6px;
}
.strip-scroll::-webkit-scrollbar-thumb {
  background: #cbd5e1;
  border-radius: 4px;
}

.strip-card {
  flex: 0 0 220px;
  scroll-snap-align: start;
  border: 1px solid rgba(13, 148, 136, 0.12);
  border-radius: 14px;
  overflow: hidden;
  background: linear-gradient(180deg, #ffffff 0%, #f8fafc 100%);
  transition: box-shadow 0.25s ease, transform 0.25s ease, border-color 0.2s ease;
}

.strip-card:hover {
  box-shadow: 0 12px 32px rgba(13, 148, 136, 0.18);
  transform: translateY(-4px);
  border-color: rgba(13, 148, 136, 0.28);
}

.cover-box {
  position: relative;
}

.cover {
  width: 100%;
  height: 124px;
  object-fit: cover;
  display: block;
}

.reason-pill {
  position: absolute;
  left: 8px;
  bottom: 8px;
  max-width: calc(100% - 16px);
  white-space: normal;
  line-height: 1.3;
  border: none;
}

.body {
  padding: 10px 12px 12px;
}

.name-row {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 6px;
}

.name {
  font-size: 14px;
  font-weight: 600;
  color: #0f172a;
  line-height: 1.4;
  flex: 1;
  min-width: 0;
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

.meta {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 8px;
}

.price {
  font-size: 17px;
  font-weight: 800;
  color: #0d9488;
  letter-spacing: -0.02em;
}

.cat {
  font-size: 11px;
  color: #64748b;
  background: #e0e7ff;
  padding: 2px 6px;
  border-radius: 999px;
}

.desc {
  margin: 8px 0 10px;
  font-size: 11px;
  color: #64748b;
  line-height: 1.45;
  min-height: 32px;
}

.book {
  width: 100%;
}

.strip-empty {
  flex: 1;
  min-height: 120px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #94a3b8;
  font-size: 14px;
  padding-right: 16px;
}
</style>
