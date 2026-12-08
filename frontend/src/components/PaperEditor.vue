<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  paperAddFromBank,
  paperList,
  paperMove,
  paperRemoveItem,
  paperUpdateItem,
  questionPage,
  type PaperItemVO,
  type QuestionVO
} from '@/api/question'

const props = defineProps<{ examId: number; editable: boolean }>()

const loading = ref(false)
const items = ref<PaperItemVO[]>([])
const totalScore = ref(0)

const pickVisible = ref(false)
const bankLoading = ref(false)
const bankList = ref<QuestionVO[]>([])
const bankQuery = reactive({ page: 1, size: 10, keyword: '' })
const bankTotal = ref(0)
const selected = ref<QuestionVO[]>([])

const chosenIds = computed(() => new Set(items.value.map((i) => i.questionId)))

async function load() {
  loading.value = true
  try {
    const data = await paperList(props.examId)
    items.value = data.items
    totalScore.value = Number(data.totalScore)
  } catch (e) {
    ElMessage.error((e as Error).message)
  } finally {
    loading.value = false
  }
}

async function loadBank() {
  bankLoading.value = true
  try {
    const result = await questionPage({
      page: bankQuery.page,
      size: bankQuery.size,
      keyword: bankQuery.keyword || undefined
    })
    bankList.value = result.records.filter((q) => !chosenIds.value.has(q.id))
    bankTotal.value = result.total
  } catch (e) {
    ElMessage.error((e as Error).message)
  } finally {
    bankLoading.value = false
  }
}

function openPick() {
  selected.value = []
  pickVisible.value = true
  loadBank()
}

async function confirmPick() {
  if (selected.value.length === 0) {
    ElMessage.warning('请先选择题目')
    return
  }
  let ok = 0
  for (const q of selected.value) {
    try {
      await paperAddFromBank(props.examId, q.id)
      ok++
    } catch (e) {
      ElMessage.warning(`${q.stem.slice(0, 12)}… 加入失败：${(e as Error).message}`)
    }
  }
  ElMessage.success(`已加入 ${ok} 道题`)
  pickVisible.value = false
  await load()
}

async function changeScore(item: PaperItemVO) {
  try {
    const { value } = await ElMessageBox.prompt('修改本题分值', '调整分值', {
      inputValue: String(item.score),
      inputPattern: /^\d+(\.\d+)?$/,
      inputErrorMessage: '请输入数字'
    })
    await paperUpdateItem(props.examId, item.itemId, { score: Number(value) })
    ElMessage.success('已保存')
    await load()
  } catch (e) {
    if (e instanceof Error) ElMessage.error(e.message)
  }
}

async function move(item: PaperItemVO, direction: 'up' | 'down') {
  try {
    await paperMove(props.examId, item.itemId, direction)
    await load()
  } catch (e) {
    ElMessage.error((e as Error).message)
  }
}

async function remove(item: PaperItemVO) {
  try {
    await ElMessageBox.confirm('从试卷中移除这道题？', '移除', { type: 'warning' })
  } catch {
    return
  }
  try {
    await paperRemoveItem(props.examId, item.itemId)
    ElMessage.success('已移除')
    await load()
  } catch (e) {
    ElMessage.error((e as Error).message)
  }
}

function answerText(item: PaperItemVO) {
  if (item.qtype === 'SINGLE' || item.qtype === 'MULTIPLE') {
    return item.answers
      .map((id) => {
        const idx = item.options.findIndex((o) => o.id === id)
        return idx >= 0 ? String.fromCharCode(65 + idx) : id
      })
      .join('、')
  }
  if (item.qtype === 'JUDGE') return item.answers[0] === 'true' ? '正确' : '错误'
  if (item.qtype === 'FILL') return item.answers[0] || ''
  return '（人工批阅）'
}

defineExpose({ load })
onMounted(load)
</script>

<template>
  <div>
    <div class="paper-head">
      <div>
        <el-tag type="success">共 {{ items.length }} 题</el-tag>
        <el-tag class="ml" type="warning">总分 {{ totalScore }}</el-tag>
      </div>
      <div>
        <el-button size="small" @click="load">刷新</el-button>
        <el-button v-if="editable" type="primary" size="small" @click="openPick">
          从题库选题
        </el-button>
      </div>
    </div>

    <el-table v-loading="loading" :data="items" border stripe empty-text="还没有题目，点右上角从题库选题">
      <el-table-column label="序号" width="70">
        <template #default="{ $index }">{{ $index + 1 }}</template>
      </el-table-column>
      <el-table-column prop="typeLabel" label="题型" width="100" />
      <el-table-column prop="stem" label="题干" min-width="260" show-overflow-tooltip />
      <el-table-column label="答案" width="140" show-overflow-tooltip>
        <template #default="{ row }">{{ answerText(row) }}</template>
      </el-table-column>
      <el-table-column prop="score" label="分值" width="90" />
      <el-table-column label="操作" width="240" fixed="right">
        <template #default="{ row, $index }">
          <template v-if="editable">
            <el-button link type="primary" :disabled="$index === 0" @click="move(row, 'up')">
              上移
            </el-button>
            <el-button
              link
              type="primary"
              :disabled="$index === items.length - 1"
              @click="move(row, 'down')"
            >
              下移
            </el-button>
            <el-button link type="warning" @click="changeScore(row)">改分</el-button>
            <el-button link type="danger" @click="remove(row)">移除</el-button>
          </template>
          <span v-else class="muted">—</span>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="pickVisible" title="从题库选题" width="760px" top="6vh">
      <div class="pick-toolbar">
        <el-input
          v-model="bankQuery.keyword"
          placeholder="按题干搜索"
          clearable
          style="width: 240px"
          @keyup.enter="bankQuery.page = 1; loadBank()"
          @clear="bankQuery.page = 1; loadBank()"
        />
        <el-button @click="bankQuery.page = 1; loadBank()">查询</el-button>
        <span class="muted">已选 {{ selected.length }} 道</span>
      </div>

      <el-table
        v-loading="bankLoading"
        :data="bankList"
        border
        height="380"
        row-key="id"
        @selection-change="(rows: QuestionVO[]) => (selected = rows)"
      >
        <el-table-column type="selection" width="46" />
        <el-table-column prop="typeLabel" label="题型" width="100" />
        <el-table-column prop="stem" label="题干" min-width="260" show-overflow-tooltip />
        <el-table-column prop="score" label="分值" width="80" />
        <el-table-column prop="knowledge" label="知识点" width="120" />
      </el-table>

      <el-pagination
        v-model:current-page="bankQuery.page"
        v-model:page-size="bankQuery.size"
        class="pager"
        layout="total, prev, pager, next"
        :total="bankTotal"
        @change="loadBank"
      />

      <template #footer>
        <el-button @click="pickVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmPick">加入试卷</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.paper-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.ml {
  margin-left: 8px;
}

.pick-toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
}

.pager {
  margin-top: 12px;
  justify-content: flex-end;
}

.muted {
  color: var(--exam-light);
  font-size: 12px;
}
</style>
