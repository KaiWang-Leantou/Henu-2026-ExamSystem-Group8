<script setup lang="ts">
import { onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { logout } from '@/api/auth'
import { useUserStore } from '@/stores/user'
import NoticeBell from '@/components/NoticeBell.vue'
import { useNotifyStore } from '@/stores/notify'

const notify = useNotifyStore()
const route = useRoute()
const router = useRouter()
const user = useUserStore()

onMounted(() => {
  notify.connect()
})

onUnmounted(() => {
  notify.disconnect()
})

async function onLogout() {
  try {
    await logout()
  } catch {
    // 会话可能已过期
  }
  notify.disconnect()
  user.clear()
  ElMessage.success('已退出登录')
  router.push('/login')
}
</script>

<template>
  <el-container class="student-layout">
    <el-header class="student-header">
      <span class="brand">上机考试系统</span>
      <div class="student-nav">
        <el-menu :default-active="route.path" mode="horizontal" router class="nav-menu">
          <el-menu-item index="/student/exam">我的考试</el-menu-item>
          <el-menu-item index="/student/result">我的成绩</el-menu-item>
        </el-menu>
      </div>
      <div class="student-user">
        <el-tag size="small" type="success">学生</el-tag>
        <span class="student-name">{{ user.displayName }}</span>
        <NoticeBell />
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

.student-nav {
  flex: 1;
  margin-left: 24px;
}

.nav-menu {
  border-bottom: none;
  background: transparent;
}

.nav-menu :deep(.el-menu-item) {
  color: #d7e3dd;
  border-bottom: none;
}

.nav-menu :deep(.el-menu-item.is-active) {
  color: #fff;
  border-bottom: 2px solid #9ad0b8;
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
