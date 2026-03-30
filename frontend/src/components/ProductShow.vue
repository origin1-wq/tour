<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import ProductFavoriteButton from './ProductFavoriteButton.vue'
import { recommendationApi } from '../api'
import { splitProductTags } from '../utils/productTags'
import { firstProductImage } from '../utils/productImages'

type ProductItem = {
  productId: number
  productName?: string
  price?: number
  category?: string
  stock?: number
  refundRule?: string
  image?: string
  imageUrl?: string
  imageUrls?: string
  tags?: string
  recommendReason?: string
  /** 后端聚合：1–5 分均值 */
  averageRating?: number | null
  reviewCount?: number | null
}

const props = withDefaults(
  defineProps<{
    /** 为空则不渲染标题（由外层页面自行写大标题） */
    title?: string
    products?: ProductItem[]
    pageSize?: number
    /** 传入时在列表下方展示「看了又看」相似线路 */
    similarForProductId?: number | null
  }>(),
  {
    products: () => [],
    pageSize: 6,
    similarForProductId: null
  }
)

const emit = defineEmits<{
  book: [productId: number]
}>()

const currentPage = ref(1)

const fallbackProducts: ProductItem[] = [
  { productId: 9001, productName: '厦门海岸慢旅行', price: 1999, category: '海岛', stock: 50, refundRule: '出行前3天可退', image: 'https://picsum.photos/seed/tour1/420/240', averageRating: 4.5, reviewCount: 12 },
  { productId: 9002, productName: '桂林山水休闲游', price: 2399, category: '自然', stock: 36, refundRule: '出行前5天可退', image: 'https://picsum.photos/seed/tour2/420/240', averageRating: 4.2, reviewCount: 8 },
  { productId: 9003, productName: '大理古城轻度假', price: 2199, category: '文化', stock: 40, refundRule: '出行前3天可退', image: 'https://picsum.photos/seed/tour3/420/240', averageRating: 4.8, reviewCount: 20 }
]

const sourceProducts = computed(() => (props.products.length ? props.products : fallbackProducts))

const pagedProducts = computed(() => {
  const start = (currentPage.value - 1) * props.pageSize
  const end = start + props.pageSize
  return sourceProducts.value.slice(start, end)
})

watch(
  () => sourceProducts.value.length,
  () => {
    currentPage.value = 1
  }
)

const reasonTagType = (reason: string) => {
  if (reason.includes('偏好')) return 'success' as const
  if (reason.includes('热销')) return 'danger' as const
  return 'warning' as const
}

const similarList = ref<ProductItem[]>([])
const similarLoading = ref(false)

const loadSimilar = async () => {
  const id = props.similarForProductId
  if (id == null || !Number.isFinite(id)) {
    similarList.value = []
    return
  }
  similarLoading.value = true
  try {
    const { data } = await recommendationApi.similar(id)
    similarList.value = Array.isArray(data) ? data : []
  } catch {
    similarList.value = []
  } finally {
    similarLoading.value = false
  }
}

watch(
  () => props.similarForProductId,
  () => {
    void loadSimilar()
  },
  { immediate: true }
)
</script>

<template>
  <section class="product-show">
    <h3 v-if="title" class="title">{{ title }}</h3>
    <div class="card-grid">
      <article v-for="item in pagedProducts" :key="item.productId" class="tour-card">
        <img class="cover" :src="firstProductImage(item)" :alt="item.productName || '旅游产品'" />
        <div class="card-body">
          <div class="name-row">
            <div class="name">{{ item.productName || '产品名称' }}</div>
            <ProductFavoriteButton :product-id="item.productId" />
          </div>
          <el-tag
            v-if="item.recommendReason"
            class="reason-tag"
            size="small"
            :type="reasonTagType(item.recommendReason)"
          >
            {{ item.recommendReason }}
          </el-tag>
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
          <div class="price-row">
            <span class="price">¥ {{ item.price || 0 }}</span>
            <span class="category">{{ item.category || '分类' }}</span>
          </div>
          <div class="rating-row">
            <el-rate
              v-if="(item.reviewCount ?? 0) > 0"
              :model-value="Number(item.averageRating ?? 0)"
              disabled
              show-score
              score-template="{value} 分"
            />
            <span v-else class="no-rating">暂无评分</span>
            <span class="review-count">{{ item.reviewCount ?? 0 }} 人评价</span>
          </div>
          <p class="desc">{{ item.refundRule || '可灵活安排的旅行产品，适合轻松出行。' }}</p>
          <div class="action-buttons">
            <button class="book-btn" @click="$emit('book', item.productId)">立即预订</button>
          </div>
        </div>
      </article>
    </div>
    <el-pagination
      v-model:current-page="currentPage"
      class="pager"
      layout="total, prev, pager, next"
      :page-size="pageSize"
      :total="sourceProducts.length"
    />

    <section
      v-if="similarForProductId != null && similarForProductId > 0"
      class="similar-block"
      v-loading="similarLoading"
    >
      <h4 class="similar-title">猜你喜欢 · 看了该路线的人还看了</h4>
      <div v-if="similarList.length" class="similar-scroll">
        <article v-for="s in similarList" :key="s.productId" class="similar-card">
          <img
            class="similar-cover"
            :src="s.imageUrl || s.image || `https://picsum.photos/seed/sim-${s.productId}/320/180`"
            :alt="s.productName"
          />
          <div class="similar-body">
            <div class="similar-name-row">
              <span class="similar-name">{{ s.productName }}</span>
              <ProductFavoriteButton :product-id="s.productId" />
            </div>
            <div v-if="splitProductTags(s.tags).length" class="tags-row">
              <el-tag
                v-for="t in splitProductTags(s.tags)"
                :key="t"
                size="small"
                type="info"
                class="tag-chip"
              >
                {{ t }}
              </el-tag>
            </div>
            <div class="similar-rating" v-if="(s.reviewCount ?? 0) > 0">
              <el-rate
                :model-value="Number(s.averageRating ?? 0)"
                disabled
                show-score
                size="small"
                score-template="{value}"
              />
              <span class="similar-rc">{{ s.reviewCount }} 人</span>
            </div>
            <div class="similar-meta">
              <span class="similar-price">¥ {{ s.price ?? 0 }}</span>
              <span v-if="s.category" class="similar-cat">{{ s.category }}</span>
            </div>
            <button type="button" class="similar-book" @click="$emit('book', s.productId)">去看看</button>
          </div>
        </article>
      </div>
      <p v-else-if="!similarLoading" class="similar-empty">暂无相似线路</p>
    </section>
  </section>
</template>

<style scoped>
.product-show {
  background: linear-gradient(180deg, #ffffff 0%, #fafefe 100%);
  border-radius: 16px;
  border: 1px solid rgba(13, 148, 136, 0.1);
  padding: 22px;
  box-shadow: 0 4px 24px rgba(15, 23, 42, 0.05);
}

.title {
  margin: 0 0 16px;
  font-size: 22px;
  line-height: 1.35;
  font-weight: 800;
  letter-spacing: -0.02em;
  color: #0f172a;
}

.card-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 16px;
}

.tour-card {
  background: #fff;
  border: 1px solid rgba(13, 148, 136, 0.1);
  border-radius: 14px;
  overflow: hidden;
  transition: all 0.28s ease;
}

.tour-card:hover {
  box-shadow: 0 16px 40px rgba(13, 148, 136, 0.15);
  transform: translateY(-4px);
  border-color: rgba(13, 148, 136, 0.22);
}

.cover {
  width: 100%;
  height: 130px;
  object-fit: cover;
  display: block;
}

.card-body {
  padding: 12px;
}

.reason-tag {
  margin-top: 8px;
  width: fit-content;
  max-width: 100%;
  white-space: normal;
  height: auto;
  line-height: 1.35;
}

.name-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
}

.name {
  font-size: 16px;
  line-height: 1.5;
  font-weight: 600;
  color: #1f3349;
  flex: 1;
  min-width: 0;
}

.rating-row {
  margin-top: 8px;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: #64748b;
}

.no-rating {
  color: #94a3b8;
}

.review-count {
  margin-left: auto;
  color: #64748b;
}

.similar-rating {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 4px;
  flex-wrap: wrap;
}

.similar-rc {
  font-size: 11px;
  color: #64748b;
}

.price-row {
  margin-top: 8px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.price {
  color: #0d9488;
  font-size: 18px;
  font-weight: 800;
  letter-spacing: -0.02em;
}

.category {
  font-size: 12px;
  color: #0f766e;
  background: linear-gradient(135deg, #ccfbf1 0%, #99f6e4 100%);
  border-radius: 999px;
  padding: 4px 10px;
  font-weight: 600;
}

.desc {
  margin: 10px 0 12px;
  color: #5f7388;
  font-size: 13px;
  line-height: 1.7;
}

.action-buttons {
  margin-top: 12px;
}

.book-btn {
  width: 100%;
  border: 0;
  background: linear-gradient(135deg, #14b8a6 0%, #0d9488 45%, #0f766e 100%);
  color: #fff;
  border-radius: 12px;
  padding: 11px 0;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: transform 0.2s ease, box-shadow 0.2s ease;
  box-shadow: 0 6px 16px rgba(13, 148, 136, 0.35);
}

.book-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 10px 24px rgba(13, 148, 136, 0.45);
}

.pager {
  margin-top: 14px;
  justify-content: flex-end;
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

.similar-block {
  margin-top: 22px;
  padding-top: 18px;
  border-top: 1px dashed #dbeafe;
}

.similar-title {
  margin: 0 0 12px;
  font-size: 16px;
  font-weight: 600;
  color: #1e3a5f;
}

.similar-scroll {
  display: flex;
  gap: 12px;
  overflow-x: auto;
  padding-bottom: 4px;
}

.similar-card {
  flex: 0 0 200px;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  overflow: hidden;
  background: #f8fafc;
}

.similar-cover {
  width: 100%;
  height: 100px;
  object-fit: cover;
  display: block;
}

.similar-body {
  padding: 8px 10px 10px;
}

.similar-name-row {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 6px;
}

.similar-name {
  font-size: 13px;
  font-weight: 600;
  color: #0f172a;
  line-height: 1.35;
  flex: 1;
  min-width: 0;
}

.similar-meta {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 6px;
}

.similar-price {
  font-size: 15px;
  font-weight: 700;
  color: #2563eb;
}

.similar-cat {
  font-size: 11px;
  color: #64748b;
}

.similar-book {
  width: 100%;
  margin-top: 8px;
  border: 0;
  background: #0ea5e9;
  color: #fff;
  border-radius: 6px;
  padding: 8px 0;
  font-size: 13px;
  cursor: pointer;
}

.similar-book:hover {
  background: #0284c7;
}

.similar-empty {
  margin: 0;
  color: #94a3b8;
  font-size: 13px;
}
</style>
