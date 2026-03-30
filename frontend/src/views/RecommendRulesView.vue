<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { MagicStick, TrendCharts } from '@element-plus/icons-vue'
import { recommendationApi } from '../api'
import { useAuthStore } from '../stores/auth'

const authStore = useAuthStore()
const router = useRouter()

const loading = ref(false)
const saving = ref(false)

const cityWeight = ref(20)
const ageWeight = ref(15)
const preferenceWeight = ref(30)
const behaviorWeight = ref(35)
const version = ref(0)

const weightSum = computed(
  () => cityWeight.value + ageWeight.value + preferenceWeight.value + behaviorWeight.value
)
const sumValid = computed(() => weightSum.value === 100)
const sumHint = computed(() => {
  const d = weightSum.value - 100
  if (d === 0) return '已平衡'
  return d > 0 ? `超出 ${d}，请下调` : `还差 ${-d}，请上调`
})

const loadRules = async () => {
  loading.value = true
  try {
    const { data } = await recommendationApi.getRules()
    cityWeight.value = Number(data.cityWeight ?? 20)
    ageWeight.value = Number(data.ageWeight ?? 15)
    preferenceWeight.value = Number(data.preferenceWeight ?? 30)
    behaviorWeight.value = Number(data.behaviorWeight ?? 35)
    version.value = Number(data.version ?? 0)
  } catch (e: any) {
    if (e?.response?.status === 403) {
      ElMessage.warning('仅管理员可访问')
      await router.replace('/')
      return
    }
    ElMessage.error(e?.response?.data?.message || '加载规则失败')
  } finally {
    loading.value = false
  }
}

const publishRules = async () => {
  if (!sumValid.value) {
    ElMessage.warning('四项权重之和必须等于 100')
    return
  }
  saving.value = true
  try {
    const { data } = await recommendationApi.updateRules({
      cityWeight: cityWeight.value,
      ageWeight: ageWeight.value,
      preferenceWeight: preferenceWeight.value,
      behaviorWeight: behaviorWeight.value
    })
    ElMessage.success(data?.message || '规则已生效')
    const r = data?.rule
    if (r?.version != null) version.value = Number(r.version)
    await loadRules()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '发布失败')
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  const token = localStorage.getItem('token')
  if (token) {
    try {
      await authStore.fetchMe()
    } catch {
      await router.replace('/login')
      return
    }
  }
  if (authStore.user?.roleType !== 'ADMIN') {
    ElMessage.warning('仅管理员可访问推荐引擎配置')
    await router.replace('/')
    return
  }
  await loadRules()
})
</script>

<template>
  <div class="rules-page" v-loading="loading">
    <div class="hero">
      <div class="hero-glow" aria-hidden="true" />
      <div class="hero-inner">
        <div class="hero-icon-wrap">
          <el-icon class="hero-icon" :size="36"><MagicStick /></el-icon>
        </div>
        <div>
          <h1 class="hero-title">推荐引擎配置</h1>
          <p class="hero-sub">
            动态调节城市、年龄、偏好与行为四维权重（合计 100%）。发布后即时写入规则表并刷新推荐缓存。
          </p>
        </div>
        <div class="hero-meta" v-if="version > 0">
          <el-tag type="info" effect="plain" round>当前版本 v{{ version }}</el-tag>
        </div>
      </div>
    </div>

    <el-card class="panel-card" shadow="never">
      <div class="panel-head">
        <el-icon class="panel-head-icon" :size="22"><TrendCharts /></el-icon>
        <span>权重滑块</span>
      </div>

      <div class="sliders">
        <div class="slider-block">
          <div class="slider-label">
            <span class="name city">城市匹配</span>
            <span class="val">{{ cityWeight }}</span>
          </div>
          <el-slider v-model="cityWeight" :min="0" :max="100" :step="1" />
        </div>
        <div class="slider-block">
          <div class="slider-label">
            <span class="name age">年龄段</span>
            <span class="val">{{ ageWeight }}</span>
          </div>
          <el-slider v-model="ageWeight" :min="0" :max="100" :step="1" />
        </div>
        <div class="slider-block">
          <div class="slider-label">
            <span class="name pref">出行偏好</span>
            <span class="val">{{ preferenceWeight }}</span>
          </div>
          <el-slider v-model="preferenceWeight" :min="0" :max="100" :step="1" />
        </div>
        <div class="slider-block">
          <div class="slider-label">
            <span class="name behave">隐式行为</span>
            <span class="val">{{ behaviorWeight }}</span>
          </div>
          <el-slider v-model="behaviorWeight" :min="0" :max="100" :step="1" />
        </div>
      </div>

      <div class="sum-bar" :class="{ ok: sumValid, bad: !sumValid }">
        <div class="sum-main">
          <span class="sum-label">四维合计</span>
          <span class="sum-num">{{ weightSum }}</span>
          <span class="sum-target">/ 100</span>
        </div>
        <p v-if="!sumValid" class="sum-error">必须恰好等于 100 才能发布（{{ sumHint }}）</p>
        <p v-else class="sum-ok">比例平衡，可以发布</p>
      </div>

      <div class="actions">
        <el-button type="primary" size="large" :disabled="!sumValid" :loading="saving" @click="publishRules">
          发布新规则
        </el-button>
        <el-button size="large" @click="loadRules" :disabled="saving">重新加载</el-button>
      </div>
    </el-card>
  </div>
</template>

<style scoped>
.rules-page {
  max-width: 920px;
  margin: 0 auto;
  padding: 20px 16px 40px;
}

.hero {
  position: relative;
  border-radius: 16px;
  padding: 24px 28px;
  margin-bottom: 20px;
  overflow: hidden;
  background: linear-gradient(135deg, #0f172a 0%, #1e3a5f 45%, #312e81 100%);
  color: #e8eef8;
  box-shadow: 0 18px 40px rgba(15, 23, 42, 0.35);
}

.hero-glow {
  position: absolute;
  inset: -40% -20% auto auto;
  width: 60%;
  height: 120%;
  background: radial-gradient(circle at 30% 30%, rgba(56, 189, 248, 0.35), transparent 55%);
  pointer-events: none;
}

.hero-inner {
  position: relative;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 18px;
}

.hero-icon-wrap {
  width: 56px;
  height: 56px;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.08);
  display: flex;
  align-items: center;
  justify-content: center;
  border: 1px solid rgba(255, 255, 255, 0.12);
}

.hero-icon {
  color: #7dd3fc;
}

.hero-title {
  margin: 0;
  font-size: 24px;
  font-weight: 700;
  letter-spacing: 0.02em;
}

.hero-sub {
  margin: 8px 0 0;
  font-size: 13px;
  line-height: 1.65;
  opacity: 0.88;
  max-width: 560px;
}

.hero-meta {
  margin-left: auto;
}

.panel-card {
  border-radius: 14px;
  border: 1px solid #e5e7eb;
  background: linear-gradient(180deg, #fafbff 0%, #ffffff 40%);
}

.panel-head {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 600;
  color: #1f2937;
  margin-bottom: 20px;
}

.panel-head-icon {
  color: #6366f1;
}

.sliders {
  display: flex;
  flex-direction: column;
  gap: 22px;
}

.slider-block {
  padding: 12px 4px 4px;
  border-radius: 10px;
  background: rgba(99, 102, 241, 0.04);
  border: 1px solid rgba(99, 102, 241, 0.12);
}

.slider-label {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  margin-bottom: 8px;
  padding: 0 4px;
}

.slider-label .name {
  font-weight: 600;
  font-size: 14px;
}

.slider-label .name.city {
  color: #0ea5e9;
}
.slider-label .name.age {
  color: #a855f7;
}
.slider-label .name.pref {
  color: #22c55e;
}
.slider-label .name.behave {
  color: #f97316;
}

.slider-label .val {
  font-variant-numeric: tabular-nums;
  font-weight: 700;
  font-size: 18px;
  color: #111827;
}

:deep(.el-slider__runway) {
  height: 10px;
  border-radius: 999px;
}

:deep(.el-slider__bar) {
  border-radius: 999px;
  background: linear-gradient(90deg, #6366f1, #8b5cf6);
}

:deep(.el-slider__button) {
  border: 2px solid #6366f1;
  box-shadow: 0 2px 10px rgba(99, 102, 241, 0.45);
}

.sum-bar {
  margin-top: 28px;
  padding: 16px 18px;
  border-radius: 12px;
  border: 1px dashed #cbd5e1;
  background: #f8fafc;
}

.sum-bar.ok {
  border-color: #86efac;
  background: linear-gradient(135deg, #ecfdf5 0%, #f0fdf4 100%);
}

.sum-bar.bad {
  border-color: #fca5a5;
  background: linear-gradient(135deg, #fef2f2 0%, #fff7ed 100%);
}

.sum-main {
  display: flex;
  align-items: baseline;
  gap: 8px;
}

.sum-label {
  font-size: 14px;
  font-weight: 600;
  color: #334155;
}

.sum-num {
  font-size: 32px;
  font-weight: 800;
  font-variant-numeric: tabular-nums;
  line-height: 1;
}

.sum-bar.ok .sum-num {
  color: #059669;
}

.sum-bar.bad .sum-num {
  color: #dc2626;
}

.sum-target {
  font-size: 18px;
  color: #64748b;
  font-weight: 600;
}

.sum-error {
  margin: 10px 0 0;
  font-size: 13px;
  color: #b91c1c;
  font-weight: 500;
}

.sum-ok {
  margin: 10px 0 0;
  font-size: 13px;
  color: #047857;
  font-weight: 500;
}

.actions {
  margin-top: 22px;
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}
</style>
