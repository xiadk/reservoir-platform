import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { authApi } from '../api'

export const useAuthStore = defineStore('auth', () => {
  const token = ref(localStorage.getItem('rz_token') || '')
  const user = ref(JSON.parse(localStorage.getItem('rz_user') || 'null'))

  async function login(username, password) {
    const data = await authApi.login(username, password)
    token.value = data.token
    user.value = { username: data.username, role: data.role }
    localStorage.setItem('rz_token', data.token)
    localStorage.setItem('rz_user', JSON.stringify(user.value))
    return data
  }

  function setUser(u) {
    user.value = u
  }

  function logout() {
    token.value = ''
    user.value = null
    localStorage.removeItem('rz_token')
    localStorage.removeItem('rz_user')
  }

  const isAdmin = computed(() => user.value?.role === 'ADMIN')

  return { token, user, login, logout, setUser, isAdmin }
})
