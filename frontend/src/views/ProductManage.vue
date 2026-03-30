<script setup lang="ts">
import { ref, reactive, onMounted, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { productApi, userApi } from '../api'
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
  imageUrl: string
  imageUrls?: string
  richDescription?: string
  merchantId?: number
}

const authStore = useAuthStore()
const loading = ref(false)
const products = ref<Product[]>([])
const merchantUsers = ref<{ userId: number; username: string; roleType: string }[]>([])
const dialogVisible = ref(false)
const dialogTitle = ref('新增产品')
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
  merchantId: null as number | null
})

const isAdmin = computed(() => authStore.user?.roleType === 'ADMIN')

const loadMerchants = async () => {
  try {
    const { data } = await userApi.list()
    merchantUsers.value = (data as { userId: number; username: string; roleType: string }[]).filter(
      (u) => u.roleType === 'MERCHANT' || u.roleType === 'PROVIDER'
    )
  } catch {
    merchantUsers.value = []
  }
}

const loadProducts = async () => {
  loading.value = true
  try {
    const { data } = await productApi.list()
    products.value = data
  } catch (e: any) {
    ElMessage.error('加载产品列表失败')
  } finally {
    loading.value = false
  }
}

const openCreateDialog = () => {
  dialogTitle.value = '新增产品'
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
    richDescription: '',
    merchantId: merchantUsers.value[0]?.userId ?? null
  })
  dialogVisible.value = true
}

const openEditDialog = (product: Product & { merchantId?: number }) => {
  dialogTitle.value = '编辑产品'
  Object.assign(productForm, {
    ...product,
    tags: product.tags ?? '',
    imageUrls: product.imageUrls ?? '',
    richDescription: product.richDescription ?? '',
    merchantId: product.merchantId ?? null
  })
  dialogVisible.value = true
}

const submitProduct = async () => {
  if (!productForm.productName || !productForm.category) {
    ElMessage.warning('请填写完整的产品信息')
    return
  }
  if (productForm.productId === 0 && isAdmin.value && (productForm.merchantId == null || productForm.merchantId <= 0)) {
    ElMessage.warning('请选择所属商户')
    return
  }

  loading.value = true
  try {
    if (productForm.productId === 0) {
      await productApi.create(productForm)
      ElMessage.success('产品创建成功')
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
    'PENDING': { type: 'info', text: '待审核' },
    'ON_SHELF': { type: 'success', text: '已上架' },
    'OFF_SHELF': { type: 'danger', text: '已下架' }
  }
  return statusMap[status] || { type: 'info', text: status }
}

onMounted(async () => {
  await loadMerchants()
  await loadProducts()
})
</script>

<template>
  <div class="product-manage" v-loading="loading">
    <div class="page-header">
      <h2>产品管理</h2>
      <el-button type="primary" @click="openCreateDialog">新增产品</el-button>
    </div>

    <el-card class="table-card">
      <el-table :data="products" stripe>
        <el-table-column prop="productId" label="产品ID" width="80" />
        <el-table-column prop="productName" label="产品名称" min-width="150" />
        <el-table-column prop="category" label="分类" width="100" />
        <el-table-column prop="price" label="价格" width="100">
          <template #default="{ row }">¥{{ row.price.toFixed(2) }}</template>
        </el-table-column>
        <el-table-column prop="stock" label="库存" width="80" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="getStatusTag(row.status).type">
              {{ getStatusTag(row.status).text }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="refundRule" label="退改规则" min-width="150" show-overflow-tooltip />
        <el-table-column prop="merchantId" label="商户ID" width="90" />
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click="openEditDialog(row)">编辑</el-button>
            <el-button type="danger" link @click="deleteProduct(row.productId)" v-if="isAdmin">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="600px">
      <el-form :model="productForm" label-width="100px">
        <el-form-item v-if="isAdmin && productForm.productId === 0" label="所属商户">
          <el-select v-model="productForm.merchantId" placeholder="选择商户用户" style="width: 100%" filterable>
            <el-option
              v-for="u in merchantUsers"
              :key="u.userId"
              :label="`${u.username} (${u.roleType})`"
              :value="u.userId"
            />
          </el-select>
        </el-form-item>
        <el-form-item v-if="isAdmin && productForm.productId !== 0" label="所属商户">
          <el-select v-model="productForm.merchantId" placeholder="调整归属" style="width: 100%" filterable clearable>
            <el-option
              v-for="u in merchantUsers"
              :key="u.userId"
              :label="`${u.username} (${u.roleType})`"
              :value="u.userId"
            />
          </el-select>
        </el-form-item>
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
          <el-input v-model="productForm.tags" placeholder="逗号分隔，如：海岛,民宿,亲子" />
        </el-form-item>
        <el-form-item label="价格">
          <el-input-number v-model="productForm.price" :min="0" :precision="2" />
        </el-form-item>
        <el-form-item label="库存">
          <el-input-number v-model="productForm.stock" :min="0" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="productForm.status" style="width: 100%">
            <el-option label="待审核" value="PENDING" />
            <el-option label="已上架" value="ON_SHELF" />
            <el-option label="已下架" value="OFF_SHELF" />
          </el-select>
        </el-form-item>
        <el-form-item label="退改规则">
          <el-input v-model="productForm.refundRule" type="textarea" :rows="3" placeholder="请输入退改规则" />
        </el-form-item>
        <el-form-item label="图片URL">
          <el-input v-model="productForm.imageUrl" placeholder="请输入图片URL" />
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
.product-manage {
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

.table-card {
  border-radius: 8px;
  border: 1px solid #e5eefb;
}
</style>
