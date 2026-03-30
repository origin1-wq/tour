<script setup lang="ts">
import { ref, reactive, computed, onMounted, onBeforeUnmount, shallowRef } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { IDomEditor } from '@wangeditor/editor'
import type { UploadUserFile, UploadRequestOptions } from 'element-plus'
import '@wangeditor/editor/dist/css/style.css'
import { Editor, Toolbar } from '@wangeditor/editor-for-vue'
import { merchantApi, productApi } from '../api'
import { Plus } from '@element-plus/icons-vue'
import { parseProductImageUrls } from '../utils/productImages'
import { useAuthStore } from '../stores/auth'

type Product = {
  productId: number
  productName: string
  category: string
  destination?: string
  tags?: string
  price: number
  stock: number
  refundRule: string
  status: 'PENDING' | 'ON_SHELF' | 'OFF_SHELF'
  imageUrl?: string
  imageUrls?: string
  richDescription?: string
}

const authStore = useAuthStore()
/** 商户/服务商仅使用本页维护产品；上架状态由管理员审核，不在此随意修改 */
const isTenantMerchant = computed(
  () => authStore.user?.roleType === 'PROVIDER' || authStore.user?.roleType === 'MERCHANT'
)

const STOCK_WARN_THRESHOLD = 5

const loading = ref(false)
const products = ref<Product[]>([])
const stockWarnCount = ref(0)
const stockWarnThreshold = ref(STOCK_WARN_THRESHOLD)
const merchantAuditStatus = ref<string | null>(null)

const canPublishProduct = computed(() => merchantAuditStatus.value !== 'REJECTED')
const dialogVisible = ref(false)
const dialogTitle = ref('新增产品')
const dialogKey = ref(0)

const productForm = reactive({
  productId: 0,
  productName: '',
  category: '',
  destination: '',
  tags: '',
  price: 0,
  stock: 0,
  refundRule: '',
  status: 'PENDING' as 'PENDING' | 'ON_SHELF' | 'OFF_SHELF',
  imageUrl: '',
  imageUrls: '',
  richDescription: ''
})

const uploadFileList = ref<UploadUserFile[]>([])
const currentImageUrls = ref<string[]>([])

const editorRef = shallowRef<IDomEditor>()
const toolbarConfig = {}
const editorConfig = {
  placeholder: '编写详细行程：第一天、第二天……支持加粗、配色与插图。',
  MENU_CONF: {}
}

const handleEditorCreated = (editor: IDomEditor) => {
  editorRef.value = editor
}

onBeforeUnmount(() => {
  const ed = editorRef.value
  if (ed) {
    ed.destroy()
    editorRef.value = undefined
  }
})

const syncImageUrlsField = () => {
  productForm.imageUrls = currentImageUrls.value.length ? JSON.stringify(currentImageUrls.value) : ''
}

const handleUpload = (options: UploadRequestOptions) => {
  if (currentImageUrls.value.length >= 5) {
    ElMessage.warning('最多上传 5 张轮播图')
    return Promise.reject(new Error('limit'))
  }
  return new Promise<void>((resolve, reject) => {
    const raw = options.file as File
    const reader = new FileReader()
    reader.onload = () => {
      const dataUrl = reader.result as string
      currentImageUrls.value.push(dataUrl)
      syncImageUrlsField()
      uploadFileList.value.push({
        name: raw.name || `图片${uploadFileList.value.length + 1}`,
        url: dataUrl,
        uid: (options.file as { uid?: number }).uid ?? Date.now() + Math.random()
      })
      resolve()
    }
    reader.onerror = () => reject(new Error('read'))
    reader.readAsDataURL(raw)
  })
}

const handleRemove = (file: UploadUserFile) => {
  const idx = uploadFileList.value.findIndex((f) => f.uid === file.uid)
  if (idx >= 0) {
    uploadFileList.value.splice(idx, 1)
    currentImageUrls.value.splice(idx, 1)
    syncImageUrlsField()
  }
}

const handleExceed = () => {
  ElMessage.warning('最多上传 5 张图片')
}

const loadMerchantGate = async () => {
  if (!isTenantMerchant.value) {
    merchantAuditStatus.value = null
    return
  }
  try {
    const { data } = await merchantApi.list()
    const rows = Array.isArray(data) ? data : []
    merchantAuditStatus.value = rows[0]?.auditStatus ?? null
  } catch {
    merchantAuditStatus.value = null
  }
}

const loadProducts = async () => {
  loading.value = true
  try {
    const { data } = await productApi.merchantList()
    products.value = Array.isArray(data?.products) ? data.products : []
    stockWarnCount.value = Number(data?.stockWarnCount ?? 0)
    if (data?.stockWarnThreshold != null) {
      stockWarnThreshold.value = Number(data.stockWarnThreshold)
    }
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '加载产品列表失败')
  } finally {
    loading.value = false
  }
}

const resetDialogForm = () => {
  currentImageUrls.value = []
  uploadFileList.value = []
  Object.assign(productForm, {
    productId: 0,
    productName: '',
    category: '',
    destination: '',
    tags: '',
    price: 0,
    stock: 0,
    refundRule: '',
    status: 'PENDING',
    imageUrl: '',
    imageUrls: '',
    richDescription: ''
  })
}

const openCreateDialog = () => {
  if (!canPublishProduct.value) {
    ElMessage.warning('资质审核未通过，暂不可发布新产品')
    return
  }
  dialogTitle.value = '新增产品'
  dialogKey.value += 1
  resetDialogForm()
  dialogVisible.value = true
}

const openEditDialog = (product: Product) => {
  dialogTitle.value = '编辑产品'
  dialogKey.value += 1
  const urls = parseProductImageUrls(product.imageUrls || '')
  currentImageUrls.value = [...urls]
  uploadFileList.value = urls.map((url, i) => ({
    name: `图片${i + 1}`,
    url,
    uid: Date.now() + i
  }))
  Object.assign(productForm, {
    ...product,
    tags: product.tags ?? '',
    imageUrls: product.imageUrls ?? '',
    richDescription: product.richDescription ?? ''
  })
  dialogVisible.value = true
}

const submitProduct = async () => {
  if (!productForm.productName || !productForm.category) {
    ElMessage.warning('请填写完整的产品信息')
    return
  }

  syncImageUrlsField()

  loading.value = true
  try {
    if (productForm.productId === 0) {
      await productApi.create(productForm)
      ElMessage.success('产品创建成功，等待管理员审核')
    } else {
      await productApi.update(productForm.productId, productForm)
      ElMessage.success('产品更新成功')
    }
    dialogVisible.value = false
    await loadProducts()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '操作失败')
  } finally {
    loading.value = false
  }
}

const deleteProduct = async (productId: number) => {
  try {
    await ElMessageBox.confirm('确定要删除这个产品吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })

    loading.value = true
    await productApi.remove(productId)
    ElMessage.success('删除成功')
    await loadProducts()
  } catch (e: any) {
    if (e !== 'cancel') {
      ElMessage.error(e?.response?.data?.message || '删除失败')
    }
  } finally {
    loading.value = false
  }
}

const getStatusTag = (status: string) => {
  const statusMap: Record<string, { type: string; text: string }> = {
    PENDING: { type: 'info', text: '待审核' },
    ON_SHELF: { type: 'success', text: '已上架' },
    OFF_SHELF: { type: 'danger', text: '已下架' }
  }
  return statusMap[status] || { type: 'info', text: status }
}

onMounted(async () => {
  await loadMerchantGate()
  await loadProducts()
})
</script>

<template>
  <div class="provider-products" v-loading="loading">
    <div class="page-header">
      <h2>我的产品</h2>
      <el-button type="primary" :disabled="!canPublishProduct" @click="openCreateDialog">新增产品</el-button>
    </div>

    <el-alert
      v-if="stockWarnCount > 0"
      type="warning"
      show-icon
      :closable="false"
      class="stock-alert"
      :title="`您有 ${stockWarnCount} 款产品库存不足，请及时补充（当前预警阈值：库存 < ${stockWarnThreshold}）`"
    />

    <el-card class="table-card">
      <el-table :data="products" stripe>
        <el-table-column prop="productId" label="产品ID" width="80" />
        <el-table-column prop="productName" label="产品名称" min-width="150" />
        <el-table-column prop="category" label="分类" width="100" />
        <el-table-column prop="price" label="价格" width="100">
          <template #default="{ row }">¥{{ row.price.toFixed(2) }}</template>
        </el-table-column>
        <el-table-column prop="stock" label="库存" width="140">
          <template #default="{ row }">
            <el-tag v-if="row.stock < stockWarnThreshold" type="danger" size="small">
              库存告警 {{ row.stock }}
            </el-tag>
            <span v-else>{{ row.stock }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="getStatusTag(row.status).type">
              {{ getStatusTag(row.status).text }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="refundRule" label="退改规则" min-width="150" show-overflow-tooltip />
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click="openEditDialog(row)">编辑</el-button>
            <el-button type="danger" link @click="deleteProduct(row.productId)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="820px" top="5vh" destroy-on-close class="product-dialog">
      <el-form :model="productForm" label-width="108px">
        <el-form-item label="产品名称">
          <el-input v-model="productForm.productName" placeholder="请输入产品名称" />
        </el-form-item>
        <el-form-item label="分类">
          <el-input v-model="productForm.category" placeholder="请输入分类" />
        </el-form-item>
        <el-form-item label="目的地">
          <el-input v-model="productForm.destination" placeholder="如：三亚、北京" />
        </el-form-item>
        <el-form-item label="标签">
          <el-input v-model="productForm.tags" placeholder="逗号分隔" />
        </el-form-item>
        <el-form-item label="价格">
          <el-input-number v-model="productForm.price" :min="0" :precision="2" />
        </el-form-item>
        <el-form-item label="库存">
          <el-input-number v-model="productForm.stock" :min="0" />
        </el-form-item>
        <el-form-item v-if="!isTenantMerchant" label="状态">
          <el-select v-model="productForm.status" style="width: 100%">
            <el-option label="待审核" value="PENDING" />
            <el-option label="已上架" value="ON_SHELF" />
            <el-option label="已下架" value="OFF_SHELF" />
          </el-select>
        </el-form-item>
        <el-form-item v-else label="审核状态">
          <div class="status-tenant">
            <el-tag :type="getStatusTag(productForm.status).type" size="large">
              {{ getStatusTag(productForm.status).text }}
            </el-tag>
            <span class="status-hint">由平台管理员审核；您可完善信息与价格，无需在此切换上架。</span>
          </div>
        </el-form-item>
        <el-form-item label="退改规则">
          <el-input v-model="productForm.refundRule" type="textarea" :rows="3" placeholder="请输入退改规则" />
        </el-form-item>
        <el-form-item label="轮播图">
          <div class="upload-hint">最多 5 张，支持本地图片（将转为 Base64 存入数据库，适合演示；生产环境建议使用图床 URL）</div>
          <el-upload
            :http-request="handleUpload"
            list-type="picture-card"
            :limit="5"
            :file-list="uploadFileList"
            accept="image/*"
            multiple
            :on-remove="handleRemove"
            :on-exceed="handleExceed"
          >
            <el-icon class="upload-plus"><Plus /></el-icon>
          </el-upload>
        </el-form-item>
        <el-form-item label="行程详情">
          <div :key="dialogKey" class="editor-shell">
            <Toolbar class="editor-toolbar" :editor="editorRef" :default-config="toolbarConfig" mode="default" />
            <Editor
              v-model="productForm.richDescription"
              class="editor-main"
              :default-config="editorConfig"
              mode="default"
              @on-created="handleEditorCreated"
            />
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitProduct">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.provider-products {
  padding: 20px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.page-header h2 {
  margin: 0;
  font-size: 24px;
  color: #303133;
}

.stock-alert {
  margin-bottom: 16px;
  border-radius: 8px;
}

.table-card {
  border-radius: 8px;
  border: 1px solid #e5eefb;
}

.upload-hint {
  font-size: 12px;
  color: #909399;
  margin-bottom: 8px;
  line-height: 1.5;
}

.upload-plus {
  font-size: 28px;
  color: #8c939d;
}

.editor-shell {
  border: 1px solid #dcdfe6;
  border-radius: 8px;
  overflow: hidden;
  width: 100%;
  background: #fff;
}

.editor-toolbar {
  border-bottom: 1px solid #e4e7ed;
}

.editor-main {
  height: 320px;
  overflow-y: hidden;
}

:deep(.w-e-text-container) {
  min-height: 260px !important;
}

.status-tenant {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 8px;
}

.status-hint {
  font-size: 12px;
  color: #909399;
  line-height: 1.5;
}
</style>
