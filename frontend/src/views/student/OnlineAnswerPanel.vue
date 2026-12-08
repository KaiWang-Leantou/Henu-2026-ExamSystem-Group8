<script setup lang="ts">
import { computed, onMounted, onUnmounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  saveAnswer,
  studentAnswers,
  studentPaper,
  submitPaper,
  type StudentExamInfo,
  type StudentQuestion
} from '@/api/student'

const props = defineProps<{
  info: StudentExamInfo
  expired: boolean
  onSubmitted: () => void
}>()

const loading = ref(false)
const questions = ref<StudentQuestion[]>([])
const answers = reactive<Record<number, string[]>>({})
const activeIndex = ref(0)
const saving = ref(false)
const savedAt = ref('')
const submitted = ref(false)

const timers = new Map<number, number>()

const current = computed<StudentQuestion | null>(() => questions.value[activeIndex.value] ?? null)
const answeredCount = computed(
  () => questions.value.filter((q) => (answers[q.questionId] || []).some((v) => v !== '')).length
)
const locked = computed(() => submitted.value || props.expired)

function isAnswered(q: StudentQuestion) {
  const v = answers[q.questionId] || []
  return v.some((x) => x !== '' && x !== undefined && x !== null)
}

function textValue(qid: number) {
  return (answers[qid] || [])[0] || ''
}

function optionsValue(qid: number) {
  return answers[qid] || []
}

function setText(qid: number, text: string) {
  answers[qid] = [text]
  scheduleSave(qid)
}

function setOptions(qid: number, values: string[]) {
  answers[qid] = values
  scheduleSave(qid)
}

function toggleOption(qid: number, optionId: string) {
  const q = questions.value.find((x) => x.questionId === qid)
  if (!q || locked.value) return
  if (q.qtype === 'SINGLE') {
    setOptions(qid, [optionId])
    return
  }
  const list = [...(answers[qid] || [])]
  const idx = list.indexOf(optionId)
  if (idx >= 0) list.splice(idx, 1)
  else list.push(optionId)
  setOptions(qid, list)
}

function scheduleSave(qid: number) {
  if (locked.value) return
  const old = timers.get(qid)
  if (old) window.clearTimeout(old)
  const timer = window.setTimeout(() => {
    timers.delete(qid)
    doSave(qid)
  }, 800)
  timers.set(qid, timer)
}

async function doSave(qid: number) {
  saving.value = true
  try {
    await saveAnswer(qid, answers[qid] || [])
    const d = new Date()
    savedAt.value = `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}:${String(d.getSeconds()).padStart(2, '0')}`
  } catch (e) {
    ElMessage.error(`保存失败：${(e as Error).message}`)
  } finally {
    saving.value = false
  }
}

async function load() {
  loading.value = true
  try {
    const [paper, saved] = await Promise.all([studentPaper(), studentAnswers()])
    questions.value = paper.items
    Object.entries(saved.answers || {}).forEach(([qid, list]) => {
      answers[Number(qid)] = list
    })
    submitted.value = props.info.status === 'SUBMITTED'
  } catch (e) {
    ElMessage.error((e as Error).message)
  } finally {
    loading.value = false
  }
}

async function submit() {
  const unanswered = questions.value.length - answeredCount.value
  const tip =
    unanswered > 0
      ? `还有 ${unanswered} 题未作答，确定交卷？交卷后不能再修改。`
      : '确定交卷？交卷后不能再修改。'
  try {
    await ElMessageBox.confirm(tip, '交卷确认', { type: 'warning' })
  } catch {
    return
  }
  try {
    const result = await submitPaper()
    submitted.value = true
    ElMessage.success(result.alreadySubmitted ? '已经交过卷了' : '交卷成功')
    props.onSubmitted()
  } catch (e) {
    ElMessage.error((e as Error).message)
  }
}

function go(index: number) {
  if (index >= 0 && index < questions.value.length) {
    activeIndex.value = index
  }
}

onMounted(load)
onUnmounted(() => {
  timers.forEach((t) => window.clearTimeout(t))
})
</script>

<template>
  <div v-loading="loading" class="answer-wrap">
    <el-alert
      v-if="submitted"
      type="success"
      :closable="false"
      show-icon
      title="已交卷，答案不能再修改"
      class="mb"
    />
    <el-alert
      v-else-if="expired"
      type="warning"
      :closable="false"
      show-icon
      title="考试时间已结束，已停止作答"
      class="mb"
    />

    <el-row :gutter="16">
      <el-col :span="17">
        <el-card v-if="current" shadow="never" class="q-card">
          <template #header>
            <div class="q-head">
              <span>第 {{ activeIndex + 1 }} / {{ questions.length }} 题</span>
              <span class="q-meta">
                <el-tag size="small">{{ current.typeLabel }}</el-tag>
                <el-tag size="small" type="warning" class="ml">{{ current.score }} 分</el-tag>
              </span>
            </div>
          </template>

          <p class="stem">{{ current.stem }}</p>

          <!-- 单选 -->
          <el-radio-group
            v-if="current.qtype === 'SINGLE'"
            :model-value="optionsValue(current.questionId)[0]"
            :disabled="locked"
            class="opts"
            @change="(v: string | number | boolean) => setOptions(current!.questionId, [String(v)])"
          >
            <el-radio
              v-for="(opt, idx) in current.options"
              :key="opt.id"
              :label="opt.id"
              class="opt"
            >
              {{ String.fromCharCode(65 + idx) }}. {{ opt.text }}
            </el-radio>
          </el-radio-group>

          <!-- 多选 -->
          <div v-else-if="current.qtype === 'MULTIPLE'" class="opts">
            <div v-for="(opt, idx) in current.options" :key="opt.id" class="opt">
              <el-checkbox
                :model-value="optionsValue(current.questionId).includes(opt.id)"
                :disabled="locked"
                @change="toggleOption(current!.questionId, opt.id)"
              >
                {{ String.fromCharCode(65 + idx) }}. {{ opt.text }}
              </el-checkbox>
            </div>
          </div>

          <!-- 判断 -->
          <el-radio-group
            v-else-if="current.qtype === 'JUDGE'"
            :model-value="optionsValue(current.questionId)[0]"
            :disabled="locked"
            @change="(v: string | number | boolean) => setOptions(current!.questionId, [String(v)])"
          >
            <el-radio label="true">正确</el-radio>
            <el-radio label="false">错误</el-radio>
          </el-radio-group>

          <!-- 填空 -->
          <el-input
            v-else-if="current.qtype === 'FILL'"
            :model-value="textValue(current.questionId)"
            :disabled="locked"
            placeholder="请输入答案"
            @update:model-value="(v: string) => setText(current!.questionId, v)"
          />

          <!-- 简答 / 论述 -->
          <el-input
            v-else
            :model-value="textValue(current.questionId)"
            :disabled="locked"
            type="textarea"
            :rows="8"
            placeholder="请输入你的答案"
            @update:model-value="(v: string) => setText(current!.questionId, v)"
          />

          <div class="q-footer">
            <el-button :disabled="activeIndex === 0" @click="go(activeIndex - 1)">上一题</el-button>
            <el-button
              :disabled="activeIndex >= questions.length - 1"
              type="primary"
              @click="go(activeIndex + 1)"
            >
              下一题
            </el-button>
            <span class="save-state">
              <template v-if="saving">保存中…</template>
              <template v-else-if="savedAt">已保存 {{ savedAt }}</template>
            </span>
          </div>
        </el-card>
      </el-col>

      <el-col :span="7">
        <el-card shadow="never">
          <template #header>
            <div class="card-head">
              <span>答题卡</span>
              <span class="muted">已答 {{ answeredCount }} / {{ questions.length }}</span>
            </div>
          </template>

          <div class="cards">
            <button
              v-for="(q, idx) in questions"
              :key="q.questionId"
              type="button"
              class="card-item"
              :class="{ done: isAnswered(q), active: idx === activeIndex }"
              @click="go(idx)"
            >
              {{ idx + 1 }}
            </button>
          </div>

          <el-button
            type="danger"
            class="submit-btn"
            :disabled="submitted || expired"
            @click="submit"
          >
            {{ submitted ? '已交卷' : '交卷' }}
          </el-button>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<style scoped>
.answer-wrap {
  min-height: 300px;
}

.mb {
  margin-bottom: 16px;
}

.q-card {
  min-height: 420px;
}

.q-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.q-meta .ml {
  margin-left: 6px;
}

.stem {
  font-size: 15px;
  line-height: 1.7;
  margin: 4px 0 18px;
  white-space: pre-wrap;
}

.opts {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.opt {
  margin-right: 0;
  white-space: normal;
  height: auto;
  align-items: flex-start;
}

.q-footer {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 28px;
}

.save-state {
  margin-left: auto;
  color: var(--exam-light);
  font-size: 12px;
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.muted {
  color: var(--exam-light);
  font-size: 12px;
}

.cards {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 8px;
}

.card-item {
  height: 34px;
  border: 1px solid var(--exam-line);
  border-radius: 6px;
  background: #fff;
  cursor: pointer;
  font-size: 13px;
  color: var(--exam-muted);
}

.card-item.done {
  background: #ecf5ff;
  border-color: #a0cfff;
  color: #2f6fed;
}

.card-item.active {
  border-color: var(--exam-navy);
  box-shadow: 0 0 0 2px rgba(47, 59, 82, 0.15);
  font-weight: 600;
}

.submit-btn {
  width: 100%;
  margin-top: 18px;
}
</style>
