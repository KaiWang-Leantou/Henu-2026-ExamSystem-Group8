<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  examArchive,
  examCreate,
  examDelete,
  examFinish,
  examPage,
  examReady,
  examStart,
  examUpdate,
  type ExamMode,
  type ExamVO
} from '@/api/teacher'

const router = useRouter()
const loading = ref(false)
const list = ref<ExamVO[]>([])
const total = ref(0)
const query = reactive({ page: 1, size: 20, status: '', keyword: '' })

const dialogVisible = ref(false)
const editingId = ref<number | null>(null)
const formRef = ref()
const form = reactive({
  title: '',
  mode: 'HYBRID' as ExamMode,
  startTime: '',
  durationMin: 90,
  autoStart: false,
  examPass: ''
})

const rules = {
  title: [{ required: true, message: '请输入考试名称', trigger: 'blur' }],
  startTime: [{ required: true, message: '请选择开始时间', trigger: 'change' }],
  durationMin: [{ required: true, message: '请输入时长', trigger: 'blur' }]
}

const statusOptions = [
  { value: '', label: '全部' },
  { value: 'DRAFT', label: '草稿' },
  { value: 'READY', label: '已就绪' },
  { value: 'RUNNING', label: '进行中' },
  { value: 'FINISHED', label: '已结束' }
]

const modeOptions = [
  { value: 'ONLINE', label: '在线考试（题库组卷，自动判分）' },
  { value: 'FILE', label: '文件收发（上传试卷 + 收答案文件）' },
  { value: 'HYBRID', label: '混合模式（在线题 + 试卷附件）' }
]

function statusTagType(status: string) {
  switch (status) {
    case 'DRAFT':
      return 'info'
    case 'READY':
      return 'warning'
    case 'RUNNING':
      return 'success'
    case 'GRADING':
      return 'warning'
    case 'DONE':
      return 'success'
    default:
      return 'info'
  }
}

async function load() {
  loading.value = true
  try {
    const result = await examPage({
      page: query.page,
      size: query.size,
      status: query.status || undefined,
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
  form.title = ''
  form.mode = 'HYBRID'
  form.startTime = ''
  form.durationMin = 90
  form.autoStart = false
  form.examPass = ''
  dialogVisible.value = true
}

function openEdit(row: ExamVO) {
  editingId.value = row.id
  form.title = row.title
  form.mode = row.mode
  form.startTime = row.startTime
  form.durationMin = row.durationMin
  form.autoStart = row.autoStart
  form.examPass = row.examPass || ''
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
      await examCreate({
        title: form.title.trim(),
        mode: form.mode,
        startTime: form.startTime,
        durationMin: form.durationMin,
        autoStart: form.autoStart,
        examPass: form.examPass || undefined
      })
      ElMessage.success('考试已创建，请导入名单后置为就绪')
    } else {
      await examUpdate(editingId.value, {
        title: form.title.trim(),
        startTime: form.startTime,
        durationMin: form.durationMin,
        autoStart: form.autoStart,
        examPass: form.examPass || undefined
      })
      ElMessage.success('已保存')
    }
    dialogVisible.value = false
    await load()
  } catch (e) {
    ElMessage.error((e as Error).message)
  }
}

async function act(row: ExamVO, kind: 'ready' | 'start' | 'finish' | 'archive') {
  const text = { ready: '置为就绪', start: '开始考试', finish: '结束考试', archive: '归档' }[kind]
  try {
    await ElMessageBox.confirm(`确定对「${row.title}」执行「${text}」？`, text, {
      type: kind === 'finish' ? 'warning' : 'info'
    })
  } catch {
    return
  }
  try {
    if (kind === 'ready') await examReady(row.id)
    else if (kind === 'start') await examStart(row.id)
    else if (kind === 'archive') await examArchive(row.id)
    else await examFinish(row.id)
    ElMessage.success(`${text}成功`)
    await load()
  } catch (e) {
    ElMessage.error((e as Error).message)
  }
}

async function remove(row: ExamVO) {
  try {
    await ElMessageBox.confirm(`删除「${row.title}」会连带删除名单，确定？`, '删除考试', {
      type: 'warning'
    })
  } catch {
    return
  }
  try {
    await examDelete(row.id)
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
        <div class="filters">
          <el-select v-model="query.status" style="width: 140px" @change="query.page = 1; load()">
            <el-option v-for="s in statusOptions" :key="s.value" :label="s.label" :value="s.value" />
          </el-select>
          <el-input
            v-model="query.keyword"
            placeholder="按名称搜索"
            clearable
            style="width: 220px"
            @keyup.enter="query.page = 1; load()"
            @clear="query.page = 1; load()"
          />
          <el-button @click="query.page = 1; load()">查询</el-button>
        </div>
        <el-button type="primary" @click="openCreate">新建考试</el-button>
      </div>

      <el-table v-loading="loading" :data="list" border stripe>
        <el-table-column prop="title" label="考试名称" min-width="200" />
        <el-table-column prop="modeLabel" label="模式" width="110" />
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)" size="small">{{ row.statusLabel }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="startTime" label="开始时间" width="170" />
        <el-table-column prop="durationMin" label="时长(分)" width="90" />
        <el-table-column label="考生" width="80">
          <template #default="{ row }">{{ row.studentCount ?? 0 }}</template>
        </el-table-column>
        <el-table-column label="操作" width="330" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="router.push(`/teacher/exams/${row.id}`)">
              名单
            </el-button>
            <el-button
              v-if="row.status === 'DRAFT' || row.status === 'READY'"
              link
              type="primary"
              @click="openEdit(row)"
            >
              编辑
            </el-button>
            <el-button v-if="row.status === 'DRAFT'" link type="warning" @click="act(row, 'ready')">
              就绪
            </el-button>
            <el-button
              v-if="row.status === 'DRAFT' || row.status === 'READY'"
              link
              type="danger"
              @click="act(row, 'start')"
            >
              开考
            </el-button>
            <el-button v-if="row.status === 'RUNNING'" link type="danger" @click="act(row, 'finish')">
              结束
            </el-button>
            <el-button
              v-if="row.status === 'FINISHED' || row.status === 'DONE' || row.status === 'GRADING'"
              link
              type="warning"
              @click="act(row, 'archive')"
            >
              归档
            </el-button>
            <el-button
              v-if="row.status === 'DRAFT' || row.status === 'ARCHIVED'"
              link
              type="danger"
              @click="remove(row)"
            >
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="query.page"
        v-model:page-size="query.size"
        class="pager"
        layout="total, prev, pager, next"
        :total="total"
        @change="load"
      />
    </el-card>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId == null ? '新建考试' : '编辑考试'"
      width="560px"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="考试名称" prop="title">
          <el-input v-model="form.title" />
        </el-form-item>
        <el-form-item label="考试模式">
          <el-select v-model="form.mode" :disabled="editingId != null" style="width: 100%">
            <el-option v-for="m in modeOptions" :key="m.value" :label="m.label" :value="m.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="开始时间" prop="startTime">
          <el-date-picker
            v-model="form.startTime"
            type="datetime"
            value-format="YYYY-MM-DDTHH:mm:ss"
            placeholder="选择开始时间"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="时长(分钟)" prop="durationMin">
          <el-input-number v-model="form.durationMin" :min="1" :max="600" />
        </el-form-item>
        <el-form-item label="自动开考">
          <el-switch v-model="form.autoStart" />
          <span class="hint">到点自动开始；否则由你手动点「开考」（允许 ±15 分钟）</span>
        </el-form-item>
        <el-form-item label="考场口令">
          <el-input v-model="form.examPass" placeholder="可选，学生登录时需输入" />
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

.filters {
  display: flex;
  gap: 10px;
}

.pager {
  margin-top: 14px;
  justify-content: flex-end;
}

.hint {
  margin-left: 10px;
  color: var(--exam-light);
  font-size: 12px;
}
</style>
