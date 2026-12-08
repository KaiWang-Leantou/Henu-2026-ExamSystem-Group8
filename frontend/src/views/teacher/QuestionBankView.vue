<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  QUESTION_TYPES,
  questionCreate,
  questionDelete,
  questionPage,
  questionUpdate,
  type QType,
  type QuestionVO
} from '@/api/question'

const loading = ref(false)
const list = ref<QuestionVO[]>([])
const total = ref(0)
const query = reactive({ page: 1, size: 20, qtype: '', keyword: '' })

const dialogVisible = ref(false)
const editingId = ref<number | null>(null)
const formRef = ref()

const form = reactive({
  qtype: 'SINGLE' as QType,
  stem: '',
  options: ['', ''],
  letterAnswers: [] as string[],
  judgeValue: 'true',
  fillAnswer: '',
  score: 5,
  knowledge: '',
  difficulty: 3
})

const rules = {
  stem: [{ required: true, message: '请输入题干', trigger: 'blur' }],
  score: [{ required: true, message: '请输入分值', trigger: 'blur' }]
}

const isChoice = computed(() => form.qtype === 'SINGLE' || form.qtype === 'MULTIPLE')
const isJudge = computed(() => form.qtype === 'JUDGE')
const isFill = computed(() => form.qtype === 'FILL')
const isSubjective = computed(() => form.qtype === 'SHORT' || form.qtype === 'ESSAY')

const LETTERS = ['A', 'B', 'C', 'D', 'E', 'F', 'G', 'H']

async function load() {
  loading.value = true
  try {
    const result = await questionPage({
      page: query.page,
      size: query.size,
      qtype: query.qtype || undefined,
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

function resetForm() {
  form.qtype = 'SINGLE'
  form.stem = ''
  form.options = ['', '']
  form.letterAnswers = []
  form.judgeValue = 'true'
  form.fillAnswer = ''
  form.score = 5
  form.knowledge = ''
  form.difficulty = 3
}

function openCreate() {
  editingId.value = null
  resetForm()
  dialogVisible.value = true
}

function openEdit(row: QuestionVO) {
  editingId.value = row.id
  form.qtype = row.qtype
  form.stem = row.stem
  form.options = row.options.length ? row.options.map((o) => o.text) : ['', '']
  form.score = Number(row.score)
  form.knowledge = row.knowledge || ''
  form.difficulty = row.difficulty || 3
  form.fillAnswer = row.qtype === 'FILL' ? row.answers.join('|') : ''
  form.letterAnswers = []
  form.judgeValue = row.qtype === 'JUDGE' ? row.answers[0] || 'true' : 'true'
  if (row.qtype === 'SINGLE' || row.qtype === 'MULTIPLE') {
    form.letterAnswers = row.answers
      .map((id) => {
        const idx = row.options.findIndex((o) => o.id === id)
        return idx >= 0 ? LETTERS[idx] : ''
      })
      .filter(Boolean)
  }
  dialogVisible.value = true
}

function addOption() {
  if (form.options.length >= LETTERS.length) return
  form.options.push('')
}

function removeOption(index: number) {
  if (form.options.length <= 2) {
    ElMessage.warning('至少保留 2 个选项')
    return
  }
  form.options.splice(index, 1)
  form.letterAnswers = []
}

function toggleAnswer(letter: string) {
  if (form.qtype === 'SINGLE') {
    form.letterAnswers = [letter]
    return
  }
  const idx = form.letterAnswers.indexOf(letter)
  if (idx >= 0) form.letterAnswers.splice(idx, 1)
  else form.letterAnswers.push(letter)
}

function buildPayload() {
  const payload: Record<string, unknown> = {
    qtype: form.qtype,
    stem: form.stem.trim(),
    score: form.score,
    knowledge: form.knowledge || undefined,
    difficulty: form.difficulty
  }
  if (isChoice.value) {
    payload.options = form.options.map((o) => o.trim())
    payload.answers = form.letterAnswers
  } else if (isJudge.value) {
    payload.answers = [form.judgeValue]
  } else if (isFill.value) {
    payload.answers = [form.fillAnswer.trim()]
  }
  return payload
}

async function submit() {
  try {
    await formRef.value?.validate()
  } catch {
    return
  }
  if (isChoice.value) {
    if (form.options.some((o) => !o.trim())) {
      ElMessage.warning('选项内容不能为空')
      return
    }
    if (form.letterAnswers.length === 0) {
      ElMessage.warning('请设置正确答案')
      return
    }
  }
  if (isFill.value && !form.fillAnswer.trim()) {
    ElMessage.warning('请设置填空答案')
    return
  }
  try {
    const payload = buildPayload() as never
    if (editingId.value == null) {
      await questionCreate(payload)
      ElMessage.success('题目已加入题库')
    } else {
      await questionUpdate(editingId.value, payload)
      ElMessage.success('已保存')
    }
    dialogVisible.value = false
    await load()
  } catch (e) {
    ElMessage.error((e as Error).message)
  }
}

async function remove(row: QuestionVO) {
  try {
    await ElMessageBox.confirm('删除这道题？', '删除', { type: 'warning' })
  } catch {
    return
  }
  try {
    await questionDelete(row.id)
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
          <el-select v-model="query.qtype" style="width: 130px" @change="query.page = 1; load()">
            <el-option label="全部题型" value="" />
            <el-option
              v-for="t in QUESTION_TYPES"
              :key="t.value"
              :label="t.label"
              :value="t.value"
            />
          </el-select>
          <el-input
            v-model="query.keyword"
            placeholder="按题干搜索"
            clearable
            style="width: 220px"
            @keyup.enter="query.page = 1; load()"
            @clear="query.page = 1; load()"
          />
          <el-button @click="query.page = 1; load()">查询</el-button>
        </div>
        <el-button type="primary" @click="openCreate">新建题目</el-button>
      </div>

      <el-table v-loading="loading" :data="list" border stripe>
        <el-table-column prop="qtype" label="题型" width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="row.qtype === 'SHORT' || row.qtype === 'ESSAY' ? 'warning' : ''">
              {{ row.typeLabel }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="stem" label="题干" min-width="260" show-overflow-tooltip />
        <el-table-column prop="score" label="分值" width="80" />
        <el-table-column prop="knowledge" label="知识点" width="130" />
        <el-table-column prop="difficulty" label="难度" width="80" />
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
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
      :title="editingId == null ? '新建题目' : '编辑题目'"
      width="680px"
      top="6vh"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="题型">
          <el-select v-model="form.qtype" style="width: 180px">
            <el-option
              v-for="t in QUESTION_TYPES"
              :key="t.value"
              :label="t.label"
              :value="t.value"
            />
          </el-select>
          <span class="hint">
            {{ isSubjective ? '主观题需人工批阅' : '客观题可自动判分' }}
          </span>
        </el-form-item>

        <el-form-item label="题干" prop="stem">
          <el-input v-model="form.stem" type="textarea" :rows="3" placeholder="请输入题目内容" />
        </el-form-item>

        <el-form-item v-if="isChoice" label="选项">
          <div class="options">
            <div v-for="(opt, idx) in form.options" :key="idx" class="option-row">
              <span class="letter">{{ LETTERS[idx] }}</span>
              <el-input v-model="form.options[idx]" placeholder="选项内容" />
              <el-checkbox
                v-if="form.qtype === 'MULTIPLE'"
                :model-value="form.letterAnswers.includes(LETTERS[idx])"
                @change="toggleAnswer(LETTERS[idx])"
              >
                正确
              </el-checkbox>
              <el-radio
                v-else
                :model-value="form.letterAnswers[0]"
                :label="LETTERS[idx]"
                @change="toggleAnswer(LETTERS[idx])"
              >
                正确
              </el-radio>
              <el-button link type="danger" @click="removeOption(idx)">删</el-button>
            </div>
            <el-button size="small" @click="addOption">添加选项</el-button>
          </div>
        </el-form-item>

        <el-form-item v-if="isJudge" label="答案">
          <el-radio-group v-model="form.judgeValue">
            <el-radio label="true">正确</el-radio>
            <el-radio label="false">错误</el-radio>
          </el-radio-group>
        </el-form-item>

        <el-form-item v-if="isFill" label="答案">
          <el-input v-model="form.fillAnswer" placeholder="多个可接受答案用 | 分隔，如 TCP/IP|TCP" />
        </el-form-item>

        <el-form-item v-if="isSubjective" label="答案">
          <span class="hint">主观题不设标准答案，考试结束后由教师批阅</span>
        </el-form-item>

        <el-form-item label="分值" prop="score">
          <el-input-number v-model="form.score" :min="0.5" :max="100" :step="0.5" />
        </el-form-item>
        <el-form-item label="知识点">
          <el-input v-model="form.knowledge" placeholder="可选，如 操作系统" />
        </el-form-item>
        <el-form-item label="难度">
          <el-rate v-model="form.difficulty" :max="5" />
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

.options {
  display: flex;
  flex-direction: column;
  gap: 8px;
  width: 100%;
}

.option-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.letter {
  width: 22px;
  text-align: center;
  font-weight: 600;
  color: var(--exam-muted);
}

.hint {
  margin-left: 10px;
  color: var(--exam-light);
  font-size: 12px;
}
</style>
