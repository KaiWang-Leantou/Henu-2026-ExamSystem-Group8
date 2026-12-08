<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { configList, configUpdate, type ConfigItem } from '@/api/admin'

const loading = ref(false)
const saving = ref(false)
const items = ref<ConfigItem[]>([])
const values = reactive<Record<string, string>>({})

async function load() {
  loading.value = true
  try {
    items.value = await configList()
    items.value.forEach((item) => {
      values[item.key] = item.value
    })
  } catch (e) {
    ElMessage.error((e as Error).message)
  } finally {
    loading.value = false
  }
}

async function save() {
  saving.value = true
  try {
    await configUpdate({ ...values })
    ElMessage.success('配置已保存')
    await load()
  } catch (e) {
    ElMessage.error((e as Error).message)
  } finally {
    saving.value = false
  }
}

function options(item: ConfigItem) {
  return item.options ? item.options.split(',') : []
}

onMounted(load)
</script>

<template>
  <el-card v-loading="loading" shadow="never">
    <template #header>
      <div class="card-header">
        <span>系统配置</span>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </div>
    </template>

    <el-alert
      type="info"
      :closable="false"
      show-icon
      title="IP 绑定开关"
      description="正式考试建议 strict（1 IP 只能登录 1 个学号）；公网演示可切 record-only（只记录不拦截）。"
      class="tip"
    />

    <el-form label-width="220px">
      <el-form-item v-for="item in items" :key="item.key" :label="item.label">
        <el-switch
          v-if="item.type === 'boolean'"
          :model-value="values[item.key] === 'true'"
          @update:model-value="(v: string | number | boolean) => (values[item.key] = String(v))"
        />
        <el-select
          v-else-if="item.type === 'select'"
          v-model="values[item.key]"
          style="width: 220px"
        >
          <el-option v-for="opt in options(item)" :key="opt" :label="opt" :value="opt" />
        </el-select>
        <el-input v-else v-model="values[item.key]" style="width: 220px" />
        <span class="key-hint">{{ item.key }}</span>
      </el-form-item>
    </el-form>
  </el-card>
</template>

<style scoped>
.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.tip {
  margin-bottom: 18px;
}

.key-hint {
  margin-left: 12px;
  color: var(--exam-light);
  font-size: 12px;
}
</style>
