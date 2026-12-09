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

const menus = [
  { path: '/admin/dashboard', label: '数据看板' },
  { path: '/admin/teachers', label: '教师管理' },
  { path: '/admin/config', label: '系统配置' },
  { path: '/admin/audit', label: '审计日志' }
]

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
  <el-container class="admin-layout">
    <el-aside width="200px" class="admin-aside">
      <div class="brand">上机考试系统</div>
      <el-menu :default-active="route.path" router class="admin-menu">
        <el-menu-item v-for="m in menus" :key="m.path" :index="m.path">
          {{ m.label }}
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="admin-header">
        <span>{{ route.meta.title || '' }}</span>
        <div class="admin-user">
          <el-tag size="small" type="info">{{ user.roleLabel }}</el-tag>
          <span class="admin-name">{{ user.displayName }}</span>
          <NoticeBell />
          <el-button size="small" @click="pwdForce = false; pwdVisible = true">修改口令</el-button>
          <el-button size="small" @click="onLogout">退出</el-button>
        </div>
      </el-header>

      <el-main class="admin-main">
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
.admin-layout {
  min-height: 100vh;
}

.admin-aside {
  background: #2f3b52;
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

.admin-menu {
  border-right: none;
  background: transparent;
}

.admin-menu :deep(.el-menu-item) {
  color: #c9d2e0;
}

.admin-menu :deep(.el-menu-item.is-active),
.admin-menu :deep(.el-menu-item:hover) {
  background: #3d4b66;
  color: #fff;
}

.admin-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #fff;
  border-bottom: 1px solid var(--exam-line);
  font-weight: 600;
}

.admin-user {
  display: flex;
  align-items: center;
  gap: 10px;
  font-weight: 400;
}

.admin-name {
  color: var(--exam-muted);
  font-size: 13px;
}

.admin-main {
  background: var(--exam-bg);
}
</style>
