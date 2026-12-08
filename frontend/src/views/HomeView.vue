<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ping } from '@/api/auth'

const result = ref<Record<string, unknown> | null>(null)
const error = ref('')
const loading = ref(false)

async function refresh() {
  loading.value = true
  error.value = ''
  try {
    result.value = await ping()
  } catch (e) {
    error.value = (e as Error).message
  } finally {
    loading.value = false
  }
}

onMounted(refresh)
</script>

<template>
  <div class="home-page">
    <el-card class="home-card" shadow="never">
      <template #header>
        <div class="home-header">
          <span>前后端联通自检</span>
          <el-button size="small" :loading="loading" @click="refresh">重新检测</el-button>
        </div>
      </template>

      <el-alert
        v-if="error"
        type="error"
        :closable="false"
        show-icon
        :title="'调用 /api/ping 失败：' + error"
        description="请确认后端已在 8080 端口启动（mvn spring-boot:run）。"
      />

      <el-descriptions v-else-if="result" :column="1" border>
        <el-descriptions-item label="后端应用">{{ result.app }}</el-descriptions-item>
        <el-descriptions-item label="服务器时间">{{ result.time }}</el-descriptions-item>
        <el-descriptions-item label="时区">{{ result.zone }}</el-descriptions-item>
        <el-descriptions-item label="你的 IPv4">{{ result.clientIp || '未识别' }}</el-descriptions-item>
        <el-descriptions-item label="IP 绑定">
          {{ result.ipBindingEnabled ? '已开启' : '已关闭' }}（{{ result.ipBindingMode }}）
        </el-descriptions-item>
      </el-descriptions>

      <el-skeleton v-else :rows="4" animated />
    </el-card>
  </div>
</template>

<style scoped>
.home-page {
  display: flex;
  justify-content: center;
  padding: 48px 16px;
}

.home-card {
  width: 640px;
}

.home-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
</style>
