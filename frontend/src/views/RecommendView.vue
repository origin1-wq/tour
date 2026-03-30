<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Grid, Location, ShoppingBag, Tickets, TrendCharts } from '@element-plus/icons-vue'
import { recommendationApi } from '../api/recommendation'
import { productApi } from '../api/product'
import ProductCard, { type ProductCardModel } from '../components/ProductCard.vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const authStore = useAuthStore()

const loading = ref(false)
const personalized = ref<any[]>([])
const trending = ref<any[]>([])
const searchPool = ref<any[]>([])

const isUser = computed(() => authStore.user?.roleType === 'USER')

const userCity = computed(() => (authStore.user as { city?: string | null } | null)?.city?.trim() || '')
const userBirthday = computed(() => (authStore.user as { birthday?: string | null } | null)?.birthday)

/** 顶部轮播：高清风景（Unsplash） */
const heroSlides = [
  {
    src: 'https://images.unsplash.com/photo-1506905925346-21bda4d32df4?auto=format&fit=crop&w=1920&q=85',
    title: '山川湖海，触手可及'
  },
  {
    src: 'https://images.unsplash.com/photo-1469474968028-56623f02e42e?auto=format&fit=crop&w=1920&q=85',
    title: '住进风景里'
  },
  {
    src: 'https://images.unsplash.com/photo-1476514525535-07fb3b4ae5f1?auto=format&fit=crop&w=1920&q=85',
    title: '海岛与微风'
  },
  {
    src: 'https://images.unsplash.com/photo-1488646953014-85cb44e25828?auto=format&fit=crop&w=1920&q=85',
    title: '下一程，由你定义'
  }
]

function normalizeItem(raw: any): ProductCardModel {
  return {
    productId: raw.productId,
    productName: raw.productName,
    price: raw.price,
    imageUrl: raw.imageUrl,
    destination: raw.destination,
    destinationCity: raw.destinationCity,
    productTags: raw.productTags,
    tags: raw.tags,
    category: raw.category
  }
}

function userAgeFromBirthday(birthday: string | null | undefined): number | null {
  if (!birthday) return null
  const s = String(birthday).slice(0, 10)
  const [y, m, d] = s.split('-').map(Number)
  if (!y || !m || !d) return null
  const birth = new Date(y, m - 1, d)
  if (Number.isNaN(birth.getTime())) return null
  const today = new Date()
  let age = today.getFullYear() - birth.getFullYear()
  const md = today.getMonth() - birth.getMonth()
  if (md < 0 || (md === 0 && today.getDate() < birth.getDate())) age--
  return age >= 0 ? age : null
}

const userAge = computed(() => userAgeFromBirthday(userBirthday.value))

const cityShort = computed(() => {
  const c = userCity.value
  if (!c) return ''
  return c.replace(/市$/, '').replace(/区$/, '').replace(/县$/, '')
})

/** 区块 B：同城 / 目的地相关 */
const localProducts = computed(() => {
  const pool = searchPool.value
  if (!pool.length) return []
  const city = userCity.value
  if (!city) {
    return pool.slice(0, 8).map(normalizeItem)
  }
  const short = cityShort.value.toLowerCase()
  const full = city.toLowerCase()
  const matched = pool.filter((p) => {
    const dc = (p.destinationCity || '').toLowerCase()
    const d = (p.destination || '').toLowerCase()
    return (
      dc.includes(full) ||
      dc.includes(short) ||
      d.includes(full) ||
      d.includes(short)
    )
  })
  const list = matched.length ? matched : pool.filter((p) => dContainsNearby(p, short, full))
  return (list.length ? list : pool.slice(0, 8)).slice(0, 8).map(normalizeItem)
})

function dContainsNearby(p: any, short: string, full: string): boolean {
  const d = `${p.destinationCity || ''} ${p.destination || ''}`.toLowerCase()
  const nearby = ['周边', '近郊', '省内', '大湾区', '长三角']
  return nearby.some((k) => d.includes(k)) && (d.includes(short) || d.includes(full))
}

const localSectionTitle = computed(() => {
  if (userCity.value && cityShort.value) {
    return `${cityShort.value}出发的周末好去处`
  }
  return '同城及周边游'
})

const localSectionSub = computed(() => {
  if (isUser.value && !userCity.value) {
    return '完善个人资料中的常驻城市，即可解锁从您所在城市出发的线路推荐。'
  }
  if (userCity.value) {
    return `基于您的常驻城市「${userCity.value}」匹配目的地与周边主题线路。`
  }
  return '登录并设置城市后，可看到更贴心的出发地推荐。'
})

/** 区块 C：年龄段 */
function matchesTargetAgeGroup(age: number | null, target?: string | null): boolean {
  const t = (target || '').trim()
  if (!t || /全年龄|不限|通用|全家/.test(t)) return true
  if (age == null) {
    return /全年龄|不限|通用|全家/.test(t) || !t
  }
  if (/亲子|儿童|宝贝/.test(t)) return age <= 18
  const m = t.match(/(\d+)\s*[-–~～]\s*(\d+)/)
  if (m) {
    const a = +m[1]
    const b = +m[2]
    return age >= a && age <= b
  }
  return true
}

const peerProducts = computed(() => {
  const pool = searchPool.value
  if (!pool.length) return []
  const age = userAge.value
  let filtered = pool.filter((p) => matchesTargetAgeGroup(age, p.targetAgeGroup))
  if (!filtered.length) {
    filtered = pool.filter((p) => !p.targetAgeGroup?.trim() || /全年龄/.test(p.targetAgeGroup))
  }
  if (!filtered.length) filtered = pool
  return filtered.slice(0, 8).map(normalizeItem)
})

const peerSectionTitle = computed(() => {
  const age = userAge.value
  if (age == null) {
    return '各年龄段人气精选'
  }
  if (age <= 17) return `${age} 岁 · 同龄段都在玩`
  if (age <= 25) return `18-25 岁 · 同龄人都在玩`
  if (age <= 40) return `26-40 岁 · 同龄人都在玩`
  if (age <= 55) return `41-55 岁 · 同龄人都在玩`
  return `成熟旅者 · 精选慢游`
})

const peerSectionSub = computed(() => {
  if (isUser.value && userAge.value == null) {
    return '在个人资料中填写生日后，可按年龄段为您筛选更合适的产品。'
  }
  if (userAge.value != null) {
    return `结合产品「适合年龄段」与您当前约 ${userAge.value} 周岁进行匹配。`
  }
  return '按产品标注的适合年龄段，为您聚合人气线路。'
})

const personalizedCards = computed(() => personalized.value.map(normalizeItem))
const trendingCards = computed(() => trending.value.map(normalizeItem))

const bookProduct = (productId: number) => {
  router.push(`/order/create/${productId}`)
}

const load = async () => {
  loading.value = true
  try {
    const [perRes, trRes, poolRes] = await Promise.all([
      recommendationApi.personalized(),
      recommendationApi.trending(),
      productApi.search({ sortBy: 'newest' }).catch(() => ({ data: [] }))
    ])
    personalized.value = Array.isArray(perRes.data) ? perRes.data : []
    trending.value = Array.isArray(trRes.data) ? trRes.data : []
    searchPool.value = Array.isArray(poolRes.data) ? poolRes.data : []
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '推荐加载失败')
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  if (!authStore.user && localStorage.getItem('token')) {
    await authStore.fetchMe().catch(() => {})
  }
  await load()
})
</script>

<template>
  <div class="recommend-page">
    <!-- Hero 大图轮播 -->
    <div class="hero-wrap">
      <el-carousel
        class="hero-carousel"
        height="min(42vw, 420px)"
        indicator-position="outside"
        :interval="5500"
        arrow="hover"
        motion-blur
      >
        <el-carousel-item v-for="(slide, i) in heroSlides" :key="i">
          <div class="hero-slide" :style="{ backgroundImage: `url(${slide.src})` }">
            <div class="hero-slide-overlay" />
            <div class="hero-slide-caption">
              <p class="hero-kicker">智能旅程 · 因你不同</p>
              <h1 class="hero-title">{{ slide.title }}</h1>
              <p class="hero-desc">根据画像、城市与热度，为你组合专属推荐。</p>
              <div class="hero-actions">
                <el-button type="primary" size="large" class="hero-btn-primary" @click="router.push('/products')">
                  <el-icon class="btn-ico"><Grid /></el-icon>
                  产品大厅
                </el-button>
                <el-button v-if="isUser" size="large" class="hero-btn-ghost" @click="router.push('/profile')">
                  <el-icon class="btn-ico"><Location /></el-icon>
                  完善旅行名片
                </el-button>
                <el-button v-if="isUser" size="large" class="hero-btn-ghost" @click="router.push('/orders')">
                  <el-icon class="btn-ico"><Tickets /></el-icon>
                  我的订单
                </el-button>
                <el-button v-if="isUser" size="large" class="hero-btn-ghost" @click="router.push('/favorites')">
                  <el-icon class="btn-ico"><ShoppingBag /></el-icon>
                  我的收藏
                </el-button>
              </div>
            </div>
          </div>
        </el-carousel-item>
      </el-carousel>
    </div>

    <div class="page-inner" v-loading="loading">
      <!-- A 猜你喜欢 -->
      <section class="block block-a">
        <header class="block-head">
          <div class="block-title-row">
            <span class="block-emoji" aria-hidden="true">📍</span>
            <h2 class="block-title">猜你喜欢</h2>
            <span class="block-tag">综合推荐</span>
          </div>
          <p class="block-sub">结合浏览、收藏、订单与偏好标签的多信号推荐，右上角标为平台为您精选。</p>
        </header>
        <div v-if="!loading && !personalizedCards.length" class="block-empty">暂无推荐，先去产品大厅逛逛吧～</div>
        <div v-else class="card-grid">
          <ProductCard
            v-for="p in personalizedCards"
            :key="p.productId"
            :product="p"
            show-curated-badge
            @book="bookProduct"
          />
        </div>
      </section>

      <!-- B 同城及周边 -->
      <section class="block block-b">
        <header class="block-head">
          <div class="block-title-row">
            <span class="block-emoji" aria-hidden="true">🚗</span>
            <h2 class="block-title">{{ localSectionTitle }}</h2>
          </div>
          <p class="block-sub">{{ localSectionSub }}</p>
        </header>
        <div v-if="!loading && !localProducts.length" class="block-empty">暂无可展示线路</div>
        <div v-else class="card-grid">
          <ProductCard v-for="p in localProducts" :key="'l-' + p.productId" :product="p" @book="bookProduct" />
        </div>
      </section>

      <!-- C 同龄人 -->
      <section class="block block-c">
        <header class="block-head">
          <div class="block-title-row">
            <span class="block-emoji" aria-hidden="true">🎯</span>
            <h2 class="block-title">{{ peerSectionTitle }}</h2>
          </div>
          <p class="block-sub">{{ peerSectionSub }}</p>
        </header>
        <div v-if="!loading && !peerProducts.length" class="block-empty">暂无可展示线路</div>
        <div v-else class="card-grid">
          <ProductCard v-for="p in peerProducts" :key="'p-' + p.productId" :product="p" @book="bookProduct" />
        </div>
      </section>

      <!-- D 全网热门 -->
      <section class="block block-d">
        <header class="block-head">
          <div class="block-title-row">
            <span class="block-emoji" aria-hidden="true">🔥</span>
            <h2 class="block-title">全网热门趋势</h2>
            <span class="block-tag block-tag--hot">
              <el-icon class="trend-ico"><TrendCharts /></el-icon>
              高销量
            </span>
          </div>
          <p class="block-sub">全站销量与热度排序，快速跟上大家都在买的目的地。</p>
        </header>
        <div v-if="!loading && !trendingCards.length" class="block-empty">暂无热门数据</div>
        <div v-else class="card-grid">
          <ProductCard v-for="p in trendingCards" :key="'t-' + p.productId" :product="p" @book="bookProduct" />
        </div>
      </section>
    </div>
  </div>
</template>

<style scoped>
.recommend-page {
  width: 100%;
  max-width: 1280px;
  margin: 0 auto;
  padding-bottom: 48px;
}

/* —— Hero 轮播 —— */
.hero-wrap {
  margin-bottom: 28px;
  border-radius: 20px;
  overflow: hidden;
  box-shadow:
    0 24px 60px rgba(15, 23, 42, 0.12),
    0 0 0 1px rgba(255, 255, 255, 0.08) inset;
}

.hero-carousel {
  border-radius: 20px;
  overflow: hidden;
}

.hero-carousel :deep(.el-carousel__container) {
  border-radius: 20px;
}

.hero-carousel :deep(.el-carousel__indicators--outside) {
  margin-top: 12px;
}

.hero-carousel :deep(.el-carousel__indicator button) {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #cbd5e1;
}

.hero-carousel :deep(.el-carousel__indicator.is-active button) {
  width: 22px;
  border-radius: 4px;
  background: linear-gradient(90deg, #0d9488, #0891b2);
}

.hero-slide {
  height: 100%;
  min-height: 280px;
  background-size: cover;
  background-position: center;
  position: relative;
  display: flex;
  align-items: flex-end;
}

.hero-slide-overlay {
  position: absolute;
  inset: 0;
  background: linear-gradient(105deg, rgba(15, 23, 42, 0.75) 0%, rgba(15, 23, 42, 0.35) 45%, transparent 100%);
  pointer-events: none;
}

.hero-slide-caption {
  position: relative;
  z-index: 1;
  padding: 28px 36px 36px;
  max-width: 640px;
}

.hero-kicker {
  margin: 0 0 8px;
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.2em;
  color: rgba(204, 251, 241, 0.95);
  text-transform: uppercase;
}

.hero-title {
  margin: 0 0 10px;
  font-size: clamp(26px, 4vw, 36px);
  font-weight: 800;
  color: #fff;
  line-height: 1.15;
  letter-spacing: -0.03em;
  text-shadow: 0 4px 24px rgba(0, 0, 0, 0.35);
}

.hero-desc {
  margin: 0 0 20px;
  font-size: 14px;
  line-height: 1.65;
  color: rgba(248, 250, 252, 0.9);
  max-width: 480px;
}

.hero-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.hero-btn-primary {
  font-weight: 700;
  border: none;
  background: linear-gradient(135deg, #f0fdfa 0%, #ffffff 100%) !important;
  color: #0f766e !important;
  box-shadow: 0 8px 28px rgba(0, 0, 0, 0.2);
}

.hero-btn-primary:hover {
  filter: brightness(1.03);
}

.hero-btn-ghost {
  background: rgba(255, 255, 255, 0.12) !important;
  border: 1px solid rgba(255, 255, 255, 0.35) !important;
  color: #fff !important;
  backdrop-filter: blur(10px);
}

.hero-btn-ghost:hover {
  background: rgba(255, 255, 255, 0.2) !important;
}

.btn-ico {
  margin-right: 6px;
  vertical-align: middle;
}

/* —— 内容区 —— */
.page-inner {
  padding: 0 4px;
}

.block {
  margin-bottom: 40px;
  padding: 26px 24px 28px;
  border-radius: 20px;
  border: 1px solid rgba(15, 23, 42, 0.06);
  background: linear-gradient(180deg, #ffffff 0%, #f8fafc 100%);
  box-shadow: 0 10px 40px rgba(15, 23, 42, 0.04);
}

.block-a {
  background: linear-gradient(165deg, #ffffff 0%, #f0fdfa 55%, #ecfeff 100%);
  border-color: rgba(13, 148, 136, 0.12);
}

.block-b {
  background: linear-gradient(165deg, #ffffff 0%, #fffbeb 40%, #ffffff 100%);
  border-color: rgba(245, 158, 11, 0.15);
}

.block-c {
  background: linear-gradient(165deg, #ffffff 0%, #eff6ff 45%, #ffffff 100%);
  border-color: rgba(59, 130, 246, 0.12);
}

.block-d {
  background: linear-gradient(165deg, #ffffff 0%, #fff1f2 38%, #ffffff 100%);
  border-color: rgba(244, 63, 94, 0.12);
}

.block-head {
  margin-bottom: 20px;
}

.block-title-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px 14px;
  margin-bottom: 8px;
}

.block-emoji {
  font-size: 26px;
  line-height: 1;
}

.block-title {
  margin: 0;
  font-size: 22px;
  font-weight: 800;
  color: #0f172a;
  letter-spacing: -0.02em;
}

.block-tag {
  font-size: 12px;
  font-weight: 600;
  padding: 4px 12px;
  border-radius: 999px;
  background: rgba(13, 148, 136, 0.12);
  color: #0f766e;
  border: 1px solid rgba(13, 148, 136, 0.2);
}

.block-tag--hot {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  background: rgba(244, 63, 94, 0.1);
  color: #be123c;
  border-color: rgba(244, 63, 94, 0.22);
}

.trend-ico {
  font-size: 14px;
}

.block-sub {
  margin: 0;
  font-size: 13px;
  color: #64748b;
  line-height: 1.6;
  max-width: 820px;
}

.card-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 20px;
}

.block-empty {
  text-align: center;
  padding: 36px 16px;
  color: #94a3b8;
  font-size: 14px;
  background: rgba(255, 255, 255, 0.6);
  border-radius: 14px;
  border: 1px dashed #e2e8f0;
}

@media (max-width: 768px) {
  .hero-slide-caption {
    padding: 20px 18px 28px;
  }

  .hero-actions {
    flex-direction: column;
    align-items: stretch;
  }

  .hero-actions .el-button {
    width: 100%;
    margin: 0;
  }

  .block {
    padding: 18px 14px 20px;
  }

  .card-grid {
    grid-template-columns: 1fr;
  }
}
</style>
