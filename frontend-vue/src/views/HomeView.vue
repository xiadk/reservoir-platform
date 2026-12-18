<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { reservoirApi, recordApi, metaApi } from '../api'
import { useAuthStore } from '../stores/auth'

const reservoirs = ref([])
const loading = ref(true)
const router = useRouter()
const auth = useAuthStore()

// 导入相关
const categories = ref([])
const importCategory = ref('fish')
const importFile = ref(null)
const importing = ref(false)
const importResult = ref(null)
const importError = ref('')

onMounted(async () => {
  reservoirs.value = await reservoirApi.list()
  loading.value = false
  if (auth.isAdmin) {
    try { categories.value = await metaApi.categories() } catch (e) { /* 忽略 */ }
  }
})

function onFileChange(e) {
  importFile.value = e.target.files?.[0] || null
  importResult.value = null
  importError.value = ''
}

async function doImport() {
  if (!importFile.value) { importError.value = '请先选择 Excel 文件'; return }
  importing.value = true
  importResult.value = null
  importError.value = ''
  try {
    const res = await recordApi.importSmart(importFile.value, importCategory.value)
    importResult.value = res
    // 刷新水库列表，使记录数更新
    reservoirs.value = await reservoirApi.list()
  } catch (e) {
    importError.value = e.message || '导入失败'
  } finally {
    importing.value = false
  }
}
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1>水库名录</h1>
        <p class="muted">选择水库，查看分年份、分水期的调查数据</p>
      </div>
      <router-link v-if="auth.isAdmin" to="/users" class="btn">账号管理</router-link>
    </div>

    <!-- 智能导入区（仅管理员） -->
    <section v-if="auth.isAdmin" class="import-panel">
      <h2>导入调查数据</h2>
      <p class="muted small">支持野外调查表（自动识别重复表头、Excel 日期序列号、按点位匹配水库）</p>
      <div class="import-row">
        <select v-model="importCategory" aria-label="数据类别">
          <option v-for="c in categories" :key="c.id" :value="c.id">{{ c.label }}</option>
          <option v-if="!categories.length" value="fish">鱼类</option>
        </select>
        <input type="file" accept=".xlsx,.xls" @change="onFileChange" />
        <button class="btn primary" :disabled="importing" @click="doImport">
          {{ importing ? '导入中…' : '导入 Excel' }}
        </button>
      </div>
      <p v-if="importError" class="error">{{ importError }}</p>
      <div v-if="importResult" class="import-result">
        <strong>导入完成：{{ importResult.imported }} 条记录</strong>
        <span>识别类别：{{ importResult.category }} · 水期：{{ importResult.period || '—' }}</span>
        <span>跳过 {{ importResult.skipped }} 行</span>
        <div v-if="importResult.unmatchedSites?.length" class="muted small">
          未匹配到水库的点位（{{ importResult.unmatchedSites.length }}）：
          {{ importResult.unmatchedSites.join('、') }}
        </div>
      </div>
    </section>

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
