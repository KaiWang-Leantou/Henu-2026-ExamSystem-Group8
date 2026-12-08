<script setup lang="ts">
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { logout } from '@/api/auth'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const user = useUserStore()

async function onLogout() {
  try {
    await logout()
  } catch {
    // 会话可能已过期
  }
  user.clear()
  ElMessage.success('已退出登录')
  router.push('/login')
}
</script>

<template>
  <el-container class="student-layout">
    <el-header class="student-header">
      <span class="brand">上机考试系统</span>
      <div class="student-user">
        <el-tag size="small" type="success">学生</el-tag>
        <span class="student-name">{{ user.displayName }}</span>
        <el-button size="small" @click="onLogout">退出</el-button>
      </div>
    </el-header>
    <el-main class="student-main">
      <router-view />
    </el-main>
  </el-container>
</template>

<style scoped>
.student-layout {
  min-height: 100vh;
}

.student-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #2c4a3e;
  color: #fff;
}

.brand {
  font-size: 16px;
  font-weight: 600;
  letter-spacing: 1px;
}

.student-user {
  display: flex;
  align-items: center;
  gap: 10px;
}

.student-name {
  font-size: 13px;
  opacity: 0.85;
}

.student-main {
  background: var(--exam-bg);
}
</style>
