<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  autoGrade,
  gradeOne,
  pendingList,
  publish,
  scores,
  setTotalScore,
  type PendingRow,
  type ScoreRow
} from '@/api/grading'
import type { ExamVO } from '@/api/teacher'

const props = defineProps<{ examId: number; exam: ExamVO | null; editable: boolean }>()

const loading = ref(false)
const working = ref(false)
const pending = ref<PendingRow[]>([])
const scoreRows = ref<ScoreRow[]>([])
const fullScore = ref(0)
const published = ref(false)

const innerTab = ref('scores')
const loadError = ref('')
const draft = reactive<Record<string, string>>({})
const totalDraft = reactive<Record<number, string>>({})

const isFileMode = computed(() => props.exam?.mode === 'FILE')

watch(
  () => props.exam,
  (e) => {
    if (e) {
      innerTab.value = e.mode === 'FILE' ? 'scores' : 'grade'
    }
  },
  { immediate: true }
)
const canGrade = computed(
  () => props.exam?.status === 'FINISHED' || props.exam?.status === 'GRADING' || props.exam?.status === 'DONE'
)

async function load() {
  loading.value = true
  loadError.value = ''
  try {
    const data = await scores(props.examId)
    scoreRows.value = data.rows
    fullScore.value = Number(data.meta.fullScore)
    published.value = data.meta.published
    data.rows.forEach((r) => {
      totalDraft[r.studentId] = String(r.totalScore ?? 0)
    })
    if (!isFileMode.value) {
      pending.value = await pendingList(props.examId)
    } else {
      pending.value = []
    }
  } catch (e) {
    const msg = (e as Error).message
    if (msg.includes('结束')) {
      loadError.value = msg
      scoreRows.value = []
      pending.value = []
    } else {
      ElMessage.error(msg)
    }
  } finally {
    loading.value = false
  }
}

async function runAuto() {
  working.value = true
  try {
    const result = await autoGrade(props.examId)
    ElMessage.success(`已判 ${result.gradedItems} 条客观题，待人工 ${result.pending} 份`)
    await load()
  } catch (e) {
    ElMessage.error((e as Error).message)
  } finally {
    working.value = false
  }
}

async function saveOne(row: PendingRow) {
  const key = `${row.studentId}_${row.questionId}`
  const value = Number(draft[key])
  if (Number.isNaN(value) || value < 0) {
    ElMessage.warning('请输入有效分数')
    return
  }
  working.value = true
  try {
    await gradeOne(props.examId, row.studentId, row.questionId, value)
    ElMessage.success('已保存')
    await load()
  } catch (e) {
    ElMessage.error((e as Error).message)
  } finally {
    working.value = false
  }
}

async function saveTotal(row: ScoreRow) {
  const value = Number(totalDraft[row.studentId])
  if (Number.isNaN(value) || value < 0) {
    ElMessage.warning('请输入有效分数')
    return
  }
  working.value = true
  try {
    await setTotalScore(props.examId, row.studentId, value)
    ElMessage.success('已保存')
    await load()
  } catch (e) {
    ElMessage.error((e as Error).message)
  } finally {
    working.value = false
  }
}

async function doPublish() {
  try {
    await ElMessageBox.confirm('发布后学生即可查看成绩，确定发布？', '发布成绩', {
      type: 'warning'
    })
  } catch {
    return
  }
  working.value = true
  try {
    await publish(props.examId)
    ElMessage.success('成绩已发布')
    await load()
  } catch (e) {
    ElMessage.error((e as Error).message)
  } finally {
    working.value = false
  }
}

function exportScores(kind: "xlsx" | "csv") {
  const suffix = kind === "xlsx" ? "/scores/export.xlsx" : "/scores/export"
  window.location.href = `/api/teacher/exams/${props.examId}${suffix}`
}

function statusTag(r: ScoreRow) {
  if (r.status === 'SUBMITTED') return { type: 'success', text: '已交卷' }
  if (r.status === 'LOGGED_IN') return { type: 'warning', text: '已登录' }
  return { type: 'info', text: '未登录' }
}

onMounted(load)
defineExpose({ load })
</script>

<template>
  <div v-loading="loading">
    <el-alert
      v-if="loadError"
      type="info"
      :closable="false"
      show-icon
      :title="loadError"
      description="结束考试后即可录入分数、批阅主观题并发布成绩。"
      class="mb"
    />

    <el-alert
      v-if="!canGrade && !loadError"
      type="info"
      :closable="false"
      show-icon
      title="考试结束并交卷后才能判分"
      class="mb"
    />

    <el-alert
      v-if="published"
      type="success"
      :closable="false"
      show-icon
      title="成绩已发布，学生可以查看"
      class="mb"
    />

    <div class="toolbar">
      <div class="left">
        <el-tag type="warning">满分 {{ fullScore }}</el-tag>
        <el-tag v-if="!isFileMode" class="ml" type="info">
          待批阅 {{ pending.length }} 份
        </el-tag>
      </div>
      <div>
        <el-button v-if="!isFileMode" size="small" :loading="working" @click="runAuto">
          自动判客观题
        </el-button>
        <el-button size="small" @click="load">刷新</el-button>
        <el-dropdown trigger="click" @command="exportScores">
          <el-button size="small" type="primary" plain>
            导出成绩 <span class="caret">▾</span>
          </el-button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="xlsx">导出 Excel (.xlsx)</el-dropdown-item>
              <el-dropdown-item command="csv">导出 CSV (.csv)</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
        <el-button size="small" type="danger" :loading="working" @click="doPublish">
          发布成绩
        </el-button>
      </div>
    </div>

    <el-tabs v-model="innerTab">
      <el-tab-pane v-if="!isFileMode" label="主观题批阅" name="grade">
        <el-table :data="pending" border stripe empty-text="没有待批阅的作答">
          <el-table-column prop="sno" label="学号" width="130" />
          <el-table-column prop="sname" label="姓名" width="100" />
          <el-table-column prop="stem" label="题目" min-width="180" show-overflow-tooltip />
          <el-table-column prop="answer" label="学生作答" min-width="240" show-overflow-tooltip />
          <el-table-column label="满分" width="80">
            <template #default="{ row }">{{ row.maxScore }}</template>
          </el-table-column>
          <el-table-column label="打分" width="220">
            <template #default="{ row }">
              <el-input
                v-model="draft[`${row.studentId}_${row.questionId}`]"
                placeholder="分数"
                style="width: 110px"
              />
              <el-button
                link
                type="primary"
                class="ml"
                :loading="working"
                @click="saveOne(row)"
              >
                保存
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane :label="isFileMode ? '录入成绩' : '成绩单'" name="scores">
        <el-table :data="scoreRows" border stripe>
          <el-table-column prop="sno" label="学号" width="130" />
          <el-table-column prop="sname" label="姓名" width="100" />
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag size="small" :type="statusTag(row).type">{{ statusTag(row).text }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="得分" width="200">
            <template #default="{ row }">
              <template v-if="isFileMode && canGrade">
                <el-input
                  v-model="totalDraft[row.studentId]"
                  style="width: 110px"
                />
                <el-button
                  link
                  type="primary"
                  class="ml"
                  :loading="working"
                  @click="saveTotal(row)"
                >
                  保存
                </el-button>
              </template>
              <span v-else class="score">
                {{ row.totalScore }} <span class="muted">/ {{ fullScore }}</span>
              </span>
            </template>
          </el-table-column>
          <el-table-column prop="submittedAt" label="交卷时间" width="170" />
          <el-table-column prop="gradedAt" label="批阅时间" width="170" />
        </el-table>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.left {
  display: flex;
  align-items: center;
}

.ml {
  margin-left: 8px;
}

.mb {
  margin-bottom: 12px;
}

.score {
  font-weight: 600;
}

.muted {
  color: var(--exam-light);
  font-weight: 400;
  font-size: 12px;
}
</style>
