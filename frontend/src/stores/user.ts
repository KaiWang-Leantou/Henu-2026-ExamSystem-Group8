import { ref } from 'vue'
import { defineStore } from 'pinia'
import type { Role } from '@/api/auth'

export const useUserStore = defineStore('user', () => {
  const role = ref<Role | null>(null)
  const name = ref('')
  const fullName = ref('')

  function setUser(nextRole: Role, nextName: string, nextFullName = '') {
    role.value = nextRole
    name.value = nextName
    fullName.value = nextFullName
  }

  function clear() {
    role.value = null
    name.value = ''
    fullName.value = ''
  }

  return { role, name, fullName, setUser, clear }
})
