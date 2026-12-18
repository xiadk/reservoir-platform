<script setup>
import { ref, reactive, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { metaApi, recordApi } from '../api'
import { useAuthStore } from '../stores/auth'

const route = useRoute()
const auth = useAuthStore()

const categories = ref([])
const activeCategory = ref('phytoplankton')
const filters = reactive({
  reservoirId: route.query.reservoirId,
  year: '',
  period: '',
  site: '',
  keyword: '',
  page: 1,
  size: 20,
})
const rows = ref([])
const total = ref(0)
const stats = ref(null)
const columns = ref([])

async function loadMeta() {
  categories.value = await metaApi.categories()
  columns.value = categories.value[0]?.columns || []
}

async function loadData() {
  const params = { ...filters, category: activeCategory.value }
  const page = await recordApi.page(params)
  rows.value = page.records
  total.value = page.total
  stats.value = await recordApi.stats(params)
}

async function switchCategory(id) {
  activeCategory.value = id
  columns.value = categories.value.find((c) => c.id === id)?.columns || []
  filters.page = 1
  await loadData()
}

// 按当前筛选导出（与列表同源参数，所见即所得）
function exportExcel() {
  const params = { ...filters, category: activeCategory.value }
  window.location.href = recordApi.exportUrl(params)
}

async function remove(id) {
  if (!confirm('确定删除该记录？')) return
  await recordApi.remove(id)
  await loadData()
}

watch(() => ({ ...filters }), loadData, { deep: true })
onMounted(async () => {
  await loadMeta()
  await loadData()
})
</script>

<template>
  <div class="page">
    <h1>{{ route.query.name || '水库' }} · 调查数据</h1>

    <div class="tabs">
      <button
        v-for="c in categories"
        :key="c.id"
        :class="{ active: c.id === activeCategory }"
        @click="switchCategory(c.id)"
      >{{ c.label }}</button>
    </div>

    <div class="filters">
      <select v-model.number="filters.year"><option value="">全部年份</option>
        <option v-for="y in [2019,2020,2021,2022,2023,2024,2025]" :key="y" :value="y">{{ y }}</option>
      </select>
      <select v-model="filters.period"><option value="">全部水期</option>
        <option value="丰水期">丰水期</option><option value="枯水期">枯水期</option>
      </select>
      <input v-model="filters.site" placeholder="点位" />
      <input v-model="filters.keyword" placeholder="搜索物种/指标" />
      <button @click="exportExcel">导出 Excel（筛选后）</button>
    </div>

    <p class="muted">
      共 {{ total }} 条
      <template v-if="stats"> · 点位 {{ stats.siteCount }} · 总数量 {{ stats.totalCount }} · 总生物量 {{ stats.totalBiomass }}</template>
    </p>

    <div class="table-wrap">
      <table>
        <thead><tr><th v-for="c in columns" :key="c.key">{{ c.label }}</th><th v-if="auth.isAdmin()">操作</th></tr></thead>
        <tbody>
          <tr v-for="r in rows" :key="r.id">
            <template v-for="c in columns" :key="c.key">
              <td v-if="c.key === 'sampleDate'">{{ r.sampleDate }}</td>
              <td v-else-if="c.key === 'basin'">{{ r.basin }}</td>
              <td v-else-if="c.key === 'period'">{{ r.period }}</td>
              <td v-else-if="c.key === 'site'">{{ r.site }}</td>
              <td v-else-if="c.key === 'seq'">{{ r.seq }}</td>
              <td v-else>{{ r.fields?.[c.key] }}</td>
            </template>
            <td v-if="auth.isAdmin()"><button @click="remove(r.id)">删除</button></td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>
