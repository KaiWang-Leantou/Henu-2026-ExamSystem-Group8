<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  teacherCreate,
  teacherDelete,
  teacherPage,
  teacherResetPassword,
  teacherUpdate,
  type TeacherVO
} from '@/api/admin'

const loading = ref(false)
const list = ref<TeacherVO[]>([])
const total = ref(0)
const query = reactive({ page: 1, size: 20, keyword: '' })

const dialogVisible = ref(false)
const editingId = ref<number | null>(null)
const form = reactive({ tname: '', tfullname: '', admin: false })
const formRef = ref()

const rules = {
  tname: [
    { required: true, message: '请输入登录名', trigger: 'blur' },
    { pattern: /^[A-Za-z0-9_]{3,20}$/, message: '3~20 位字母、数字或下划线', trigger: 'blur' }
  ],
  tfullname: [{ required: true, message: '请输入姓名', trigger: 'blur' }]
}

async function load() {
  loading.value = true
  try {
    const result = await teacherPage({
      page: query.page,
      size: query.size,
      keyword: query.keyword || undefined
    })
    list.value = result.records
    total.value = result.total
  } catch (e) {
    ElMessage.error((e as Error).message)
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editingId.value = null
  form.tname = ''
  form.tfullname = ''
  form.admin = false
  dialogVisible.value = true
}

function openEdit(row: TeacherVO) {
  editingId.value = row.id
  form.tname = row.tname
  form.tfullname = row.tfullname
  form.admin = row.admin
  dialogVisible.value = true
}

async function submit() {
  try {
    await formRef.value?.validate()
  } catch {
    return
  }
  try {
    if (editingId.value == null) {
      const result = await teacherCreate({
        tname: form.tname.trim(),
        tfullname: form.tfullname.trim(),
        admin: form.admin
      })
      dialogVisible.value = false
      await ElMessageBox.alert(
        `账号 ${result.tname} 已创建，初始口令：${result.initialPassword}`,
        '创建成功',
        { confirmButtonText: '我已记下' }
      )
    } else {
      await teacherUpdate(editingId.value, {
        tfullname: form.tfullname.trim(),
        admin: form.admin
      })
      dialogVisible.value = false
      ElMessage.success('已保存')
    }
    await load()
  } catch (e) {
    ElMessage.error((e as Error).message)
  }
}

async function resetPassword(row: TeacherVO) {
  try {
    await ElMessageBox.confirm(`确定为 ${row.tname} 重置口令？`, '重置口令', { type: 'warning' })
  } catch {
    return
  }
  try {
    const result = await teacherResetPassword(row.id)
    await ElMessageBox.alert(
      `新口令：${result.initialPassword}（对方首次登录后须修改）`,
      '重置成功',
      { confirmButtonText: '我已记下' }
    )
  } catch (e) {
    ElMessage.error((e as Error).message)
  }
}

async function remove(row: TeacherVO) {
  try {
    await ElMessageBox.confirm(`确定删除 ${row.tname}？`, '删除账号', { type: 'warning' })
  } catch {
    return
  }
  try {
    await teacherDelete(row.id)
    ElMessage.success('已删除')
    await load()
  } catch (e) {
    ElMessage.error((e as Error).message)
  }
}

onMounted(load)
</script>

<template>
  <div>
    <el-card shadow="never">
      <div class="toolbar">
        <el-input
          v-model="query.keyword"
          placeholder="按登录名或姓名搜索"
          clearable
          style="width: 240px"
          @keyup.enter="query.page = 1; load()"
          @clear="query.page = 1; load()"
        />
        <div>
          <el-button @click="query.page = 1; load()">查询</el-button>
          <el-button type="primary" @click="openCreate">新增教师</el-button>
        </div>
      </div>

      <el-table v-loading="loading" :data="list" border stripe>
        <el-table-column prop="tname" label="登录名" width="150" />
        <el-table-column prop="tfullname" label="姓名" width="160" />
        <el-table-column label="角色" width="110">
          <template #default="{ row }">
            <el-tag :type="row.admin ? 'danger' : 'info'" size="small">
              {{ row.admin ? '管理员' : '教师' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="待改口令" width="110">
          <template #default="{ row }">
            <el-tag v-if="row.mustChangePass" type="warning" size="small">是</el-tag>
            <span v-else>否</span>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" min-width="170" />
        <el-table-column label="操作" width="260" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="warning" @click="resetPassword(row)">重置口令</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="query.page"
        v-model:page-size="query.size"
        class="pager"
        layout="total, prev, pager, next, sizes"
        :page-sizes="[10, 20, 50]"
        :total="total"
        @change="load"
      />
    </el-card>

    <el-dialog v-model="dialogVisible" :title="editingId == null ? '新增教师' : '编辑教师'" width="440px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="登录名" prop="tname">
          <el-input v-model="form.tname" :disabled="editingId != null" placeholder="字母/数字/下划线" />
        </el-form-item>
        <el-form-item label="姓名" prop="tfullname">
          <el-input v-model="form.tfullname" />
        </el-form-item>
        <el-form-item label="管理员">
          <el-switch v-model="form.admin" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 14px;
}

.pager {
  margin-top: 14px;
  justify-content: flex-end;
}
</style>
