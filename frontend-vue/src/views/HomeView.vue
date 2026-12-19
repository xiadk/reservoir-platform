<script setup>
import { ref, computed, onMounted } from 'vue'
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
const fileInput = ref(null)
const dragging = ref(false)
const importing = ref(false)
const importResult = ref(null)
const importError = ref('')

const importFileName = computed(() => importFile.value?.name || '')
const importFileSize = computed(() => {
  const b = importFile.value?.size || 0
  if (!b) return ''
  return b >= 1024 * 1024 ? `${(b / 1024 / 1024).toFixed(1)} MB` : `${Math.max(1, Math.round(b / 1024))} KB`
})

// 新增水库
const addOpen = ref(false)
const addForm = ref({ name: '', basin: '', district: '' })
const addError = ref('')
const saving = ref(false)

// 删除确认
const deleteTarget = ref(null)
const deleteError = ref('')
const deleting = ref(false)

onMounted(async () => {
  await refresh()
  loading.value = false
  if (auth.isAdmin) {
    try { categories.value = await metaApi.categories() } catch (e) { /* 忽略 */ }
  }
})

async function refresh() {
  reservoirs.value = await reservoirApi.list()
}

/* ---------- 导入文件选择 ---------- */
function pickFile(e) {
  setFile(e.target.files?.[0] || null)
}
function setFile(f) {
  if (f && !/\.(xlsx|xls)$/i.test(f.name)) {
    importError.value = '仅支持 .xlsx / .xls 格式的 Excel 文件'
    return
  }
  importFile.value = f
  importResult.value = null
  importError.value = ''
}
function onDrop(e) {
  dragging.value = false
  const f = e.dataTransfer?.files?.[0]
  if (f) setFile(f)
}
function clearFile() {
  importFile.value = null
  if (fileInput.value) fileInput.value.value = ''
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
    await refresh()
  } catch (e) {
    importError.value = e.message || '导入失败'
  } finally {
    importing.value = false
  }
}

/* ---------- 新增水库 ---------- */
function openAdd() {
  addForm.value = { name: '', basin: '', district: '' }
  addError.value = ''
  addOpen.value = true
}
async function submitAdd() {
  if (saving.value) return
  const name = addForm.value.name.trim()
  if (!name) { addError.value = '请填写水库名称'; return }
  saving.value = true
  addError.value = ''
  try {
    await reservoirApi.create({
      name,
      basin: addForm.value.basin.trim(),
      district: addForm.value.district.trim(),
    })
    addOpen.value = false
    await refresh()
  } catch (e) {
    addError.value = e.message || '新增失败'
  } finally {
    saving.value = false
  }
}

/* ---------- 删除水库 ---------- */
function askDelete(r) {
  deleteError.value = ''
  deleteTarget.value = r
}
async function confirmDelete() {
  if (!deleteTarget.value || deleting.value) return
  deleting.value = true
  deleteError.value = ''
  try {
    await reservoirApi.remove(deleteTarget.value.id)
    deleteTarget.value = null
    await refresh()
  } catch (e) {
    deleteError.value = e.message || '删除失败'
  } finally {
    deleting.value = false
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
      <div v-if="auth.isAdmin" class="head-actions">
        <button type="button" class="btn primary" @click="openAdd">＋ 新增水库</button>
        <router-link to="/users" class="btn">账号管理</router-link>
      </div>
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

        <!-- 美化后的文件选择器：隐藏原生 input，用 label 做成可点击/可拖拽的卡片 -->
        <label
          class="file-drop"
          :class="{ dragging, chosen: !!importFile }"
          @dragover.prevent="dragging = true"
          @dragleave.prevent="dragging = false"
          @drop.prevent="onDrop"
        >
          <input ref="fileInput" type="file" accept=".xlsx,.xls" hidden @change="pickFile" />
          <svg class="file-ico" viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4" />
            <polyline points="17 8 12 3 7 8" />
            <line x1="12" y1="3" x2="12" y2="15" />
          </svg>
          <span class="file-text">
            <template v-if="importFile">
              <strong :title="importFileName">{{ importFileName }}</strong>
              <small>{{ importFileSize }} · 点击可更换文件</small>
            </template>
            <template v-else>
              <strong>选择 Excel 文件</strong>
              <small>点击选择或拖拽到此处（.xlsx / .xls）</small>
            </template>
          </span>
          <button
            v-if="importFile"
            type="button"
            class="file-clear"
            title="清除文件"
            @click.stop.prevent="clearFile"
          >×</button>
        </label>

        <button class="btn primary" :disabled="importing || !importFile" @click="doImport">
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
      <div
        v-for="r in reservoirs"
        :key="r.id"
        class="card"
        :class="{ 'card-admin': auth.isAdmin }"
        role="button"
        tabindex="0"
        @click="router.push({ name: 'records', query: { reservoirId: r.id, name: r.name } })"
        @keydown.enter="router.push({ name: 'records', query: { reservoirId: r.id, name: r.name } })"
      >
        <strong>{{ r.name }}</strong>
        <span class="muted">{{ r.basin || r.district || '—' }}</span>
        <span>{{ r.recordCount }} 条记录 · {{ r.categoryCount }} 类数据</span>
        <span class="muted">{{ r.yearMin ? `${r.yearMin}–${r.yearMax}` : '暂无年份数据' }}</span>
        <button
          v-if="auth.isAdmin"
          type="button"
          class="card-del"
          title="删除水库"
          aria-label="删除水库"
          @click.stop="askDelete(r)"
        >
          <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <polyline points="3 6 5 6 21 6" />
            <path d="M19 6l-1 14a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2L5 6" />
            <path d="M10 11v6M14 11v6" />
            <path d="M9 6V4a1 1 0 0 1 1-1h4a1 1 0 0 1 1 1v2" />
          </svg>
        </button>
      </div>
    </div>

    <!-- 新增水库弹窗 -->
    <div v-if="addOpen" class="modal-mask" @click.self="addOpen = false">
      <div class="modal-box">
        <h2>新增水库</h2>
        <label>水库名称（必填）
          <input v-model="addForm.name" maxlength="64" placeholder="例如：官地水库" @keyup.enter="submitAdd" />
        </label>
        <label>所属流域（选填）
          <input v-model="addForm.basin" maxlength="64" placeholder="例如：深圳河流域" />
        </label>
        <label>行政区（选填）
          <input v-model="addForm.district" maxlength="64" placeholder="例如：罗湖区" />
        </label>
        <p v-if="addError" class="error">{{ addError }}</p>
        <div class="modal-actions">
          <button type="button" class="btn" @click="addOpen = false">取消</button>
          <button type="button" class="btn primary" :disabled="saving" @click="submitAdd">
            {{ saving ? '保存中…' : '保存' }}
          </button>
        </div>
      </div>
    </div>

    <!-- 删除水库确认弹窗 -->
    <div v-if="deleteTarget" class="modal-mask" @click.self="deleteTarget = null">
      <div class="modal-box">
        <h2>删除水库</h2>
        <p v-if="deleteTarget.recordCount > 0" class="muted">
          「{{ deleteTarget.name }}」下还有 {{ deleteTarget.recordCount }} 条调查记录，无法直接删除。
          请先删除该水库的调查记录，再回来删除水库。
        </p>
        <p v-else>确认删除水库「{{ deleteTarget.name }}」？此操作不可撤销。</p>
        <p v-if="deleteError" class="error">{{ deleteError }}</p>
        <div class="modal-actions">
          <button v-if="deleteTarget.recordCount > 0" type="button" class="btn primary" @click="deleteTarget = null">
            我知道了
          </button>
          <template v-else>
            <button type="button" class="btn" @click="deleteTarget = null">取消</button>
            <button type="button" class="btn danger" :disabled="deleting" @click="confirmDelete">
              {{ deleting ? '删除中…' : '确认删除' }}
            </button>
          </template>
        </div>
      </div>
    </div>
  </div>
</template>
