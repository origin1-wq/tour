<script setup lang="ts">
import { onMounted, computed, ref, reactive, watch } from 'vue'
import { useAuthStore } from '../stores/auth'
import { ElMessage } from 'element-plus'
import { UserFilled } from '@element-plus/icons-vue'
import { merchantApi, userApi } from '../api'
import { CITY_CASCADER_OPTIONS, findCityCascaderPath } from '../constants/chinaRegions'
import { TRAVEL_PROFILE_TAG_OPTIONS } from '../constants/travelProfileTags'

const authStore = useAuthStore()
const loading = ref(false)
const profileSaving = ref(false)
const merchantLoading = ref(false)
const merchantRows = ref<any[]>([])
const licenseUploading = ref(false)
const dialogVisible = ref(false)
const recentProducts = ref<any[]>([])
const form = reactive({
  username: '',
  email: '',
  avatar: '',
  realName: '',
  gender: '',
  idCard: '',
  companyName: '',
  address: '',
  contactPerson: ''
})

/** 个性化旅游名片（与后端 city / birthday / travelPreferences 对应） */
const travelCityPath = ref<string[]>([])
const travelBirthday = ref<string | null>(null)
const travelPrefValues = ref<string[]>([])

const isProvider = computed(
  () => authStore.user?.roleType === 'PROVIDER' || authStore.user?.roleType === 'MERCHANT'
)

const merchantProfile = computed(() => merchantRows.value[0] ?? null)

const resolveUploadUrl = (path: string) => {
  if (!path) return ''
  if (path.startsWith('http')) return path
  const base = import.meta.env.VITE_API_BASE_URL
    ? String(import.meta.env.VITE_API_BASE_URL).replace(/\/api\/?$/, '')
    : ''
  return `${base}${path.startsWith('/') ? path : '/' + path}`
}

const merchantAuditTag = (status: string | undefined) => {
  const m: Record<string, { type: 'success' | 'warning' | 'danger' | 'info'; text: string }> = {
    PENDING: { type: 'warning', text: '待审核' },
    APPROVED: { type: 'success', text: '已通过' },
    REJECTED: { type: 'danger', text: '已驳回' }
  }
  return m[status || ''] || { type: 'info', text: status || '—' }
}

const loadMerchantProfile = async () => {
  if (!isProvider.value) {
    merchantRows.value = []
    return
  }
  merchantLoading.value = true
  try {
    const { data } = await merchantApi.list()
    merchantRows.value = Array.isArray(data) ? data : []
  } catch {
    merchantRows.value = []
  } finally {
    merchantLoading.value = false
  }
}

const handleLicenseFile = async (uploadFile: any) => {
  const raw = uploadFile.raw as File | undefined
  if (!raw) return
  if (!raw.type.startsWith('image/')) {
    ElMessage.error('请上传图片文件')
    return
  }
  if (raw.size > 5 * 1024 * 1024) {
    ElMessage.error('图片不能超过 5MB')
    return
  }
  licenseUploading.value = true
  try {
    await merchantApi.uploadQualification(raw)
    ElMessage.success('已提交资质，请等待平台审核')
    await loadMerchantProfile()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '上传失败')
  } finally {
    licenseUploading.value = false
  }
}
const isUser = computed(() => authStore.user?.roleType === 'USER')

const avatarError = ref(false)

const handleAvatarError = () => {
  avatarError.value = true
}

const resetAvatarError = () => {
  avatarError.value = false
}

const dialogAvatarError = ref(false)

const handleDialogAvatarError = () => {
  dialogAvatarError.value = true
}

const resetDialogAvatarError = () => {
  dialogAvatarError.value = false
}

/** 根据生日字符串计算周岁 */
const displayAge = computed(() => {
  const s = travelBirthday.value
  if (!s || s.length < 10) return null
  const [y, m, d] = s.split('-').map(Number)
  if (!y || !m || !d) return null
  const birth = new Date(y, m - 1, d)
  if (Number.isNaN(birth.getTime())) return null
  const today = new Date()
  let age = today.getFullYear() - birth.getFullYear()
  const md = today.getMonth() - birth.getMonth()
  if (md < 0 || (md === 0 && today.getDate() < birth.getDate())) age--
  return age >= 0 ? age : null
})

/** 首次完善提示：缺少城市、生日或出行偏好任一项 */
const needsTravelProfileHint = computed(() => {
  if (!isUser.value || !authStore.user) return false
  const u = authStore.user as {
    city?: string | null
    birthday?: string | null
    travelPreferences?: string | null
  }
  const noCity = !u.city?.trim()
  const noBirth = !u.birthday
  const noTravelPref = !u.travelPreferences?.trim()
  return noCity || noBirth || noTravelPref
})

const travelAlertDismissed = ref(sessionStorage.getItem('dismissTravelProfileAlert') === '1')

const dismissTravelAlert = () => {
  travelAlertDismissed.value = true
  sessionStorage.setItem('dismissTravelProfileAlert', '1')
}

function hydrateTravelProfile() {
  const u = authStore.user as
    | {
        city?: string | null
        birthday?: string | null
        travelPreferences?: string | null
      }
    | null
  if (!u) {
    travelCityPath.value = []
    travelBirthday.value = null
    travelPrefValues.value = []
    return
  }
  travelCityPath.value = findCityCascaderPath(u.city) ?? []
  const b = u.birthday
  if (typeof b === 'string' && b.length >= 10) {
    travelBirthday.value = b.slice(0, 10)
  } else if (b) {
    travelBirthday.value = String(b).slice(0, 10)
  } else {
    travelBirthday.value = null
  }
  const tp = u.travelPreferences
  travelPrefValues.value = tp
    ? tp.split(/[,，]/).map((s) => s.trim()).filter(Boolean)
    : []
}

watch(() => authStore.user, hydrateTravelProfile, { deep: true, immediate: true })

const openEditDialog = () => {
  if (!authStore.user) {
    ElMessage.error('请先登录')
    return
  }
  Object.assign(form, {
    username: authStore.user.username || '',
    email: authStore.user.email || '',
    avatar: authStore.user.avatar || '',
    realName: authStore.user.realName || '',
    gender: authStore.user.gender || '',
    idCard: authStore.user.idCard || '',
    companyName: authStore.user.companyName || '',
    address: authStore.user.address || '',
    contactPerson: authStore.user.contactPerson || ''
  })
  dialogAvatarError.value = false
  dialogVisible.value = true
}

const handleFileChange = (file: any) => {
  if (!file.raw) return

  const rawFile = file.raw

  const isImage = rawFile.type.startsWith('image/')
  if (!isImage) {
    ElMessage.error('只能上传图片文件')
    return
  }

  const isLt2M = rawFile.size / 1024 / 1024 < 2
  if (!isLt2M) {
    ElMessage.error('图片大小不能超过 2MB')
    return
  }

  const reader = new FileReader()
  reader.onload = (e) => {
    const base64 = e.target?.result as string
    form.avatar = base64
  }
  reader.readAsDataURL(rawFile)
}

const submit = async () => {
  if (!authStore.user) {
    ElMessage.error('请先登录')
    return
  }

  loading.value = true
  try {
    await authStore.updateProfile({ ...form })
    ElMessage.success('更新成功')
    avatarError.value = false
    dialogVisible.value = false
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '更新失败')
  } finally {
    loading.value = false
  }
}

const saveTravelProfile = async () => {
  if (!authStore.user) {
    ElMessage.error('请先登录')
    return
  }
  const leaf =
    travelCityPath.value.length > 0
      ? travelCityPath.value[travelCityPath.value.length - 1]
      : ''
  profileSaving.value = true
  try {
    await userApi.updateProfile({
      city: leaf || undefined,
      birthday: travelBirthday.value || undefined,
      travelPreferences: travelPrefValues.value.length ? travelPrefValues.value.join(',') : undefined
    })
    await authStore.fetchMe()
    ElMessage.success('个性化旅游名片已保存')
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '保存失败')
  } finally {
    profileSaving.value = false
  }
}

const loadRecentViews = async () => {
  if (authStore.user?.roleType !== 'USER') {
    recentProducts.value = []
    return
  }
  try {
    const { data } = await userApi.recentViews()
    recentProducts.value = Array.isArray(data) ? data : []
  } catch {
    recentProducts.value = []
  }
}

onMounted(async () => {
  if (!authStore.user && localStorage.getItem('token')) {
    await authStore.fetchMe()
  }
  await loadMerchantProfile()
  await loadRecentViews()
})
</script>

<template>
  <div class="profile-page">
    <el-alert
      v-if="isUser && needsTravelProfileHint && !travelAlertDismissed"
      type="info"
      show-icon
      closable
      class="travel-hint-alert"
      title="完善个性化旅游名片，解锁专属精准推荐！"
      @close="dismissTravelAlert"
    />

    <el-card class="section-card">
      <template #header>
        <div class="card-header">
          <span>个人中心</span>
        </div>
      </template>

      <div class="profile-content">
        <div class="avatar-section">
          <el-avatar
            :size="100"
            :src="authStore.user?.avatar"
            :icon="UserFilled"
            class="user-avatar"
            @error="handleAvatarError"
          >
            <el-icon :size="50"><UserFilled /></el-icon>
          </el-avatar>
          <div class="user-basic-info">
            <div class="username">{{ authStore.user?.username || '未登录' }}</div>
            <div class="role-type">
              <el-tag v-if="authStore.user?.roleType === 'ADMIN'" type="danger">管理员</el-tag>
              <el-tag v-else-if="authStore.user?.roleType === 'MERCHANT'" type="warning">商户</el-tag>
              <el-tag v-else-if="authStore.user?.roleType === 'PROVIDER'" type="warning">服务提供商</el-tag>
              <el-tag v-else type="success">普通用户</el-tag>
            </div>
          </div>
        </div>

        <el-divider />

        <el-descriptions :column="2" border>
          <el-descriptions-item label="用户ID">{{ authStore.user?.userId || '-' }}</el-descriptions-item>
          <el-descriptions-item label="用户名">{{ authStore.user?.username || '-' }}</el-descriptions-item>
          <el-descriptions-item label="手机号">{{ authStore.user?.phone || '-' }}</el-descriptions-item>
          <el-descriptions-item label="邮箱">{{ authStore.user?.email || '-' }}</el-descriptions-item>
          <el-descriptions-item v-if="authStore.user?.roleType === 'USER'" label="常驻城市">
            {{ (authStore.user as { city?: string })?.city || '未设置' }}
          </el-descriptions-item>
          <el-descriptions-item v-if="authStore.user?.roleType === 'USER'" label="生日">
            {{
              (authStore.user as { birthday?: string })?.birthday
                ? String((authStore.user as { birthday?: string }).birthday).slice(0, 10)
                : '未设置'
            }}
          </el-descriptions-item>
          <el-descriptions-item label="真实姓名" v-if="authStore.user?.roleType === 'USER'">{{
            authStore.user?.realName || '-'
          }}</el-descriptions-item>
          <el-descriptions-item label="性别" v-if="authStore.user?.roleType === 'USER'">{{
            authStore.user?.gender || '-'
          }}</el-descriptions-item>
          <el-descriptions-item label="身份证号" v-if="authStore.user?.roleType === 'USER'">{{
            authStore.user?.idCard || '-'
          }}</el-descriptions-item>
          <el-descriptions-item label="公司名称" v-if="isProvider">{{ authStore.user?.companyName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="营业地址" v-if="isProvider">{{ authStore.user?.address || '-' }}</el-descriptions-item>
          <el-descriptions-item label="联系人" v-if="isProvider">{{ authStore.user?.contactPerson || '-' }}</el-descriptions-item>
          <el-descriptions-item v-if="isUser" label="出行偏好" :span="2">
            {{ (authStore.user as { travelPreferences?: string })?.travelPreferences || '未设置' }}
          </el-descriptions-item>
        </el-descriptions>

        <el-button type="primary" style="margin-top: 20px" @click="openEditDialog">修改信息</el-button>
      </div>
    </el-card>

    <el-card v-if="isProvider" class="section-card merchant-license-card" v-loading="merchantLoading" shadow="hover">
      <template #header>
        <div class="merchant-license-header">
          <span class="merchant-license-title">商户资质</span>
          <el-tag
            v-if="merchantProfile"
            :type="merchantAuditTag(merchantProfile.auditStatus).type"
            size="large"
            effect="dark"
            round
          >
            {{ merchantAuditTag(merchantProfile.auditStatus).text }}
          </el-tag>
          <el-tag v-else type="info" size="large" effect="plain">未建档</el-tag>
        </div>
      </template>
      <p class="merchant-license-desc">
        请上传清晰的营业执照照片。提交后状态为「待审核」，通过后方可正常经营；若显示「已驳回」，请在「我的产品」中暂停发布直至重新通过审核。
      </p>
      <div class="license-upload-row">
        <el-upload
          :show-file-list="false"
          accept="image/jpeg,image/png,image/webp,image/gif"
          :disabled="licenseUploading"
          :auto-upload="false"
          :on-change="handleLicenseFile"
        >
          <el-button type="primary" :loading="licenseUploading">上传营业执照</el-button>
        </el-upload>
      </div>
      <div v-if="merchantProfile?.licenseUrl" class="license-preview-block">
        <div class="license-preview-label">当前证照</div>
        <el-image
          :src="resolveUploadUrl(merchantProfile.licenseUrl)"
          fit="contain"
          class="license-preview-img"
          :preview-src-list="[resolveUploadUrl(merchantProfile.licenseUrl)]"
        />
      </div>
    </el-card>

    <el-card v-if="isUser" class="section-card travel-profile-card" shadow="hover">
      <template #header>
        <div class="travel-card-header">
          <span class="travel-card-title">个性化旅游名片</span>
          <span class="travel-card-sub">Travel Profile</span>
        </div>
      </template>

      <el-form label-width="120px" class="travel-form">
        <el-form-item label="常驻城市">
          <el-cascader
            v-model="travelCityPath"
            :options="CITY_CASCADER_OPTIONS"
            :props="{ expandTrigger: 'hover', checkStrictly: false }"
            clearable
            filterable
            placeholder="请选择省 / 市"
            style="width: 100%; max-width: 420px"
          />
        </el-form-item>

        <el-form-item label="生日">
          <div class="birth-row">
            <el-date-picker
              v-model="travelBirthday"
              type="date"
              placeholder="选择生日"
              value-format="YYYY-MM-DD"
              style="width: 260px"
            />
            <span v-if="displayAge != null" class="age-text">当前约 <strong>{{ displayAge }}</strong> 周岁</span>
            <span v-else class="age-placeholder">选择生日后将显示年龄</span>
          </div>
        </el-form-item>

        <el-form-item label="出行偏好">
          <el-checkbox-group v-model="travelPrefValues" class="travel-tag-group">
            <el-checkbox
              v-for="opt in TRAVEL_PROFILE_TAG_OPTIONS"
              :key="opt.value"
              :label="opt.value"
              border
              class="travel-tag-checkbox"
            >
              {{ opt.label }}
            </el-checkbox>
          </el-checkbox-group>
          <p class="travel-hint">多选标签将用于线路推荐；可与目的地、年龄段等共同计算匹配度</p>
        </el-form-item>

        <el-form-item>
          <el-button type="primary" :loading="profileSaving" @click="saveTravelProfile">保存画像</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card v-if="isUser && recentProducts.length" class="section-card" style="margin-top: 16px">
      <template #header>最近浏览</template>
      <el-table :data="recentProducts" size="small" max-height="320">
        <el-table-column prop="productId" label="ID" width="80" />
        <el-table-column prop="productName" label="产品名称" min-width="160" show-overflow-tooltip />
        <el-table-column prop="destination" label="目的地" width="120" show-overflow-tooltip />
        <el-table-column prop="price" label="价格" width="100" />
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" title="编辑个人信息" width="700px">
      <el-form :model="form" label-width="120px">
        <el-form-item label="用户名">
          <el-input v-model="form.username" disabled />
        </el-form-item>

        <el-form-item label="头像">
          <div class="avatar-upload-group">
            <el-upload
              class="avatar-uploader"
              :show-file-list="false"
              :auto-upload="false"
              :on-change="handleFileChange"
              accept="image/*"
            >
              <template #trigger>
                <el-button type="primary">选择图片</el-button>
              </template>
            </el-upload>

            <div v-if="form.avatar" class="avatar-preview">
              <el-avatar :size="80" :src="form.avatar" :icon="UserFilled">
                <el-icon :size="40"><UserFilled /></el-icon>
              </el-avatar>
              <div class="preview-text">预览</div>
            </div>
          </div>
          <div class="form-tip">支持 jpg、png、gif 等格式的图片</div>
        </el-form-item>

        <el-form-item label="邮箱">
          <el-input v-model="form.email" placeholder="请输入邮箱" />
        </el-form-item>

        <el-form-item v-if="authStore.user?.roleType === 'USER'" label="真实姓名">
          <el-input v-model="form.realName" placeholder="请输入真实姓名" />
        </el-form-item>

        <el-form-item v-if="authStore.user?.roleType === 'USER'" label="性别">
          <el-select v-model="form.gender" placeholder="请选择性别">
            <el-option label="男" value="男" />
            <el-option label="女" value="女" />
          </el-select>
        </el-form-item>

        <el-form-item v-if="authStore.user?.roleType === 'USER'" label="身份证号">
          <el-input v-model="form.idCard" placeholder="请输入身份证号" />
        </el-form-item>

        <el-form-item v-if="isProvider" label="公司名称">
          <el-input v-model="form.companyName" placeholder="请输入公司名称" />
        </el-form-item>

        <el-form-item v-if="isProvider" label="营业地址">
          <el-input v-model="form.address" placeholder="请输入营业地址" />
        </el-form-item>

        <el-form-item v-if="isProvider" label="联系人">
          <el-input v-model="form.contactPerson" placeholder="请输入联系人" />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" :loading="loading" @click="submit">确定</el-button>
          <el-button @click="dialogVisible = false">取消</el-button>
        </el-form-item>
      </el-form>
    </el-dialog>
  </div>
</template>

<style scoped>
.profile-page {
  width: 100%;
}

.travel-hint-alert {
  margin-bottom: 16px;
  border-radius: 10px;
}

.section-card {
  margin-top: 16px;
  border-radius: 10px;
  border: 1px solid #e5eefb;
}

.section-card:first-of-type {
  margin-top: 0;
}

.travel-profile-card {
  background: linear-gradient(180deg, #fafcff 0%, #ffffff 48%);
}

.travel-card-header {
  display: flex;
  align-items: baseline;
  gap: 12px;
}

.travel-card-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.travel-card-sub {
  font-size: 12px;
  color: #909399;
  letter-spacing: 0.04em;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.profile-content {
  padding: 20px 0;
}

.avatar-section {
  display: flex;
  align-items: center;
  gap: 20px;
  margin-bottom: 20px;
}

.user-avatar {
  border: 3px solid #e5eefb;
  flex-shrink: 0;
}

.user-basic-info {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.username {
  font-size: 24px;
  font-weight: bold;
  color: #303133;
}

.role-type {
  display: flex;
  align-items: center;
}

.avatar-upload-group {
  display: flex;
  align-items: center;
  gap: 15px;
}

.avatar-uploader {
  flex-shrink: 0;
}

.avatar-preview {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 5px;
}

.preview-text {
  font-size: 12px;
  color: #909399;
}

.form-tip {
  font-size: 12px;
  color: #909399;
  margin-top: 5px;
}

.travel-form {
  padding-top: 4px;
}

.birth-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 16px;
}

.age-text {
  font-size: 14px;
  color: #606266;
}

.age-text strong {
  color: #409eff;
  font-size: 18px;
}

.age-placeholder {
  font-size: 13px;
  color: #c0c4cc;
}

.travel-tag-group {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.travel-tag-checkbox {
  margin: 0 !important;
  border-radius: 8px;
  padding: 8px 12px;
  transition: box-shadow 0.2s;
}

.travel-tag-checkbox:hover {
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.15);
}

.travel-hint {
  margin: 10px 0 0;
  font-size: 12px;
  color: #909399;
  line-height: 1.5;
}

.merchant-license-card {
  background: linear-gradient(180deg, #fffbf5 0%, #ffffff 52%);
}

.merchant-license-header {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
}

.merchant-license-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.merchant-license-desc {
  margin: 0 0 16px;
  font-size: 13px;
  color: #606266;
  line-height: 1.6;
}

.license-upload-row {
  margin-bottom: 16px;
}

.license-preview-block {
  margin-top: 8px;
}

.license-preview-label {
  font-size: 13px;
  color: #909399;
  margin-bottom: 8px;
}

.license-preview-img {
  max-width: 360px;
  max-height: 220px;
  border-radius: 8px;
  border: 1px solid #ebeef5;
  background: #fafafa;
}
</style>
