<script setup lang="ts">
import { onMounted, onUnmounted, ref, shallowRef, watch } from 'vue'
import * as echarts from 'echarts/core'
import { BarChart, LineChart } from 'echarts/charts'
import {
  GridComponent,
  LegendComponent,
  TooltipComponent
} from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import type { EChartsType } from 'echarts/core'

echarts.use([BarChart, LineChart, GridComponent, LegendComponent, TooltipComponent, CanvasRenderer])
import { ElMessage } from 'element-plus'
import { dashboard, type DashboardData } from '@/api/dashboard'

const loading = ref(false)
const data = ref<DashboardData | null>(null)
const days = ref(7)
const sclass = ref('')

const trendRef = ref<HTMLDivElement | null>(null)
const distRef = ref<HTMLDivElement | null>(null)
const classRef = ref<HTMLDivElement | null>(null)
const trendChart = shallowRef<EChartsType | null>(null)
const distChart = shallowRef<EChartsType | null>(null)
const classChart = shallowRef<EChartsType | null>(null)

const STATUS_LABEL: Record<string, string> = {
  DRAFT: '草稿',
  READY: '已就绪',
  RUNNING: '进行中',
  FINISHED: '已结束',
  GRADING: '批阅中',
  DONE: '已完成',
  ARCHIVED: '已归档'
}
const MODE_LABEL: Record<string, string> = {
  ONLINE: '在线',
  FILE: '文件',
  HYBRID: '混合'
}

async function load() {
  loading.value = true
  try {
    data.value = await dashboard({ days: days.value, sclass: sclass.value || undefined })
    render()
  } catch (e) {
    ElMessage.error((e as Error).message)
  } finally {
    loading.value = false
  }
}

function render() {
  if (!data.value) return
  // 等 DOM 更新后再画
  setTimeout(() => {
    drawTrend()
    drawDist()
    drawClass()
  }, 0)
}

function drawTrend() {
  if (!trendRef.value) return
  if (!trendChart.value) {
    trendChart.value = echarts.init(trendRef.value)
  }
  const list = data.value?.trend || []
  trendChart.value.setOption(
    {
      tooltip: { trigger: 'axis' },
      legend: { data: ['考试场次', '参与人次'], top: 0 },
      grid: { left: 40, right: 40, top: 40, bottom: 30 },
      xAxis: { type: 'category', data: list.map((i) => i.date) },
      yAxis: [
        { type: 'value', name: '场次', minInterval: 1 },
        { type: 'value', name: '人次', minInterval: 1 }
      ],
      series: [
        {
          name: '考试场次',
          type: 'line',
          smooth: true,
          areaStyle: { opacity: 0.12 },
          data: list.map((i) => i.exams)
        },
        {
          name: '参与人次',
          type: 'bar',
          yAxisIndex: 1,
          barWidth: 14,
          itemStyle: { borderRadius: [4, 4, 0, 0] },
          data: list.map((i) => i.students)
        }
      ]
    },
    true
  )
}

function drawDist() {
  if (!distRef.value) return
  if (!distChart.value) {
    distChart.value = echarts.init(distRef.value)
  }
  const list = data.value?.distribution || []
  distChart.value.setOption(
    {
      tooltip: { trigger: 'axis' },
      grid: { left: 40, right: 20, top: 30, bottom: 30 },
      xAxis: { type: 'category', data: list.map((i) => i.range) },
      yAxis: { type: 'value', minInterval: 1 },
      series: [
        {
          type: 'bar',
          barWidth: '46%',
          itemStyle: {
            borderRadius: [6, 6, 0, 0],
            color: (params: { dataIndex: number }) =>
              ['#f56c6c', '#e6a23c', '#409eff', '#67c23a', '#67c23a'][params.dataIndex]
          },
          data: list.map((i) => i.count)
        }
      ]
    },
    true
  )
}

function drawClass() {
  if (!classRef.value) return
  if (!classChart.value) {
    classChart.value = echarts.init(classRef.value)
  }
  const list = [...(data.value?.classAvg || [])].reverse()
  classChart.value.setOption(
    {
      tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
      grid: { left: 90, right: 40, top: 20, bottom: 30 },
      xAxis: { type: 'value', max: 100 },
      yAxis: { type: 'category', data: list.map((i) => i.sclass) },
      series: [
        {
          type: 'bar',
          barWidth: '55%',
          label: { show: true, position: 'right', formatter: '{c}' },
          itemStyle: { borderRadius: [0, 6, 6, 0], color: '#2f6fed' },
          data: list.map((i) => i.avg)
        }
      ]
    },
    true
  )
}

function onResize() {
  trendChart.value?.resize()
  distChart.value?.resize()
  classChart.value?.resize()
}

watch([days, sclass], load)

onMounted(() => {
  load()
  window.addEventListener('resize', onResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', onResize)
  trendChart.value?.dispose()
  distChart.value?.dispose()
  classChart.value?.dispose()
})
</script>

<template>
  <div v-loading="loading" class="dashboard">
    <el-card shadow="never" class="filter-card">
      <div class="filters">
        <span class="label">时间范围</span>
        <el-radio-group v-model="days">
          <el-radio-button :label="7">近 7 天</el-radio-button>
          <el-radio-button :label="30">近 30 天</el-radio-button>
          <el-radio-button :label="0">全部</el-radio-button>
        </el-radio-group>

        <span class="label ml">班级</span>
        <el-select v-model="sclass" placeholder="全部班级" clearable style="width: 180px">
          <el-option label="全部班级" value="" />
          <el-option v-for="c in data?.classes || []" :key="c" :label="c" :value="c" />
        </el-select>

        <el-button type="primary" plain @click="load">刷新</el-button>
        <span class="tip">统计口径：按「考生-考试」人次统计；平均分按各场满分折合百分制</span>
      </div>
    </el-card>

    <el-row :gutter="14" class="cards">
      <el-col :span="6">
        <el-card shadow="never" class="metric">
          <div class="metric-value">{{ data?.summary.examCount ?? 0 }}</div>
          <div class="metric-label">考试场次</div>
          <div class="metric-sub">进行中 {{ data?.summary.runningCount ?? 0 }}</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="never" class="metric">
          <div class="metric-value">{{ data?.summary.participantCount ?? 0 }}</div>
          <div class="metric-label">参与人次</div>
          <div class="metric-sub">已交卷 {{ data?.summary.submittedCount ?? 0 }}</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="never" class="metric">
          <div class="metric-value">{{ data?.summary.submitRate ?? 0 }}%</div>
          <div class="metric-label">交卷率</div>
          <div class="metric-sub">待批阅 {{ data?.summary.pendingCount ?? 0 }} 场</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="never" class="metric">
          <div class="metric-value">{{ data?.summary.avgScore ?? 0 }}</div>
          <div class="metric-label">平均分</div>
          <div class="metric-sub">及格率 {{ data?.summary.passRate ?? 0 }}%</div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="14">
      <el-col :span="24">
        <el-card shadow="never" class="chart-card">
          <template #header>考试趋势</template>
          <div ref="trendRef" class="chart"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="14">
      <el-col :span="12">
        <el-card shadow="never" class="chart-card">
          <template #header>成绩分布（折合百分制）</template>
          <div ref="distRef" class="chart"></div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="never" class="chart-card">
          <template #header>班级平均分（前 10）</template>
          <div ref="classRef" class="chart"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never">
      <template #header>最近考试</template>
      <el-table :data="data?.recent || []" border stripe empty-text="暂无考试">
        <el-table-column prop="title" label="考试名称" min-width="200" />
        <el-table-column label="模式" width="90">
          <template #default="{ row }">{{ MODE_LABEL[row.mode] || row.mode }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="row.status === 'RUNNING' ? 'success' : 'info'">
              {{ STATUS_LABEL[row.status] || row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="studentCount" label="考生数" width="90" />
        <el-table-column prop="startTime" label="开始时间" width="180" />
      </el-table>
    </el-card>
  </div>
</template>

<style scoped>
.dashboard {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.filter-card {
  padding: 4px 0;
}

.filters {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.label {
  font-size: 13px;
  color: var(--exam-muted);
}

.ml {
  margin-left: 10px;
}

.tip {
  margin-left: auto;
  font-size: 12px;
  color: var(--exam-light);
}

.cards {
  margin-bottom: 0;
}

.metric {
  text-align: center;
}

.metric-value {
  font-size: 30px;
  font-weight: 700;
  color: var(--exam-navy);
  line-height: 1.2;
}

.metric-label {
  margin-top: 4px;
  font-size: 13px;
  color: var(--exam-muted);
}

.metric-sub {
  margin-top: 6px;
  font-size: 12px;
  color: var(--exam-light);
}

.chart-card :deep(.el-card__body) {
  padding: 8px 12px 12px;
}

.chart {
  width: 100%;
  height: 300px;
}
</style>
