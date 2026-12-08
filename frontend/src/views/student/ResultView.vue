<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { studentResult } from '@/api/grading'

const loading = ref(false)
const error = ref('')
const data = ref<Awaited<ReturnType<typeof studentResult>> | null>(null)

async function load() {
  loading.value = true
  error.value = ''
  try {
    data.value = await studentResult()
  } catch (e) {
    error.value = (e as Error).message
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="result-page">
    <el-card v-loading="loading" shadow="never" class="card">
      <template #header>我的成绩</template>

      <el-alert
        v-if="error"
        type="info"
        :closable="false"
        show-icon
        :title="error"
        description="成绩由监考教师批阅完成后发布。"
      />

      <template v-else-if="data">
        <div class="score-box">
          <div class="big">{{ data.totalScore ?? 0 }}</div>
          <div v-if="data.fullScore > 0" class="sub">满分 {{ data.fullScore }}</div>
          <div v-else class="sub">总分</div>
        </div>
        <el-descriptions :column="1" border class="info">
          <el-descriptions-item label="考试">{{ data.title }}</el-descriptions-item>
          <el-descriptions-item label="学号">{{ data.sno }}</el-descriptions-item>
          <el-descriptions-item label="姓名">{{ data.sname }}</el-descriptions-item>
          <el-descriptions-item label="交卷时间">{{ data.submittedAt || '未交卷' }}</el-descriptions-item>
        </el-descriptions>
      </template>

      <el-skeleton v-else :rows="4" animated />
    </el-card>
  </div>
</template>

<style scoped>
.result-page {
  max-width: 720px;
  margin: 0 auto;
  padding: 32px 16px;
}

.card {
  min-height: 240px;
}

.score-box {
  text-align: center;
  padding: 12px 0 24px;
}

.big {
  font-size: 54px;
  font-weight: 700;
  color: #2f6fed;
  line-height: 1.1;
}

.sub {
  margin-top: 6px;
  color: var(--exam-muted);
  font-size: 13px;
}

.info {
  margin-top: 8px;
}
</style>
