<script setup lang="ts">
import { useRouter } from 'vue-router'
import notFound from '@/assets/generated/state-error-404.png'

const router = useRouter()
</script>

<template>
  <div class="not-found">
    <img :src="notFound" alt="页面不存在" />
    <p>页面不存在</p>
    <el-button type="primary" @click="router.push('/login')">返回登录</el-button>
  </div>
</template>

<style scoped>
.not-found {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
  min-height: 100vh;
}

.not-found img {
  width: 180px;
  height: 180px;
  object-fit: contain;
}

.not-found p {
  color: var(--exam-muted);
}
</style>
