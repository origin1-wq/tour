<script setup lang="ts">
import { computed, onMounted, ref, reactive } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { userApi } from '../api'
import { useAuthStore } from '../stores/auth'

const authStore = useAuthStore()
const users = ref<any[]>([])
const loading = ref(false)
const page = ref(1)
const pageSize = ref(10)
const dialogVisible = ref(false)
const dialogTitle = ref('')
const userForm = reactive({
  userId: 0,
  username: '',
  phone: '',
  roleType: 'USER'
})

const isAdmin = computed(() => authStore.user?.roleType === 'ADMIN')

const pagedUsers = computed(() => {
  const start = (page.value - 1) * pageSize.value
  return users.value.slice(start, start + pageSize.value)
})

const load = async () => {
  loading.value = true
  try {
    if (!authStore.user && localStorage.getItem('token')) {
      await authStore.fetchMe()
    }
    const { data } = await userApi.list()
    users.value = data
    page.value = 1
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '用户数据加载失败')
  } finally {
    loading.value = false
  }
}

const openCreateDialog = () => {
  dialogTitle.value = '新增用户'
  dialogVisible.value = true
  Object.assign(userForm, {
    userId: 0,
    username: '',
    phone: '',
    roleType: 'USER'
  })
}

const openEditDialog = (user: any) => {
  dialogTitle.value = '编辑用户'
  dialogVisible.value = true
  Object.assign(userForm, {
    userId: user.userId,
    username: user.username,
    phone: user.phone,
    roleType: user.roleType
  })
}

const createUser = async () => {
  try {
    await userApi.create(userForm)
    ElMessage.success('用户创建成功')
    dialogVisible.value = false
    await load()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '创建失败')
  }
}

const updateUser = async () => {
  try {
    await userApi.update(userForm.userId, userForm)
    ElMessage.success('用户更新成功')
    dialogVisible.value = false
    await load()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '更新失败')
  }
}

const deleteUser = async (userId: number) => {
  try {
    await ElMessageBox.confirm('确定要删除这个用户吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await userApi.remove(userId)
    ElMessage.success('用户删除成功')
    await load()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '删除失败')
  }
}

const submit = () => {
  if (userForm.userId === 0) {
    createUser()
  } else {
    updateUser()
  }
}

onMounted(load)
</script>

<template>
  <div class="user-page" v-loading="loading">
    <el-card class="section-card">
      <template #header>
        <div class="header-actions">
          <span>用户管理</span>
          <el-button v-if="isAdmin" type="primary" @click="openCreateDialog">新增用户</el-button>
        </div>
      </template>
      <el-table :data="pagedUsers">
        <el-table-column prop="userId" label="用户ID" width="100" />
        <el-table-column prop="username" label="用户名" width="150" />
        <el-table-column prop="phone" label="手机号" width="150" />
        <el-table-column prop="roleType" label="角色" width="120" />
        <el-table-column label="操作" width="200" v-if="isAdmin">
          <template #default="{ row }">
            <el-button type="primary" link @click="openEditDialog(row)">编辑</el-button>
            <el-button type="danger" link @click="deleteUser(row.userId)" :disabled="row.userId === authStore.user?.userId">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination
        v-model:current-page="page"
        v-model:page-size="pageSize"
        class="pager"
        layout="total, prev, pager, next"
        :total="users.length"
      />
    </el-card>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="500px">
      <el-form :model="userForm" label-width="100px">
        <el-form-item label="用户名">
          <el-input v-model="userForm.username" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="userForm.phone" />
        </el-form-item>
        <el-form-item label="角色">
          <el-select v-model="userForm.roleType" style="width: 140px">
            <el-option label="普通用户" value="USER" />
            <el-option label="管理员" value="ADMIN" />
            <el-option label="商户" value="MERCHANT" />
            <el-option label="服务提供商" value="PROVIDER" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="submit">确定</el-button>
          <el-button @click="dialogVisible = false">取消</el-button>
        </el-form-item>
      </el-form>
    </el-dialog>
  </div>
</template>

<style scoped>
.user-page {
  width: 100%;
}

.section-card {
  border-radius: 10px;
  border: 1px solid #e5eefb;
}

.pager {
  margin-top: 12px;
  justify-content: flex-end;
}

.header-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>