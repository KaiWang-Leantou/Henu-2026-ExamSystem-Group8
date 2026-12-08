<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { logout, ping } from '@/api/auth'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const user = useUserStore()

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

async function onLogout() {
  try {
    await logout()
  } catch {
    // 会话可能已过期，忽略
  }
  user.clear()
  ElMessage.success('已退出登录')
  router.push('/login')
}

onMounted(refresh)
</script>

<template>
  <div class="home-page">
    <div class="home-wrap">
      <el-card class="home-card" shadow="never">
        <template #header>
          <div class="home-header">
            <span>欢迎，{{ user.displayName }}</span>
            <div class="home-actions">
              <el-tag size="small" type="info">{{ user.roleLabel }}</el-tag>
              <el-button size="small" @click="onLogout">退出登录</el-button>
            </div>
          </div>
        </template>

        <el-alert
          v-if="user.mustChangePass"
          type="warning"
          :closable="false"
          show-icon
          title="这是首次登录，请尽快修改口令"
          class="home-alert"
        />

        <el-alert
          v-if="error"
          type="error"
          :closable="false"
          show-icon
          :title="'调用 /api/ping 失败：' + error"
          description="请确认后端已在 8080 端口启动。"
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

        <div class="home-footer">
          <el-button size="small" :loading="loading" @click="refresh">重新检测</el-button>
        </div>
      </el-card>
    </div>
  </div>
</template>

<style scoped>
.home-page {
  min-height: 100vh;
  padding: 48px 16px;
  background: var(--exam-bg);
}

.home-wrap {
  display: flex;
  justify-content: center;
}

.home-card {
  width: 680px;
}

.home-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.home-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.home-alert {
  margin-bottom: 16px;
}

.home-footer {
  margin-top: 16px;
  text-align: right;
}
</style>
