<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import {
  currentExam,
  myFiles,
  uploadAnswer,
  type StudentExamInfo,
  type StudentFile
} from '@/api/student'

const loading = ref(false)
const error = ref('')
const info = ref<StudentExamInfo | null>(null)
const files = ref<StudentFile[]>([])
const remain = ref(0)
const uploading = ref(false)
const fileInput = ref<HTMLInputElement | null>(null)

let timer: number | undefined

const timeText = computed(() => {
  const s = Math.max(0, remain.value)
  const h = Math.floor(s / 3600)
  const m = Math.floor((s % 3600) / 60)
  const sec = s % 60
  return [h, m, sec].map((v) => String(v).padStart(2, '0')).join(':')
})

const expired = computed(() => remain.value <= 0)

async function load() {
  loading.value = true
  error.value = ''
  try {
    info.value = await currentExam()
    remain.value = info.value.remainSeconds
    await loadFiles()
  } catch (e) {
    error.value = (e as Error).message
  } finally {
    loading.value = false
  }
}

async function loadFiles() {
  try {
    const result = await myFiles()
    files.value = result.items
  } catch {
    files.value = []
  }
}

function downloadPaper() {
  if (!info.value?.paperUploaded) {
    ElMessage.warning('教师尚未上传试卷')
    return
  }
  window.location.href = '/api/student/paper'
}

function pickFile() {
  fileInput.value?.click()
}

async function onFileChange(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return
  if (expired.value) {
    ElMessage.warning('考试已结束，无法提交')
    input.value = ''
    return
  }
  uploading.value = true
  try {
    await uploadAnswer(file)
    ElMessage.success('提交成功')
    await loadFiles()
  } catch (e) {
    ElMessage.error((e as Error).message)
  } finally {
    uploading.value = false
    input.value = ''
  }
}

function downloadFile(id: number) {
  window.location.href = `/api/student/files/${id}`
}

function formatSize(bytes: number) {
  if (bytes < 1024) return bytes + ' B'
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB'
  return (bytes / 1024 / 1024).toFixed(1) + ' MB'
}

onMounted(async () => {
  await load()
  timer = window.setInterval(() => {
    if (remain.value > 0) remain.value -= 1
  }, 1000)
})

onUnmounted(() => {
  if (timer) window.clearInterval(timer)
})
</script>

<template>
  <div class="exam-page">
    <el-alert
      v-if="error"
      type="error"
      :closable="false"
      show-icon
      :title="error"
      description="请确认考试正在进行中；如已结束请联系监考教师。"
    />

    <template v-else-if="info">
      <el-card shadow="never" class="head-card">
        <div class="head">
          <div>
            <h2 class="title">{{ info.title }}</h2>
            <div class="meta">
              <span>学号 {{ info.sno }}</span>
              <span>姓名 {{ info.sname }}</span>
              <span v-if="info.seatNo">座位 {{ info.seatNo }}</span>
            </div>
          </div>
          <div class="countdown" :class="{ danger: remain < 300 }">
            <div class="countdown-label">剩余时间</div>
            <div class="countdown-value">{{ timeText }}</div>
          </div>
        </div>
      </el-card>

      <el-row :gutter="16">
        <el-col :span="12">
          <el-card shadow="never">
            <template #header>试卷</template>
            <div class="paper-box">
              <el-tag v-if="info.paperUploaded" type="success" size="small">已上传</el-tag>
              <el-tag v-else type="info" size="small">教师尚未上传</el-tag>
              <el-button type="primary" class="paper-btn" :disabled="!info.paperUploaded" @click="downloadPaper">
                下载试卷
              </el-button>
            </div>
            <p class="hint">下载后在本机作答，完成后在右侧上传答案文件。</p>
          </el-card>
        </el-col>

        <el-col :span="12">
          <el-card shadow="never">
            <template #header>提交答案</template>
            <input
              ref="fileInput"
              type="file"
              style="display: none"
              @change="onFileChange"
            />
            <el-button
              type="primary"
              :loading="uploading"
              :disabled="expired"
              @click="pickFile"
            >
              选择文件上传
            </el-button>
            <p class="hint">支持 doc/docx/pdf/txt/zip/图片等；多次上传都会保留，以最后一份为准。</p>
          </el-card>
        </el-col>
      </el-row>

      <el-card shadow="never" class="files-card">
        <template #header>我提交的文件</template>
        <el-table :data="files" border stripe empty-text="还没有提交任何文件">
          <el-table-column prop="name" label="文件名" min-width="220" />
          <el-table-column label="大小" width="110">
            <template #default="{ row }">{{ formatSize(row.size) }}</template>
          </el-table-column>
          <el-table-column prop="uploadedAt" label="提交时间" width="180" />
          <el-table-column label="操作" width="110">
            <template #default="{ row }">
              <el-button link type="primary" @click="downloadFile(row.id)">下载</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-card>

      <el-alert
        v-if="expired"
        class="expired"
        type="warning"
        :closable="false"
        show-icon
        title="考试时间已结束，已停止提交"
      />
    </template>

    <el-skeleton v-else :rows="6" animated />
  </div>
</template>

<style scoped>
.exam-page {
  max-width: 1100px;
  margin: 0 auto;
  padding: 24px 16px 48px;
}

.head-card {
  margin-bottom: 16px;
}

.head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.title {
  margin: 0 0 8px;
  font-size: 20px;
}

.meta {
  display: flex;
  gap: 16px;
  color: var(--exam-muted);
  font-size: 13px;
}

.countdown {
  text-align: center;
  padding: 8px 18px;
  border-radius: 10px;
  background: #eef4ff;
}

.countdown.danger {
  background: #fdecec;
}

.countdown-label {
  font-size: 12px;
  color: var(--exam-muted);
}

.countdown-value {
  font-size: 26px;
  font-weight: 700;
  letter-spacing: 1px;
  color: #2f6fed;
}

.countdown.danger .countdown-value {
  color: #d9534f;
}

.paper-box {
  display: flex;
  align-items: center;
  gap: 12px;
}

.paper-btn {
  margin-left: auto;
}

.hint {
  margin: 12px 0 0;
  font-size: 12px;
  color: var(--exam-light);
}

.files-card {
  margin-top: 16px;
}

.expired {
  margin-top: 16px;
}
</style>
