<script setup lang="ts">
import { onMounted, onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { logout } from '@/api/auth'
import { useUserStore } from '@/stores/user'
import ChangePasswordDialog from '@/components/ChangePasswordDialog.vue'
import NoticeBell from '@/components/NoticeBell.vue'
import { useNotifyStore } from '@/stores/notify'

const route = useRoute()
const router = useRouter()
const user = useUserStore()

const notify = useNotifyStore()
const pwdVisible = ref(false)
const pwdForce = ref(false)

onMounted(() => {
  notify.connect()
  if (user.mustChangePass) {
    pwdForce.value = true
    pwdVisible.value = true
  }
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

function onPwdChanged() {
  user.clear()
  router.push('/login')
}
</script>

<template>
  <el-container class="teacher-layout">
    <el-aside width="200px" class="teacher-aside">
      <div class="brand">上机考试系统</div>
      <el-menu :default-active="route.path" router class="teacher-menu">
        <el-menu-item index="/teacher/exams">考试管理</el-menu-item>
        <el-menu-item index="/teacher/dashboard">数据看板</el-menu-item>
        <el-menu-item index="/teacher/bank">题库管理</el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="teacher-header">
        <span>{{ route.meta.title || '教师端' }}</span>
        <div class="teacher-user">
          <el-tag size="small" type="info">{{ user.roleLabel }}</el-tag>
          <span class="teacher-name">{{ user.displayName }}</span>
          <NoticeBell />
          <el-button size="small" @click="pwdForce = false; pwdVisible = true">修改口令</el-button>
          <el-button size="small" @click="onLogout">退出</el-button>
        </div>
      </el-header>

      <el-main class="teacher-main">
        <router-view />
      </el-main>
    </el-container>

    <ChangePasswordDialog
      v-model="pwdVisible"
      :force="pwdForce"
      @success="onPwdChanged"
    />
  </el-container>
</template>

<style scoped>
.teacher-layout {
  min-height: 100vh;
}

.teacher-aside {
  background: #22303f;
  color: #fff;
}

.brand {
  height: 60px;
  line-height: 60px;
  text-align: center;
  font-size: 16px;
  font-weight: 600;
  color: #fff;
  letter-spacing: 1px;
}

.teacher-menu {
  border-right: none;
  background: transparent;
}

.teacher-menu :deep(.el-menu-item) {
  color: #c9d2e0;
}

.teacher-menu :deep(.el-menu-item.is-active),
.teacher-menu :deep(.el-menu-item:hover) {
  background: #2f4155;
  color: #fff;
}

.teacher-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #fff;
  border-bottom: 1px solid var(--exam-line);
  font-weight: 600;
}

.teacher-user {
  display: flex;
  align-items: center;
  gap: 10px;
  font-weight: 400;
}

.teacher-name {
  color: var(--exam-muted);
  font-size: 13px;
}

.teacher-main {
  background: var(--exam-bg);
}
</style>
