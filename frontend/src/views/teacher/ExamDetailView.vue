<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  examGet,
  studentAdd,
  studentDelete,
  studentImport,
  studentPage,
  studentUpdate,
  type ExamStudentVO,
  type ExamVO
} from '@/api/teacher'

const route = useRoute()
const router = useRouter()
const examId = Number(route.params.id)

const exam = ref<ExamVO | null>(null)
const loading = ref(false)
const students = ref<ExamStudentVO[]>([])
const total = ref(0)
const query = reactive({ page: 1, size: 20, keyword: '' })
const activeTab = ref('students')

const dialogVisible = ref(false)
const editingId = ref<number | null>(null)
const formRef = ref()
const form = reactive({ sno: '', sname: '', sclass: '', seatNo: '' })
const rules = {
  sno: [{ required: true, message: '请输入学号', trigger: 'blur' }],
  sname: [{ required: true, message: '请输入姓名', trigger: 'blur' }]
}

const fileInput = ref<HTMLInputElement | null>(null)
const importing = ref(false)

async function loadExam() {
  try {
    exam.value = await examGet(examId)
  } catch (e) {
    ElMessage.error((e as Error).message)
  }
}

async function loadStudents() {
  loading.value = true
  try {
    const result = await studentPage(examId, {
      page: query.page,
      size: query.size,
      keyword: query.keyword || undefined
    })
    students.value = result.records
    total.value = result.total
  } catch (e) {
    ElMessage.error((e as Error).message)
  } finally {
    loading.value = false
  }
}

function editable() {
  return exam.value?.status === 'DRAFT' || exam.value?.status === 'READY'
}

function openCreate() {
  editingId.value = null
  form.sno = ''
  form.sname = ''
  form.sclass = ''
  form.seatNo = ''
  dialogVisible.value = true
}

function openEdit(row: ExamStudentVO) {
  editingId.value = row.id
  form.sno = row.sno
  form.sname = row.sname
  form.sclass = row.sclass || ''
  form.seatNo = row.seatNo || ''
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
      await studentAdd(examId, {
        sno: form.sno.trim(),
        sname: form.sname.trim(),
        sclass: form.sclass || undefined,
        seatNo: form.seatNo || undefined
      })
    } else {
      await studentUpdate(examId, editingId.value, {
        sname: form.sname.trim(),
        sclass: form.sclass || undefined,
        seatNo: form.seatNo || undefined
      })
    }
    dialogVisible.value = false
    ElMessage.success('已保存')
    await Promise.all([loadStudents(), loadExam()])
  } catch (e) {
    ElMessage.error((e as Error).message)
  }
}

async function remove(row: ExamStudentVO) {
  try {
    await ElMessageBox.confirm(`删除考生 ${row.sname}（${row.sno}）？`, '删除', { type: 'warning' })
  } catch {
    return
  }
  try {
    await studentDelete(examId, row.id)
    ElMessage.success('已删除')
    await Promise.all([loadStudents(), loadExam()])
  } catch (e) {
    ElMessage.error((e as Error).message)
  }
}

function triggerImport() {
  fileInput.value?.click()
}

async function onFileChange(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return
  importing.value = true
  try {
    const result = await studentImport(examId, file)
    await ElMessageBox.alert(
      `共 ${result.total} 行，导入 ${result.inserted} 条，跳过 ${result.skipped} 条。` +
        (result.errors.length ? `\n\n问题：\n${result.errors.slice(0, 10).join('\n')}` : ''),
      '导入结果',
      { confirmButtonText: '知道了' }
    )
    await Promise.all([loadStudents(), loadExam()])
  } catch (e) {
    ElMessage.error((e as Error).message)
  } finally {
    importing.value = false
    input.value = ''
  }
}

onMounted(async () => {
  await loadExam()
  await loadStudents()
})
</script>

<template>
  <div>
    <el-page-header class="page-header" @back="router.push('/teacher/exams')">
      <template #content>
        <span class="title">{{ exam?.title || '考试详情' }}</span>
        <el-tag v-if="exam" size="small" class="tag">{{ exam.statusLabel }}</el-tag>
        <el-tag v-if="exam" size="small" type="info" class="tag">{{ exam.modeLabel }}</el-tag>
      </template>
    </el-page-header>

    <el-card v-if="exam" shadow="never" class="info-card">
      <el-descriptions :column="4" border size="small">
        <el-descriptions-item label="开始时间">{{ exam.startTime }}</el-descriptions-item>
        <el-descriptions-item label="结束时间">{{ exam.endTime }}</el-descriptions-item>
        <el-descriptions-item label="时长">{{ exam.durationMin }} 分钟</el-descriptions-item>
        <el-descriptions-item label="考生数">{{ exam.studentCount ?? 0 }}</el-descriptions-item>
      </el-descriptions>
    </el-card>

    <el-card shadow="never">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="考生名单" name="students">
          <div class="toolbar">
            <div class="filters">
              <el-input
                v-model="query.keyword"
                placeholder="按学号/姓名/座位号搜索"
                clearable
                style="width: 240px"
                @keyup.enter="query.page = 1; loadStudents()"
                @clear="query.page = 1; loadStudents()"
              />
              <el-button @click="query.page = 1; loadStudents()">查询</el-button>
            </div>
            <div v-if="editable()">
              <input
                ref="fileInput"
                type="file"
                accept=".csv,text/csv"
                style="display: none"
                @change="onFileChange"
              />
              <el-button :loading="importing" @click="triggerImport">导入 CSV</el-button>
              <el-button type="primary" @click="openCreate">新增考生</el-button>
            </div>
            <el-tag v-else type="info">考试已开始，名单不可修改</el-tag>
          </div>

          <el-table v-loading="loading" :data="students" border stripe>
            <el-table-column prop="sno" label="学号" width="150" />
            <el-table-column prop="sname" label="姓名" width="120" />
            <el-table-column prop="sclass" label="班级" width="140" />
            <el-table-column prop="seatNo" label="座位号" width="100" />
            <el-table-column label="状态" width="110">
              <template #default="{ row }">
                <el-tag v-if="row.status === 'SUBMITTED'" type="success" size="small">已交卷</el-tag>
                <el-tag v-else-if="row.status === 'LOGGED_IN'" type="warning" size="small">
                  已登录
                </el-tag>
                <el-tag v-else type="info" size="small">未登录</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="150" fixed="right">
              <template #default="{ row }">
                <template v-if="editable()">
                  <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
                  <el-button link type="danger" @click="remove(row)">删除</el-button>
                </template>
                <span v-else class="muted">—</span>
              </template>
            </el-table-column>
          </el-table>

          <el-pagination
            v-model:current-page="query.page"
            v-model:page-size="query.size"
            class="pager"
            layout="total, prev, pager, next"
            :total="total"
            @change="loadStudents"
          />
        </el-tab-pane>

        <el-tab-pane label="试卷" name="paper" disabled>
          <el-empty description="试卷管理将在文件收发模块中接入" />
        </el-tab-pane>
        <el-tab-pane label="考中管理" name="live" disabled>
          <el-empty description="考中概况与解锁将在下一阶段接入" />
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId == null ? '新增考生' : '编辑考生'"
      width="440px"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="学号" prop="sno">
          <el-input v-model="form.sno" :disabled="editingId != null" />
        </el-form-item>
        <el-form-item label="姓名" prop="sname">
          <el-input v-model="form.sname" />
        </el-form-item>
        <el-form-item label="班级">
          <el-input v-model="form.sclass" />
        </el-form-item>
        <el-form-item label="座位号">
          <el-input v-model="form.seatNo" />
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
.page-header {
  margin-bottom: 14px;
}

.title {
  font-size: 16px;
  font-weight: 600;
  margin-right: 8px;
}

.tag {
  margin-right: 6px;
}

.info-card {
  margin-bottom: 14px;
}

.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 14px;
}

.filters {
  display: flex;
  gap: 10px;
}

.pager {
  margin-top: 14px;
  justify-content: flex-end;
}

.muted {
  color: var(--exam-light);
}
</style>
