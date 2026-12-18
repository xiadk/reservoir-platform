<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { reservoirApi } from '../api'

const reservoirs = ref([])
const loading = ref(true)
const router = useRouter()

onMounted(async () => {
  reservoirs.value = await reservoirApi.list()
  loading.value = false
})
</script>

<template>
  <div class="page">
    <h1>水库名录</h1>
    <p class="muted">选择水库，查看分年份、分水期的调查数据</p>
    <p v-if="loading">加载中…</p>
    <div class="cards">
      <button
        v-for="r in reservoirs"
        :key="r.id"
        class="card"
        @click="router.push({ name: 'records', query: { reservoirId: r.id, name: r.name } })"
      >
        <strong>{{ r.name }}</strong>
        <span class="muted">{{ r.basin }}</span>
        <span>{{ r.recordCount }} 条记录 · {{ r.categoryCount }} 类数据</span>
        <span class="muted">{{ r.yearMin }}–{{ r.yearMax }}</span>
      </button>
    </div>
  </div>
</template>
