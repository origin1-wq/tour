<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, reactive, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { productApi } from '../api'
import { useAuthStore } from '../stores/auth'
import ProductShow from '../components/ProductShow.vue'
import ProductReviewsSection from '../components/ProductReviewsSection.vue'
import { useRouter } from 'vue-router'
import { HOT_DESTINATION_CHIPS, PRODUCT_FEATURE_TAGS } from '../constants/productSearchTags'

const router = useRouter()
const authStore = useAuthStore()

/** 产品大厅：选中评价对象后静默上报浏览（停留 ≥3s），无提示 */
let hallViewTimer: ReturnType<typeof setTimeout> | null = null

const cardProducts = ref<any[]>([])
const reviewProductId = ref<number | null>(null)
const searching = ref(false)

const searchParams = reactive({
  keyword: '',
  category: '',
  /** 目的地（匹配后端 destinationCity + destination 列） */
  destinationCity: '',
  /** 特色标签多选，AND 语义 */
  featureTags: [] as string[],
  minPrice: undefined as number | undefined,
  maxPrice: undefined as number | undefined,
  sortBy: 'default' as 'default' | 'price_asc' | 'price_desc' | 'newest'
})

const categoryOptions = [
  { label: '全部', value: '' },
  { label: '海岛', value: '海岛' },
  { label: '文化', value: '文化' },
  { label: '冬季', value: '冬季' },
  { label: '风光', value: '风光' }
]

const buildSearchQuery = () => {
  const p: Record<string, string | number> = { sortBy: searchParams.sortBy }
  const kw = searchParams.keyword.trim()
  if (kw) p.keyword = kw
  if (searchParams.category) p.category = searchParams.category
  if (searchParams.minPrice != null && !Number.isNaN(searchParams.minPrice)) {
    p.minPrice = searchParams.minPrice
  }
  if (searchParams.maxPrice != null && !Number.isNaN(searchParams.maxPrice)) {
    p.maxPrice = searchParams.maxPrice
  }
  const dest = searchParams.destinationCity.trim()
  if (dest) p.destinationCity = dest
  if (searchParams.featureTags.length > 0) {
    p.featureTags = searchParams.featureTags.join(',')
  }
  return p
}

const runSearch = async () => {
  searching.value = true
  try {
    const { data } = await productApi.search(buildSearchQuery())
    const list = Array.isArray(data) ? data : []
    cardProducts.value = list
    const ids = new Set(list.map((x: any) => x.productId))
    if (reviewProductId.value == null || !ids.has(reviewProductId.value)) {
      reviewProductId.value = list.length ? list[0].productId : null
    }
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '搜索失败')
    cardProducts.value = []
    reviewProductId.value = null
  } finally {
    searching.value = false
  }
}

let searchDebounce: ReturnType<typeof setTimeout> | null = null
watch(
  () => ({ ...searchParams }),
  () => {
    if (searchDebounce) clearTimeout(searchDebounce)
    searchDebounce = setTimeout(() => {
      void runSearch()
    }, 320)
  },
  { deep: true }
)

const applyHotCity = (city: string) => {
  searchParams.destinationCity = city
}

const clearAdvancedFilters = () => {
  searchParams.keyword = ''
  searchParams.category = ''
  searchParams.destinationCity = ''
  searchParams.featureTags = []
  searchParams.minPrice = undefined
  searchParams.maxPrice = undefined
  searchParams.sortBy = 'default'
}

const bookProduct = (productId: number) => {
  router.push(`/order/create/${productId}`)
}

const showReviews = computed(() => cardProducts.value.length > 0)

watch(
  () => reviewProductId.value,
  (id) => {
    if (hallViewTimer) {
      clearTimeout(hallViewTimer)
      hallViewTimer = null
    }
    if (id == null || id <= 0 || authStore.user?.roleType !== 'USER') return
    hallViewTimer = setTimeout(() => {
      hallViewTimer = null
      void productApi.recordView(id).catch(() => {})
    }, 3000)
  }
)

onMounted(async () => {
  await runSearch()
})

onUnmounted(() => {
  if (hallViewTimer) clearTimeout(hallViewTimer)
})
</script>

<template>
  <div class="product-page">
    <header class="page-head">
      <div class="page-head-text">
        <h1 class="page-title">产品大厅</h1>
        <p class="page-desc">
          按条件筛选、比价并预订；管理员维护产品请前往侧栏「产品管理」，商户请前往「我的产品」。
        </p>
        <el-button link type="primary" class="back-home" @click="router.push('/')">← 返回首页推荐</el-button>
      </div>
    </header>

    <el-card class="section-card filter-panel" shadow="hover">
      <template #header>
        <div class="filter-card-header">
          <div>
            <span class="filter-panel-title">高级筛选</span>
            <p class="filter-panel-sub">目的地、特色标签、价格区间与排序将实时请求后端动态查询</p>
          </div>
          <el-button text type="primary" @click="clearAdvancedFilters">重置条件</el-button>
        </div>
      </template>

      <div class="filter-grid">
        <div class="filter-item filter-keyword">
          <span class="filter-label">关键词</span>
          <el-input v-model="searchParams.keyword" clearable placeholder="搜索产品名称">
            <template #prefix>
              <span class="search-ico" aria-hidden="true">🔍</span>
            </template>
          </el-input>
        </div>

        <div class="filter-item">
          <span class="filter-label">目的地</span>
          <el-input
            v-model="searchParams.destinationCity"
            clearable
            placeholder="城市 / 区域，如：三亚、广州市"
          >
            <template #prefix>
              <span class="dest-ico" aria-hidden="true">📍</span>
            </template>
          </el-input>
          <div class="hot-chips" aria-label="热门目的地">
            <span class="hot-chips-label">快捷：</span>
            <el-button
              v-for="c in HOT_DESTINATION_CHIPS"
              :key="c"
              size="small"
              round
              class="hot-chip"
              @click="applyHotCity(c)"
            >
              {{ c }}
            </el-button>
          </div>
        </div>

        <div class="filter-item">
          <span class="filter-label">分类</span>
          <el-radio-group v-model="searchParams.category" class="cat-radios">
            <el-radio-button v-for="c in categoryOptions" :key="c.label" :label="c.value">
              {{ c.label }}
            </el-radio-button>
          </el-radio-group>
        </div>

        <div class="filter-item filter-tags-block">
          <span class="filter-label">特色标签（多选，同时满足所选标签）</span>
          <el-checkbox-group v-model="searchParams.featureTags" class="feature-tag-group">
            <el-checkbox
              v-for="t in PRODUCT_FEATURE_TAGS"
              :key="t"
              :label="t"
              border
              class="feature-tag-item"
            >
              {{ t }}
            </el-checkbox>
          </el-checkbox-group>
        </div>

        <div class="filter-item">
          <span class="filter-label">价格区间（元）</span>
          <div class="price-range">
            <el-input-number
              v-model="searchParams.minPrice"
              :min="0"
              :precision="0"
              controls-position="right"
              placeholder="最低"
            />
            <span class="price-sep">—</span>
            <el-input-number
              v-model="searchParams.maxPrice"
              :min="0"
              :precision="0"
              controls-position="right"
              placeholder="最高"
            />
          </div>
        </div>

        <div class="filter-item filter-sort">
          <span class="filter-label">排序</span>
          <el-button-group class="sort-btns">
            <el-button
              :type="searchParams.sortBy === 'default' ? 'primary' : 'default'"
              @click="searchParams.sortBy = 'default'"
            >
              综合排序
            </el-button>
            <el-button
              :type="searchParams.sortBy === 'price_asc' ? 'primary' : 'default'"
              @click="searchParams.sortBy = 'price_asc'"
            >
              价格 ↑
            </el-button>
            <el-button
              :type="searchParams.sortBy === 'price_desc' ? 'primary' : 'default'"
              @click="searchParams.sortBy = 'price_desc'"
            >
              价格 ↓
            </el-button>
            <el-button
              :type="searchParams.sortBy === 'newest' ? 'primary' : 'default'"
              @click="searchParams.sortBy = 'newest'"
            >
              最新
            </el-button>
          </el-button-group>
        </div>
      </div>
    </el-card>

    <div class="cards-wrap" v-loading="searching">
      <ProductShow
        v-if="cardProducts.length"
        title="筛选结果"
        :products="cardProducts"
        :page-size="8"
        :similar-for-product-id="reviewProductId"
        @book="bookProduct"
      />
      <el-empty
        v-else-if="!searching"
        description="没有找到符合条件的旅游产品，可尝试调整筛选条件"
        class="search-empty"
      />
    </div>

    <el-card v-if="showReviews" class="section-card section-gap reviews-card">
      <template #header>
        <div class="reviews-header">
          <span class="reviews-title">用户评价</span>
          <el-select
            v-model="reviewProductId"
            placeholder="选择产品"
            style="width: min(100%, 320px)"
            filterable
          >
            <el-option
              v-for="p in cardProducts"
              :key="p.productId"
              :label="`${p.productName}（#${p.productId}）`"
              :value="p.productId"
            />
          </el-select>
        </div>
      </template>
      <ProductReviewsSection :product-id="reviewProductId" />
    </el-card>
  </div>
</template>

<style scoped>
.product-page {
  width: 100%;
  max-width: 1200px;
  margin: 0 auto;
}

.page-head {
  margin-bottom: 16px;
  padding: 4px 0 12px;
}

.page-head-text {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.page-title {
  margin: 0;
  font-size: 22px;
  font-weight: 800;
  color: #0f172a;
  letter-spacing: -0.02em;
}

.page-desc {
  margin: 0;
  font-size: 13px;
  color: #64748b;
  line-height: 1.55;
}

.back-home {
  align-self: flex-start;
  padding: 0;
  font-size: 13px;
}

.section-card {
  border-radius: 10px;
  border: 1px solid #e5eefb;
}

.section-gap {
  margin-top: 16px;
}

.reviews-card {
  margin-top: 8px;
}

.filter-panel {
  margin-bottom: 16px;
  border: none !important;
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.95) 0%, rgba(240, 253, 250, 0.5) 100%) !important;
  box-shadow: 0 8px 32px rgba(15, 23, 42, 0.06) !important;
}

.filter-card-header {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.filter-panel-title {
  font-weight: 800;
  font-size: 16px;
  letter-spacing: -0.02em;
  background: linear-gradient(90deg, #0f766e, #0ea5e9);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}

.filter-panel-sub {
  margin: 4px 0 0;
  font-size: 12px;
  color: #909399;
  line-height: 1.4;
}

.filter-grid {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.filter-item {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.filter-label {
  font-size: 13px;
  color: #606266;
  font-weight: 500;
}

.search-ico,
.dest-ico {
  margin-right: 4px;
  font-size: 14px;
}

.hot-chips {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  margin-top: 4px;
}

.hot-chips-label {
  font-size: 12px;
  color: #909399;
}

.hot-chip {
  cursor: pointer;
  font-size: 12px;
}

.cat-radios {
  flex-wrap: wrap;
}

.filter-tags-block {
  padding-top: 4px;
}

.feature-tag-group {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.feature-tag-item {
  margin: 0 !important;
  border-radius: 8px;
}

.price-range {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.price-sep {
  color: #909399;
}

.sort-btns {
  flex-wrap: wrap;
}

.cards-wrap {
  min-height: 120px;
}

.search-empty {
  padding: 48px 24px;
  background: linear-gradient(180deg, #ffffff 0%, #f8fafc 100%);
  border-radius: 16px;
  border: 1px dashed rgba(13, 148, 136, 0.25);
}

.reviews-header {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.reviews-title {
  font-weight: 600;
  color: #303133;
}
</style>
