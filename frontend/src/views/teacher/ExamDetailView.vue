<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  bindings,
  deletePaper,
  examGet,
  fileList,
  studentAdd,
  studentDelete,
  studentImport,
  studentPage,
  studentUpdate,
  unlockAll,
  unlockByIp,
  unlockByStudent,
  uploadPaper,
  type BindingRow,
  type ExamStudentVO,
  type ExamVO,
  type FileItem
} from '@/api/teacher'
import PaperEditor from '@/components/PaperEditor.vue'
import GradingPanel from '@/components/GradingPanel.vue'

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

// 试卷
const paperInput = ref<HTMLInputElement | null>(null)
const uploadingPaper = ref(false)
const paperName = ref('')
const paperAssetId = ref<number | null>(null)

// 考中
const bindingRows = ref<BindingRow[]>([])
const bindingLoading = ref(false)

// 文件
const files = ref<FileItem[]>([])

const canEdit = computed(
  () => exam.value?.status === 'DRAFT' || exam.value?.status === 'READY'
)
const isRunning = computed(() => exam.value?.status === 'RUNNING')

const stats = computed(() => {
  const all = bindingRows.value
  return {
    total: all.length,
    bound: all.filter((r) => r.ip).length,
    submitted: all.filter((r) => r.status === 'SUBMITTED').length
  }
})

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

async function loadPaper() {
  try {
    const result = await fileList(examId)
    const paper = result.items.find((f) => f.kind === 'PAPER')
    paperName.value = paper ? paper.name : ''
    paperAssetId.value = paper ? paper.id : null
    files.value = result.items
  } catch {
    paperName.value = ''
    files.value = []
  }
}

async function loadBindings() {
  bindingLoading.value = true
  try {
    bindingRows.value = await bindings(examId)
  } catch (e) {
    ElMessage.error((e as Error).message)
  } finally {
    bindingLoading.value = false
  }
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

// ---------- 试卷 ----------

function pickPaper() {
  paperInput.value?.click()
}

async function onPaperChange(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return
  uploadingPaper.value = true
  try {
    const result = await uploadPaper(examId, file)
    ElMessage.success(`试卷已上传：${result.name}（${(result.size / 1024).toFixed(1)} KB）`)
    await loadPaper()
  } catch (e) {
    ElMessage.error((e as Error).message)
  } finally {
    uploadingPaper.value = false
    input.value = ''
  }
}

function downloadPaper() {
  window.location.href = `/api/teacher/exams/${examId}/paper`
}

async function removePaper() {
  try {
    await ElMessageBox.confirm('确定删除已上传的试卷？', '删除试卷', { type: 'warning' })
  } catch {
    return
  }
  try {
    await deletePaper(examId)
    ElMessage.success('已删除')
    await loadPaper()
  } catch (e) {
    ElMessage.error((e as Error).message)
  }
}

// ---------- 考中 ----------

async function unlockStudent(row: BindingRow) {
  try {
    await ElMessageBox.confirm(
      `解除 ${row.sname}（${row.sno}）在 ${row.ip} 的绑定？解除后可在新机器登录。`,
      '解锁',
      { type: 'warning' }
    )
  } catch {
    return
  }
  try {
    await unlockByStudent(examId, row.studentId)
    ElMessage.success('已解锁')
    await loadBindings()
  } catch (e) {
    ElMessage.error((e as Error).message)
  }
}

async function unlockIp(row: BindingRow) {
  if (!row.ip) return
  try {
    await ElMessageBox.confirm(`解绑 IP ${row.ip} 上的所有学号？`, '按 IP 解锁', {
      type: 'warning'
    })
  } catch {
    return
  }
  try {
    await unlockByIp(examId, row.ip)
    ElMessage.success('已解锁')
    await loadBindings()
  } catch (e) {
    ElMessage.error((e as Error).message)
  }
}

async function clearAll() {
  try {
    await ElMessageBox.confirm('清空本场考试的全部 IP 绑定？', '一键清空', { type: 'warning' })
  } catch {
    return
  }
  try {
    await unlockAll(examId)
    ElMessage.success('已清空')
    await loadBindings()
  } catch (e) {
    ElMessage.error((e as Error).message)
  }
}

// ---------- 导出 ----------

function downloadZip() {
  window.location.href = `/api/teacher/exams/${examId}/files/zip`
}

function downloadFile(id: number) {
  window.location.href = `/api/teacher/exams/${examId}/files/${id}`
}

function formatSize(bytes: number) {
  if (bytes < 1024) return bytes + ' B'
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB'
  return (bytes / 1024 / 1024).toFixed(1) + ' MB'
}

function onTabChange(name: string | number) {
  if (name === 'live') {
    loadBindings()
  } else if (name === 'files' || name === 'paper') {
    loadPaper()
  }
}

onMounted(async () => {
  await loadExam()
  await loadStudents()
  await loadPaper()
  await loadBindings()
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
      <el-tabs v-model="activeTab" @tab-change="onTabChange">
        <!-- 名单 -->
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
            <div v-if="canEdit">
              <input
                ref="fileInput"
                type="file"
                accept=".csv,.xlsx,.xls,text/csv"
                style="display: none"
                @change="onFileChange"
              />
              <el-button :loading="importing" @click="triggerImport">导入名单 (CSV/Excel)</el-button>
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
                <template v-if="canEdit">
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

        <!-- 试卷 -->
        <el-tab-pane label="试卷" name="paper">
          <PaperEditor
            v-if="exam && exam.mode !== 'FILE'"
            :exam-id="examId"
            :editable="canEdit"
          />

          <div v-if="exam && exam.mode !== 'ONLINE'" :class="{ 'paper-file-block': exam.mode !== 'FILE' }">
            <input ref="paperInput" type="file" style="display: none" @change="onPaperChange" />
            <el-alert
              v-if="exam.mode === 'FILE'"
              type="info"
              :closable="false"
              show-icon
              title="文件模式下，学生登录后可下载此试卷，作答完成后上传答案文件。"
              class="mb"
            />
            <el-alert
              v-else
              type="info"
              :closable="false"
              show-icon
              title="混合模式的试卷附件（可选）：学生在在线答题之外可下载此文件。"
              class="mb"
            />
            <div class="paper-row">
              <template v-if="paperName">
                <el-tag type="success">已上传</el-tag>
                <span class="paper-name">{{ paperName }}</span>
                <el-button size="small" @click="downloadPaper">下载</el-button>
                <el-button v-if="canEdit" size="small" :loading="uploadingPaper" @click="pickPaper">
                  替换
                </el-button>
                <el-button v-if="canEdit" size="small" type="danger" @click="removePaper">
                  删除
                </el-button>
              </template>
              <template v-else>
                <el-tag type="info">未上传</el-tag>
                <el-button
                  type="primary"
                  :loading="uploadingPaper"
                  :disabled="!canEdit"
                  @click="pickPaper"
                >
                  上传试卷
                </el-button>
                <span class="muted">支持 pdf/doc/docx/txt/zip/rar/7z/md</span>
              </template>
            </div>
          </div>
        </el-tab-pane>

        <!-- 考中管理 -->
        <el-tab-pane label="考中管理" name="live">
          <div class="stats">
            <el-card shadow="never" class="stat"><div class="stat-num">{{ stats.total }}</div><div class="stat-label">应考</div></el-card>
            <el-card shadow="never" class="stat"><div class="stat-num">{{ stats.bound }}</div><div class="stat-label">已登录</div></el-card>
            <el-card shadow="never" class="stat"><div class="stat-num">{{ stats.submitted }}</div><div class="stat-label">已交卷</div></el-card>
            <el-card shadow="never" class="stat"><div class="stat-num">{{ stats.total - stats.bound }}</div><div class="stat-label">未登录</div></el-card>
          </div>

          <div class="toolbar">
            <el-tag v-if="isRunning" type="success">考试进行中</el-tag>
            <el-tag v-else type="info">当前未进行</el-tag>
            <div>
              <el-button size="small" @click="loadBindings">刷新</el-button>
              <el-button size="small" type="danger" @click="clearAll">一键清空绑定</el-button>
            </div>
          </div>

          <el-table v-loading="bindingLoading" :data="bindingRows" border stripe>
            <el-table-column prop="sno" label="学号" width="150" />
            <el-table-column prop="sname" label="姓名" width="110" />
            <el-table-column prop="seatNo" label="座位" width="90" />
            <el-table-column label="登录 IP" width="150">
              <template #default="{ row }">
                <span v-if="row.ip" class="mono">{{ row.ip }}</span>
                <el-tag v-else type="info" size="small">未登录</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="boundAt" label="登录时间" width="170" />
            <el-table-column prop="submittedAt" label="交卷时间" width="170" />
            <el-table-column label="操作" width="180" fixed="right">
              <template #default="{ row }">
                <el-button v-if="row.ip" link type="warning" @click="unlockStudent(row)">
                  按学号解锁
                </el-button>
                <el-button v-if="row.ip" link type="danger" @click="unlockIp(row)">
                  按 IP 解绑
                </el-button>
                <span v-if="!row.ip" class="muted">—</span>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <!-- 批阅与成绩 -->
        <el-tab-pane label="批阅与成绩" name="grading">
          <GradingPanel v-if="exam" :exam-id="examId" :exam="exam" :editable="canEdit" />
        </el-tab-pane>

        <!-- 文件导出 -->
        <el-tab-pane label="文件与导出" name="files">
          <div class="toolbar">
            <span class="muted">共 {{ files.length }} 个文件</span>
            <div>
              <el-button size="small" @click="loadPaper">刷新</el-button>
              <el-button size="small" type="primary" @click="downloadZip">打包下载全部</el-button>
            </div>
          </div>
          <el-table :data="files" border stripe empty-text="暂无文件">
            <el-table-column label="类型" width="110">
              <template #default="{ row }">
                <el-tag v-if="row.kind === 'PAPER'" size="small">试卷</el-tag>
                <el-tag v-else type="success" size="small">答卷</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="sno" label="学号" width="150" />
            <el-table-column prop="sname" label="姓名" width="110" />
            <el-table-column prop="name" label="文件名" min-width="200" />
            <el-table-column label="大小" width="110">
              <template #default="{ row }">{{ formatSize(row.size) }}</template>
            </el-table-column>
            <el-table-column prop="uploadedAt" label="上传时间" width="180" />
            <el-table-column label="操作" width="100">
              <template #default="{ row }">
                <el-button link type="primary" @click="downloadFile(row.id)">下载</el-button>
              </template>
            </el-table-column>
          </el-table>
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
  font-size: 12px;
}

.mb {
  margin-bottom: 12px;
}

.paper-file-block {
  margin-top: 18px;
  padding-top: 18px;
  border-top: 1px dashed var(--exam-line);
}

.paper-row {
  display: flex;
  align-items: center;
  gap: 12px;
}

.paper-name {
  font-weight: 600;
}

.stats {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12px;
  margin-bottom: 14px;
}

.stat {
  text-align: center;
}

.stat-num {
  font-size: 26px;
  font-weight: 700;
  color: var(--exam-navy);
}

.stat-label {
  margin-top: 4px;
  font-size: 12px;
  color: var(--exam-muted);
}

.mono {
  font-family: Consolas, Monaco, monospace;
}
</style>
