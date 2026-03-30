<script setup lang="ts">
import { ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { recommendationApi } from '../api'
import ProductFavoriteButton from './ProductFavoriteButton.vue'
import { splitProductTags } from '../utils/productTags'

const props = defineProps<{
  productId: number
}>()

const router = useRouter()
const list = ref<any[]>([])
const loading = ref(false)

const load = async () => {
  if (!props.productId) {
    list.value = []
    return
  }
  loading.value = true
  try {
    const { data } = await recommendationApi.similar(props.productId)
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
    void load()
  },
  { immediate: true }
)

const go = (id: number) => {
  router.push(`/order/create/${id}`)
}
</script>

<template>
  <section class="rail" v-loading="loading">
    <h4 class="title">猜你喜欢 · 看了该路线的人还看了</h4>
    <div v-if="list.length" class="scroll">
      <article v-for="s in list" :key="s.productId" class="card">
        <img
          class="cover"
          :src="s.imageUrl || `https://picsum.photos/seed/simr-${s.productId}/320/180`"
          :alt="s.productName"
        />
        <div class="body">
          <div class="name-row">
            <span class="name">{{ s.productName }}</span>
            <ProductFavoriteButton :product-id="s.productId" />
          </div>
          <div v-if="splitProductTags(s.tags).length" class="tags">
            <el-tag v-for="t in splitProductTags(s.tags)" :key="t" size="small" type="info">{{ t }}</el-tag>
          </div>
          <div class="meta">
            <span class="price">¥ {{ s.price ?? 0 }}</span>
            <span v-if="s.category" class="cat">{{ s.category }}</span>
          </div>
          <el-button type="primary" size="small" round class="btn" @click="go(s.productId)">去看看</el-button>
        </div>
      </article>
    </div>
    <p v-else-if="!loading" class="empty">暂无相似线路</p>
  </section>
</template>

<style scoped>
.rail {
  margin-top: 20px;
}

.title {
  margin: 0 0 12px;
  font-size: 16px;
  font-weight: 600;
  color: #1e3a5f;
}

.scroll {
  display: flex;
  gap: 12px;
  overflow-x: auto;
  padding-bottom: 4px;
}

.card {
  flex: 0 0 200px;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  overflow: hidden;
  background: #f8fafc;
}

.cover {
  width: 100%;
  height: 100px;
  object-fit: cover;
  display: block;
}

.body {
  padding: 8px 10px 10px;
}

.name-row {
  display: flex;
  justify-content: space-between;
  gap: 6px;
  align-items: flex-start;
}

.name {
  font-size: 13px;
  font-weight: 600;
  color: #0f172a;
  line-height: 1.35;
  flex: 1;
  min-width: 0;
}

.tags {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
  margin-top: 6px;
}

.meta {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 6px;
}

.price {
  font-size: 15px;
  font-weight: 700;
  color: #2563eb;
}

.cat {
  font-size: 11px;
  color: #64748b;
}

.btn {
  width: 100%;
  margin-top: 8px;
}

.empty {
  margin: 0;
  color: #94a3b8;
  font-size: 13px;
}
</style>
