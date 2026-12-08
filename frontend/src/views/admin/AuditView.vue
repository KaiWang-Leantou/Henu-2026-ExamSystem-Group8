<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { auditPage, type AuditLog } from '@/api/admin'

const loading = ref(false)
const list = ref<AuditLog[]>([])
const total = ref(0)
const query = reactive({ page: 1, size: 20, action: '' })

async function load() {
  loading.value = true
  try {
    const result = await auditPage({
      page: query.page,
      size: query.size,
      action: query.action || undefined
    })
    list.value = result.records
    total.value = result.total
  } catch (e) {
    ElMessage.error((e as Error).message)
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <el-card shadow="never">
    <div class="toolbar">
      <el-input
        v-model="query.action"
        placeholder="按动作过滤，如 TEACHER_CREATE"
        clearable
        style="width: 260px"
        @keyup.enter="query.page = 1; load()"
        @clear="query.page = 1; load()"
      />
      <el-button @click="query.page = 1; load()">查询</el-button>
    </div>

    <el-table v-loading="loading" :data="list" border stripe>
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="action" label="动作" width="180" />
      <el-table-column prop="target" label="对象" width="150" />
      <el-table-column prop="actorId" label="操作者" width="90" />
      <el-table-column prop="actorRole" label="角色" width="100" />
      <el-table-column prop="ip" label="IP" width="140" />
      <el-table-column prop="detail" label="详情" min-width="200" />
      <el-table-column prop="createdAt" label="时间" width="170" />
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
</template>

<style scoped>
.toolbar {
  display: flex;
  gap: 10px;
  margin-bottom: 14px;
}

.pager {
  margin-top: 14px;
  justify-content: flex-end;
}
</style>
