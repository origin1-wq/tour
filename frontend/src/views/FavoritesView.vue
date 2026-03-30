<script setup lang="ts">
import { onMounted, ref, computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { favoriteApi } from '../api'
import ProductCard, { type ProductCardModel } from '../components/ProductCard.vue'

type Product = {
  productId: number
  productName: string
  category?: string
  price: number
  stock?: number
  refundRule?: string
  imageUrl?: string
  destination?: string
  destinationCity?: string
  productTags?: string
  tags?: string
  status?: string
}

const router = useRouter()
const loading = ref(false)
const similarLoading = ref(false)
const products = ref<Product[]>([])
const similarProducts = ref<Product[]>([])
const tableRef = ref<{ clearSelection: () => void } | null>(null)
const selectedRows = ref<Product[]>([])

const selectedIds = computed(() => selectedRows.value.map((p) => p.productId))

const hasSelection = computed(() => selectedRows.value.length > 0)

const load = async () => {
  loading.value = true
  try {
    const { data } = await favoriteApi.list()
    products.value = Array.isArray(data) ? data : []
    selectedRows.value = []
    tableRef.value?.clearSelection()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '加载收藏失败')
    products.value = []
  } finally {
    loading.value = false
  }
}

const loadSimilar = async () => {
  similarLoading.value = true
  try {
    const { data } = await favoriteApi.similar()
    similarProducts.value = Array.isArray(data) ? data : []
  } catch {
    similarProducts.value = []
  } finally {
    similarLoading.value = false
  }
}

const onSelectionChange = (rows: Product[]) => {
  selectedRows.value = rows
}

const goBuy = (productId: number) => {
  router.push(`/order/create/${productId}`)
}

const toCardModel = (p: Product): ProductCardModel => ({
  productId: p.productId,
  productName: p.productName,
  price: p.price,
  imageUrl: p.imageUrl,
  destination: p.destination,
  destinationCity: p.destinationCity,
  productTags: p.productTags,
  tags: p.tags,
  category: p.category
})

const removeFavorite = async (row: Product) => {
  try {
    await ElMessageBox.confirm('确定取消收藏该产品？', '提示', {
      type: 'warning',
      confirmButtonText: '确定',
      cancelButtonText: '取消'
    })
    await favoriteApi.toggle(row.productId)
    await load()
    await loadSimilar()
    ElMessage.success('已取消收藏')
  } catch (e: any) {
    if (e !== 'cancel') {
      ElMessage.error(e?.response?.data?.message || '操作失败')
    }
  }
}

const batchRemoveFavorites = async () => {
  if (!selectedIds.value.length) return
  try {
    await ElMessageBox.confirm(
      `确定批量取消收藏选中的 ${selectedIds.value.length} 个产品？`,
      '批量取消收藏',
      { type: 'warning', confirmButtonText: '确定', cancelButtonText: '取消' }
    )
    await favoriteApi.batchDelete(selectedIds.value)
    ElMessage.success('已批量取消收藏')
    await load()
    await loadSimilar()
  } catch (e: any) {
    if (e !== 'cancel') {
      ElMessage.error(e?.response?.data?.message || '操作失败')
    }
  }
}

onMounted(async () => {
  await load()
  await loadSimilar()
})
</script>

<template>
  <div class="favorites-page" v-loading="loading">
    <h2 class="page-title">我的收藏</h2>
    <p class="page-desc">您收藏的旅游产品会展示在这里；支持批量取消收藏，下方根据收藏偏好推荐相似线路。</p>

    <el-card class="toolbar-card" shadow="never">
      <el-button type="danger" plain :disabled="!hasSelection" @click="batchRemoveFavorites">
        批量取消收藏
      </el-button>
      <span v-if="hasSelection" class="sel-hint">已选 {{ selectedIds.length }} 项</span>
    </el-card>

    <el-empty v-if="!loading && !products.length" description="暂无收藏，去产品列表逛逛吧" />

    <el-table
      v-else
      ref="tableRef"
      class="fav-table"
      row-key="productId"
      :data="products"
      border
      size="small"
      @selection-change="onSelectionChange"
    >
      <el-table-column type="selection" width="48" />
      <el-table-column label="缩略图" width="100">
        <template #default="{ row }">
          <img
            class="thumb"
            :src="row.imageUrl || `https://picsum.photos/seed/${row.productId}/120/80`"
            :alt="row.productName"
          />
        </template>
      </el-table-column>
      <el-table-column prop="productName" label="产品名称" min-width="180" show-overflow-tooltip />
      <el-table-column prop="category" label="分类" width="100" />
      <el-table-column prop="destinationCity" label="目的地城市" width="120" show-overflow-tooltip />
      <el-table-column label="价格" width="110">
        <template #default="{ row }">¥{{ Number(row.price).toFixed(2) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="200" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" link size="small" @click="goBuy(row.productId)">去购买</el-button>
          <el-button type="danger" link size="small" @click="removeFavorite(row)">取消收藏</el-button>
        </template>
      </el-table-column>
    </el-table>

    <template v-if="similarProducts.length">
      <el-divider content-position="left">猜你喜欢 / 相似推荐</el-divider>
      <p class="similar-hint">根据您收藏的分类与标签，推荐未收藏的热门相似产品</p>
      <div v-loading="similarLoading" class="similar-grid">
        <ProductCard
          v-for="p in similarProducts"
          :key="p.productId"
          :product="toCardModel(p)"
          @book="goBuy"
        />
      </div>
    </template>
  </div>
</template>

<style scoped>
.favorites-page {
  padding: 20px;
  max-width: 1200px;
  margin: 0 auto;
}

.page-title {
  margin: 0 0 8px;
  font-size: 22px;
  color: #303133;
}

.page-desc {
  margin: 0 0 16px;
  color: #909399;
  font-size: 14px;
  line-height: 1.5;
}

.toolbar-card {
  margin-bottom: 16px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  gap: 12px;
}

.sel-hint {
  font-size: 13px;
  color: #606266;
}

.fav-table {
  border-radius: 10px;
  overflow: hidden;
}

.thumb {
  width: 88px;
  height: 56px;
  object-fit: cover;
  border-radius: 6px;
  display: block;
}

.similar-hint {
  margin: 0 0 14px;
  font-size: 13px;
  color: #909399;
}

.similar-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 18px;
  min-height: 80px;
}
</style>
