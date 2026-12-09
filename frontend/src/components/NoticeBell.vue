<script setup lang="ts">
import { computed } from 'vue'
import { useNotifyStore } from '@/stores/notify'

const notify = useNotifyStore()
const popover = computed(() => (notify.unread > 0 ? '查看未读通知' : '暂无新通知'))

function timeText(ts: number) {
  const d = new Date(ts)
  const p = (n: number) => String(n).padStart(2, '0')
  return `${p(d.getHours())}:${p(d.getMinutes())}:${p(d.getSeconds())}`
}

function levelTag(level: string) {
  if (level === 'success') return 'success'
  if (level === 'warning') return 'warning'
  if (level === 'error') return 'danger'
  return 'info'
}
</script>

<template>
  <el-popover placement="bottom-end" :width="360" trigger="click">
    <template #reference>
      <el-badge :value="notify.unread" :hidden="notify.unread === 0" :max="99" class="bell">
        <el-button size="small" :title="popover">
          <span class="bell-icon">🔔</span>
          <span class="bell-text">通知</span>
        </el-button>
      </el-badge>
    </template>

    <div class="notice-head">
      <span class="title">消息</span>
      <span class="state" :class="{ on: notify.connected }">
        {{ notify.connected ? '连接正常' : '连接断开' }}
      </span>
    </div>

    <el-scrollbar max-height="300px">
      <div v-if="notify.items.length === 0" class="empty">还没有通知</div>
      <div v-for="item in notify.items" :key="item.id" class="notice-item" :class="{ read: item.read }">
        <el-tag size="small" :type="levelTag(item.level)">{{ timeText(item.time) }}</el-tag>
        <span class="msg">{{ item.message }}</span>
      </div>
    </el-scrollbar>

    <div class="notice-foot">
      <el-button link size="small" @click="notify.markAllRead()">全部已读</el-button>
      <el-button link size="small" @click="notify.clear()">清空</el-button>
    </div>
  </el-popover>
</template>

<style scoped>
.bell {
  margin-right: 10px;
}

.bell-icon {
  margin-right: 4px;
}

.bell-text {
  font-size: 12px;
}

.notice-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.title {
  font-weight: 600;
}

.state {
  font-size: 12px;
  color: #d9534f;
}

.state.on {
  color: #67c23a;
}

.empty {
  padding: 24px 0;
  text-align: center;
  color: var(--exam-light);
  font-size: 13px;
}

.notice-item {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  padding: 8px 0;
  border-bottom: 1px dashed var(--exam-line);
}

.notice-item.read {
  opacity: 0.55;
}

.msg {
  font-size: 13px;
  line-height: 1.5;
  flex: 1;
}

.notice-foot {
  display: flex;
  justify-content: flex-end;
  gap: 4px;
  margin-top: 8px;
  border-top: 1px solid var(--exam-line);
  padding-top: 8px;
}
</style>
