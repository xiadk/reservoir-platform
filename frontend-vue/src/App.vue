<script setup>
import { useAuthStore } from './stores/auth'
import { useRouter } from 'vue-router'

const auth = useAuthStore()
const router = useRouter()

function logout() {
  auth.logout()
  router.push('/login')
}
</script>

<template>
  <header class="topbar">
    <router-link to="/" class="brand">深圳水库生物调查数据平台</router-link>
    <nav v-if="auth.token">
      <router-link to="/">水库名录</router-link>
      <router-link v-if="auth.isAdmin" to="/users">账号管理</router-link>
      <span class="user">{{ auth.user?.username }}</span>
      <button @click="logout">退出</button>
    </nav>
  </header>
  <main>
    <router-view />
  </main>
</template>
