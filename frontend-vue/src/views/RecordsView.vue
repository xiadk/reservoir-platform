<script setup>
import { ref, reactive, computed, onMounted, watch } from 'vue'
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

const COMMON_KEYS = ['sampleDate', 'basin', 'period', 'site', 'seq']

// 修改记录弹窗
const editing = ref(null)
const editForm = ref({ sampleDate: '', period: '丰水期', basin: '', site: '', seq: '', fields: {} })
const editError = ref('')
const saving = ref(false)

const categoryLabel = computed(() => categories.value.find((c) => c.id === activeCategory.value)?.label || '')
const editFields = computed(() => columns.value.filter((c) => !COMMON_KEYS.includes(c.key)))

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

/* ---------- 修改记录 ---------- */
function openEdit(r) {
  editError.value = ''
  const fields = {}
  for (const c of editFields.value) {
    const v = r.fields?.[c.key]
    fields[c.key] = v === null || v === undefined ? '' : v
  }
  editForm.value = {
    sampleDate: r.sampleDate || '',
    period: r.period || '丰水期',
    basin: r.basin || '',
    site: r.site || '',
    seq: r.seq === null || r.seq === undefined ? '' : r.seq,
    fields,
  }
  editing.value = r
}

async function saveEdit() {
  if (!editing.value || saving.value) return
  if (!editForm.value.sampleDate) { editError.value = '请选择采样日期'; return }
  saving.value = true
  editError.value = ''
  try {
    const payload = {}
    for (const c of editFields.value) {
      let v = editForm.value.fields[c.key]
      if (v === '' || v === null || v === undefined) continue
      if (c.type === 'num') {
        const n = Number(v)
        if (Number.isNaN(n)) { editError.value = `「${c.label}」需填写数字`; saving.value = false; return }
        v = n
      } else if (typeof v === 'string') {
        v = v.trim()
        if (!v) continue
      }
      payload[c.key] = v
    }
    const seq = editForm.value.seq === '' ? null : Number(editForm.value.seq)
    if (seq !== null && Number.isNaN(seq)) { editError.value = '序号需填写数字'; saving.value = false; return }
    await recordApi.update(editing.value.id, {
      reservoirId: editing.value.reservoirId,
      category: editing.value.category,
      sampleDate: editForm.value.sampleDate,
      period: editForm.value.period,
      basin: editForm.value.basin.trim() || null,
      site: editForm.value.site.trim() || null,
      seq,
      payload,
    })
    editing.value = null
    await loadData()
  } catch (e) {
    editError.value = e.message || '保存失败'
  } finally {
    saving.value = false
  }
}

watch(() => ({ ...filters }), loadData, { deep: true })
onMounted(async () => {
  await loadMeta()
  await loadData()
})
</script>

<template>
  <div class="page page-wide">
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
      <template v-if="stats">
        · 点位 {{ stats.siteCount }}
        · {{ activeCategory === 'phytoplankton' ? '总密度' : '总数量' }} {{ stats.totalCount }}
        · 总生物量 {{ stats.totalBiomass }}
      </template>
    </p>

    <div class="table-wrap records-table-wrap">
      <table class="records-table">
        <thead><tr><th v-for="c in columns" :key="c.key" :class="'col-' + c.key">{{ c.label }}</th><th v-if="auth.isAdmin" class="col-ops">操作</th></tr></thead>
        <tbody>
          <tr v-for="r in rows" :key="r.id">
            <template v-for="c in columns" :key="c.key">
              <td v-if="c.key === 'sampleDate'" :class="'col-' + c.key">{{ r.sampleDate }}</td>
              <td v-else-if="c.key === 'basin'" :class="'col-' + c.key">{{ r.basin }}</td>
              <td v-else-if="c.key === 'period'" :class="'col-' + c.key">{{ r.period }}</td>
              <td v-else-if="c.key === 'site'" :class="'col-' + c.key">{{ r.site }}</td>
              <td v-else-if="c.key === 'seq'" :class="'col-' + c.key">{{ r.seq }}</td>
              <td v-else :class="['col-' + c.key, c.type === 'num' ? 'num' : '']">{{ r.fields?.[c.key] }}</td>
            </template>
            <td v-if="auth.isAdmin" class="row-ops">
              <button class="edit" @click="openEdit(r)">修改</button>
              <button @click="remove(r.id)">删除</button>
            </td>
          </tr>
          <tr v-if="!rows.length">
            <td :colspan="columns.length + (auth.isAdmin ? 1 : 0)" class="muted empty-row">暂无数据</td>
          </tr>
        </tbody>
      </table>
    </div>

    <!-- 修改记录弹窗 -->
    <div v-if="editing" class="modal-mask" @click.self="editing = null">
      <div class="modal-box modal-wide">
        <h2>修改记录</h2>
        <p class="muted small modal-sub">
          {{ route.query.name || editing.reservoirName }} · {{ categoryLabel }} · 第 {{ editing.id }} 号记录
        </p>
        <div class="form-grid">
          <label>采样日期（必填）
            <input type="date" v-model="editForm.sampleDate" />
          </label>
          <label>水期
            <select v-model="editForm.period">
              <option value="丰水期">丰水期</option>
              <option value="枯水期">枯水期</option>
            </select>
          </label>
          <label>点位
            <input v-model="editForm.site" maxlength="64" placeholder="如：库心 S1" />
          </label>
          <label>所属流域
            <input v-model="editForm.basin" maxlength="64" placeholder="如：深圳河流域" />
          </label>
          <label>序号
            <input type="number" v-model="editForm.seq" placeholder="选填" />
          </label>
          <label v-for="c in editFields" :key="c.key">{{ c.label }}
            <input
              v-if="c.type === 'num'"
              type="number"
              step="any"
              v-model="editForm.fields[c.key]"
              placeholder="选填"
            />
            <input v-else v-model="editForm.fields[c.key]" maxlength="128" placeholder="选填" />
          </label>
        </div>
        <p v-if="editError" class="error">{{ editError }}</p>
        <div class="modal-actions">
          <button type="button" class="btn" @click="editing = null">取消</button>
          <button type="button" class="btn primary" :disabled="saving" @click="saveEdit">
            {{ saving ? '保存中…' : '保存修改' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>
