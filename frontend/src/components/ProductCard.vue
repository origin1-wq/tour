<script setup lang="ts">
import { computed } from 'vue'
import ProductFavoriteButton from './ProductFavoriteButton.vue'
import { splitProductTags } from '../utils/productTags'

export type ProductCardModel = {
  productId: number
  productName?: string
  price?: number
  imageUrl?: string
  destination?: string
  destinationCity?: string
  productTags?: string
  tags?: string
  category?: string
}

const props = withDefaults(
  defineProps<{
    product: ProductCardModel
    /** 综合推荐区：图片右上角红色「为您精选」 */
    showCuratedBadge?: boolean
  }>(),
  { showCuratedBadge: false }
)

const emit = defineEmits<{ book: [id: number] }>()

const coverSrc = computed(
  () =>
    props.product.imageUrl ||
    `https://picsum.photos/seed/pc-${props.product.productId}/520/300`
)

const tagList = computed(() => {
  const raw = props.product.productTags?.trim() || props.product.tags
  return splitProductTags(raw)
})

const destLine = computed(() => {
  const c = props.product.destinationCity?.trim()
  const d = props.product.destination?.trim()
  if (c && d && c !== d) return `${c} · ${d}`
  return c || d || '精选目的地'
})
</script>

<template>
  <article class="product-card">
    <div class="card-cover">
      <img class="cover-img" :src="coverSrc" :alt="product.productName || '旅游产品'" loading="lazy" />
      <div class="cover-shade" aria-hidden="true" />
      <el-tag v-if="showCuratedBadge" class="badge-curated" type="danger" effect="dark" size="small">
        为您精选
      </el-tag>
    </div>
    <div class="card-body">
      <div class="title-row">
        <h3 class="title" :title="product.productName">{{ product.productName || '精选线路' }}</h3>
        <ProductFavoriteButton :product-id="product.productId" />
      </div>
      <p class="dest">{{ destLine }}</p>
      <div v-if="tagList.length" class="tags-row">
        <el-tag v-for="t in tagList" :key="t" class="feat-tag" size="small" type="info" effect="plain">
          {{ t }}
        </el-tag>
      </div>
      <div class="footer-row">
        <div class="price">
          <span class="currency">¥</span>
          <span class="amount">{{ product.price ?? 0 }}</span>
          <span class="suffix">起</span>
        </div>
        <el-button type="primary" round size="small" class="book-btn" @click="emit('book', product.productId)">
          立即预订
        </el-button>
      </div>
    </div>
  </article>
</template>

<style scoped>
.product-card {
  display: flex;
  flex-direction: column;
  border-radius: 16px;
  overflow: hidden;
  background: #fff;
  border: 1px solid rgba(15, 23, 42, 0.06);
  box-shadow: 0 4px 24px rgba(15, 23, 42, 0.06);
  transition:
    transform 0.28s ease,
    box-shadow 0.28s ease,
    border-color 0.2s ease;
}

.product-card:hover {
  transform: translateY(-6px);
  box-shadow: 0 18px 48px rgba(14, 116, 144, 0.14);
  border-color: rgba(13, 148, 136, 0.22);
}

.card-cover {
  position: relative;
  aspect-ratio: 16 / 9;
  overflow: hidden;
  background: linear-gradient(135deg, #e0f2fe, #ccfbf1);
}

.cover-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
  transition: transform 0.45s ease;
}

.product-card:hover .cover-img {
  transform: scale(1.05);
}

.cover-shade {
  position: absolute;
  inset: 0;
  background: linear-gradient(180deg, transparent 40%, rgba(15, 23, 42, 0.45) 100%);
  pointer-events: none;
}

.badge-curated {
  position: absolute;
  top: 10px;
  right: 10px;
  z-index: 2;
  font-weight: 700;
  letter-spacing: 0.02em;
  border: none;
  box-shadow: 0 4px 14px rgba(220, 38, 38, 0.45);
}

.card-body {
  padding: 14px 14px 16px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  flex: 1;
}

.title-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
}

.title {
  margin: 0;
  font-size: 15px;
  font-weight: 700;
  color: #0f172a;
  line-height: 1.45;
  flex: 1;
  min-width: 0;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.dest {
  margin: 0;
  font-size: 12px;
  color: #64748b;
  line-height: 1.4;
}

.tags-row {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  min-height: 22px;
}

.feat-tag {
  margin: 0;
  border-radius: 6px;
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
}

.footer-row {
  margin-top: auto;
  padding-top: 4px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.price {
  display: flex;
  align-items: baseline;
  gap: 2px;
  color: #ea580c;
}

.currency {
  font-size: 13px;
  font-weight: 700;
}

.amount {
  font-size: 22px;
  font-weight: 800;
  letter-spacing: -0.03em;
}

.suffix {
  font-size: 12px;
  color: #94a3b8;
  font-weight: 500;
  margin-left: 2px;
}

.book-btn {
  flex-shrink: 0;
  font-weight: 600;
}
</style>
