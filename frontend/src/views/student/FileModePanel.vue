<script setup lang="ts">
import { computed, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { uploadAnswer, type StudentExamInfo, type StudentFile } from '@/api/student'

const props = defineProps<{
  info: StudentExamInfo
  files: StudentFile[]
  expired: boolean
  onUploaded: () => void
}>()

const uploading = ref(false)
const fileInput = ref<HTMLInputElement | null>(null)

const canUpload = computed(() => !props.expired && props.info.status !== 'SUBMITTED')

function downloadPaper() {
  if (!props.info.paperUploaded) {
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
  uploading.value = true
  try {
    await uploadAnswer(file)
    ElMessage.success('提交成功')
    props.onUploaded()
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
</script>

<template>
  <div>
    <el-row :gutter="16">
      <el-col :span="12">
        <el-card shadow="never">
          <template #header>试卷</template>
          <div class="paper-box">
            <el-tag v-if="info.paperUploaded" type="success" size="small">已上传</el-tag>
            <el-tag v-else type="info" size="small">教师尚未上传</el-tag>
            <el-button
              type="primary"
              class="paper-btn"
              :disabled="!info.paperUploaded"
              @click="downloadPaper"
            >
              下载试卷
            </el-button>
          </div>
          <p class="hint">下载后在本机作答，完成后在右侧上传答案文件。</p>
        </el-card>
      </el-col>

      <el-col :span="12">
        <el-card shadow="never">
          <template #header>提交答案</template>
          <input ref="fileInput" type="file" style="display: none" @change="onFileChange" />
          <el-button type="primary" :loading="uploading" :disabled="!canUpload" @click="pickFile">
            选择文件上传
          </el-button>
          <p v-if="info.status === 'SUBMITTED'" class="hint ok">已交卷</p>
          <p v-else class="hint">支持 doc/docx/pdf/txt/zip/图片等；多次上传都会保留。</p>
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
  </div>
</template>

<style scoped>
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

.hint.ok {
  color: #67c23a;
}

.files-card {
  margin-top: 16px;
}
</style>
