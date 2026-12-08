<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  currentExam,
  myFiles,
  type StudentExamInfo,
  type StudentFile
} from '@/api/student'
import FileModePanel from '@/views/student/FileModePanel.vue'
import OnlineAnswerPanel from '@/views/student/OnlineAnswerPanel.vue'

const router = useRouter()
const loading = ref(false)
const error = ref('')
const info = ref<StudentExamInfo | null>(null)
const files = ref<StudentFile[]>([])
const remain = ref(0)

let timer: number | undefined

const timeText = computed(() => {
  const s = Math.max(0, remain.value)
  const h = Math.floor(s / 3600)
  const m = Math.floor((s % 3600) / 60)
  const sec = s % 60
  return [h, m, sec].map((v) => String(v).padStart(2, '0')).join(':')
})

const expired = computed(() => remain.value <= 0)

const isFileMode = computed(() => info.value?.mode === 'FILE')

async function load() {
  loading.value = true
  error.value = ''
  try {
    info.value = await currentExam()
    remain.value = info.value.remainSeconds
    if (info.value.mode === 'FILE') {
      await loadFiles()
    }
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

function goResult() {
  router.push('/student/result')
}

async function refreshInfo() {
  try {
    info.value = await currentExam()
  } catch (e) {
    ElMessage.warning((e as Error).message)
  }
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
    >
      <el-button v-if="error.includes('已结束')" type="primary" size="small" @click="goResult">
        查看我的成绩
      </el-button>
    </el-alert>

    <template v-else-if="info">
      <el-card shadow="never" class="head-card">
        <div class="head">
          <div>
            <h2 class="title">{{ info.title }}</h2>
            <div class="meta">
              <span>学号 {{ info.sno }}</span>
              <span>姓名 {{ info.sname }}</span>
              <span v-if="info.seatNo">座位 {{ info.seatNo }}</span>
              <el-tag size="small" :type="isFileMode ? 'info' : 'success'">
                {{ isFileMode ? '文件收发' : '在线答题' }}
              </el-tag>
            </div>
          </div>
          <div class="countdown" :class="{ danger: remain < 300 }">
            <div class="countdown-label">剩余时间</div>
            <div class="countdown-value">{{ timeText }}</div>
          </div>
        </div>
      </el-card>

      <FileModePanel
        v-if="isFileMode"
        :info="info"
        :files="files"
        :expired="expired"
        :on-uploaded="async () => { await loadFiles(); await refreshInfo() }"
      />

      <OnlineAnswerPanel
        v-else
        :info="info"
        :expired="expired"
        :on-submitted="refreshInfo"
      />
    </template>

    <el-skeleton v-else-if="loading" :rows="6" animated />
  </div>
</template>

<style scoped>
.exam-page {
  max-width: 1180px;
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
  align-items: center;
  gap: 14px;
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
</style>
