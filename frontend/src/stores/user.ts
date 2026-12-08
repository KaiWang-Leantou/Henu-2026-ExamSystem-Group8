import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import type { Role } from '@/api/auth'

const ROLE_LABEL: Record<Role, string> = {
  ADMIN: '管理员',
  TEACHER: '教师',
  STUDENT: '学生'
}

export const useUserStore = defineStore('user', () => {
  const role = ref<Role | null>(null)
  const id = ref(0)
  const name = ref('')
  const fullName = ref('')
  const mustChangePass = ref(false)

  const roleLabel = computed(() => (role.value ? ROLE_LABEL[role.value] : ''))
  const displayName = computed(() => fullName.value || name.value)

  function setUser(
    nextRole: Role,
    nextId: number,
    nextName: string,
    nextFullName = '',
    nextMustChange = false
  ) {
    role.value = nextRole
    id.value = nextId
    name.value = nextName
    fullName.value = nextFullName
    mustChangePass.value = nextMustChange
  }

  function clear() {
    role.value = null
    id.value = 0
    name.value = ''
    fullName.value = ''
    mustChangePass.value = false
  }

  return { role, id, name, fullName, mustChangePass, roleLabel, displayName, setUser, clear }
})
