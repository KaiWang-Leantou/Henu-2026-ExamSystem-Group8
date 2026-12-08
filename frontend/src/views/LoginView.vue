<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { login, type LoginRole } from '@/api/auth'
import { useUserStore } from '@/stores/user'

import roleAdmin from '@/assets/generated/role-admin.png'
import roleTeacher from '@/assets/generated/role-teacher.png'
import roleStudent from '@/assets/generated/role-student.png'

const router = useRouter()
const userStore = useUserStore()

const activeRole = ref<LoginRole>('student')
const loading = ref(false)

const roles: Array<{ key: LoginRole; label: string; image: string; hint: string }> = [
  { key: 'admin', label: '管理员', image: roleAdmin, hint: '使用管理员账号登录' },
  { key: 'teacher', label: '教师', image: roleTeacher, hint: '使用教师账号登录' },
  { key: 'student', label: '学生', image: roleStudent, hint: '使用学号 + 姓名登录' }
]

const form = reactive({
  name: '',
  password: '',
  examPass: ''
})

async function onSubmit() {
  if (!form.name.trim()) {
    ElMessage.warning('请输入账号')
    return
  }
  if (activeRole.value !== 'student' && !form.password) {
    ElMessage.warning('请输入口令')
    return
  }
  loading.value = true
  try {
    const result = await login({
      role: activeRole.value,
      name: form.name.trim(),
      password: form.password,
      examPass: form.examPass || undefined
    })
    userStore.setUser(result.role, result.id, result.name, result.fullName, result.mustChangePass)
    if (result.mustChangePass) {
      ElMessage.warning('首次登录，请尽快修改口令')
    } else {
      ElMessage.success('登录成功')
    }
    router.push(
      result.role === 'ADMIN'
        ? '/admin/teachers'
        : result.role === 'TEACHER'
          ? '/teacher/exams'
          : '/student/exam'
    )
  } catch (e) {
    ElMessage.error((e as Error).message || '登录失败')
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login-page">
    <div class="login-card">
      <h1 class="login-title">上机考试管理系统</h1>
      <p class="login-subtitle">河南大学 · 计算机与信息工程学院</p>

      <div class="role-tabs">
        <button
          v-for="item in roles"
          :key="item.key"
          type="button"
          class="role-tab"
          :class="{ active: activeRole === item.key }"
          @click="activeRole = item.key"
        >
          <img :src="item.image" :alt="item.label" />
          <span>{{ item.label }}</span>
        </button>
      </div>

      <el-form label-position="top" class="login-form" @submit.prevent="onSubmit">
        <el-form-item :label="activeRole === 'student' ? '学号' : '账号'">
          <el-input v-model="form.name" placeholder="请输入" clearable />
        </el-form-item>

        <el-form-item v-if="activeRole !== 'student'" label="口令">
          <el-input v-model="form.password" type="password" placeholder="请输入口令" show-password />
        </el-form-item>

        <el-form-item v-if="activeRole === 'student'" label="姓名">
          <el-input v-model="form.password" placeholder="请输入姓名" clearable />
        </el-form-item>

        <el-form-item v-if="activeRole === 'student'" label="考场口令（可选）">
          <el-input v-model="form.examPass" placeholder="由监考教师提供" clearable />
        </el-form-item>

        <el-button type="primary" class="login-button" :loading="loading" @click="onSubmit">
          登 录
        </el-button>
      </el-form>

      <p class="login-hint">{{ roles.find((r) => r.key === activeRole)?.hint }}</p>
    </div>
  </div>
</template>

<style scoped>
.login-page {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 100vh;
  background: linear-gradient(135deg, #e8ecf3 0%, #f5f7fa 60%, #e3e9f2 100%);
}

.login-card {
  width: 420px;
  padding: 32px 36px 28px;
  background: #fff;
  border-radius: 14px;
  box-shadow: 0 12px 32px rgba(47, 59, 82, 0.12);
}

.login-title {
  margin: 0;
  font-size: 22px;
  text-align: center;
  color: var(--exam-navy);
}

.login-subtitle {
  margin: 6px 0 22px;
  font-size: 12px;
  text-align: center;
  color: var(--exam-muted);
}

.role-tabs {
  display: flex;
  gap: 12px;
  margin-bottom: 22px;
}

.role-tab {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  padding: 10px 0;
  border: 1px solid var(--exam-line);
  border-radius: 10px;
  background: #fff;
  cursor: pointer;
  transition: all 0.15s ease;
}

.role-tab img {
  width: 52px;
  height: 52px;
  object-fit: contain;
}

.role-tab span {
  font-size: 13px;
  color: var(--exam-muted);
}

.role-tab.active {
  border-color: var(--exam-blue);
  box-shadow: 0 0 0 2px rgba(61, 126, 191, 0.15);
}

.role-tab.active span {
  color: var(--exam-blue);
  font-weight: 600;
}

.login-button {
  width: 100%;
}

.login-hint {
  margin: 14px 0 0;
  font-size: 12px;
  text-align: center;
  color: var(--exam-light);
}
</style>
