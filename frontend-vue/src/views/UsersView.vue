<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { authApi, userApi } from '../api'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const router = useRouter()
const users = ref([])
const loading = ref(true)
const msg = ref('')
const err = ref('')

// 新建账号表单
const form = ref({ username: '', password: '', role: 'USER' })
const creating = ref(false)

// 修改密码弹层（管理员改他人 / 自己改自己）
const editTarget = ref(null)   // null 表示改自己
const editPwd = ref('')
const editRole = ref('')
const editEnabled = ref(true)

// 修改自己的密码
const myOld = ref('')
const myNew = ref('')

async function load() {
  loading.value = true
  try { users.value = await userApi.list() }
  catch (e) { err.value = e.message || '加载失败' }
  finally { loading.value = false }
}
onMounted(load)

async function createUser() {
  msg.value = ''; err.value = ''
  if (!form.value.username || !form.value.password) { err.value = '请填写用户名和密码'; return }
  creating.value = true
  try {
    await userApi.create({ ...form.value })
    form.value = { username: '', password: '', role: 'USER' }
    msg.value = '账号已开通'
    await load()
  } catch (e) { err.value = e.message || '开通失败' }
  finally { creating.value = false }
}

function openEdit(u) {
  editTarget.value = u
  editPwd.value = ''
  editRole.value = u.role
  editEnabled.value = !!u.enabled
}

async function saveEdit() {
  msg.value = ''; err.value = ''
  try {
    const data = { role: editRole.value, enabled: editEnabled.value }
    if (editPwd.value) data.password = editPwd.value
    await userApi.update(editTarget.value.id, data)
    editTarget.value = null
    msg.value = '账号已更新'
    await load()
  } catch (e) { err.value = e.message || '更新失败' }
}

async function removeUser(u) {
  if (!confirm(`确认删除账号「${u.username}」？此操作不可撤销。`)) return
  msg.value = ''; err.value = ''
  try { await userApi.remove(u.id); msg.value = '账号已删除'; await load() }
  catch (e) { err.value = e.message || '删除失败' }
}

async function changeMyPassword() {
  msg.value = ''; err.value = ''
  if (!myOld.value || !myNew.value) { err.value = '请填写原密码和新密码'; return }
  try {
    await authApi.changePassword(myOld.value, myNew.value)
    myOld.value = ''; myNew.value = ''
    msg.value = '密码已修改'
  } catch (e) { err.value = e.message || '修改失败' }
}

function logout() { auth.logout(); router.push('/login') }
</script>

<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1>账号管理</h1>
        <p class="muted">开通账号、重置密码、管理角色与启用状态</p>
      </div>
      <router-link to="/" class="btn">返回水库名录</router-link>
    </div>

    <p v-if="msg" class="ok">{{ msg }}</p>
    <p v-if="err" class="error">{{ err }}</p>

    <div class="users-grid">
      <!-- 开通账号 -->
      <section class="panel">
        <h2>开通新账号</h2>
        <label>用户名<input v-model="form.username" placeholder="至少 3 位" /></label>
        <label>初始密码<input v-model="form.password" type="password" placeholder="至少 6 位" /></label>
        <label>角色
          <select v-model="form.role">
            <option value="USER">普通用户（只读）</option>
            <option value="ADMIN">管理员（可导入、管理账号）</option>
          </select>
        </label>
        <button class="btn primary" :disabled="creating" @click="createUser">{{ creating ? '开通中…' : '开通账号' }}</button>
      </section>

      <!-- 修改自己密码 -->
      <section class="panel">
        <h2>修改我的密码</h2>
        <p class="muted small">当前账号：{{ auth.user?.username }}</p>
        <label>原密码<input v-model="myOld" type="password" /></label>
        <label>新密码<input v-model="myNew" type="password" placeholder="至少 6 位" /></label>
        <button class="btn" @click="changeMyPassword">修改密码</button>
      </section>
    </div>

    <!-- 用户列表 -->
    <section class="panel">
      <h2>账号列表</h2>
      <p v-if="loading">加载中…</p>
      <table v-else class="user-table">
        <thead>
          <tr><th>ID</th><th>用户名</th><th>角色</th><th>状态</th><th>操作</th></tr>
        </thead>
        <tbody>
          <tr v-for="u in users" :key="u.id">
            <td>{{ u.id }}</td>
            <td>{{ u.username }}</td>
            <td><span :class="['badge', u.role === 'ADMIN' ? 'badge-admin' : '']">{{ u.role }}</span></td>
            <td>{{ u.enabled ? '启用' : '禁用' }}</td>
            <td class="ops">
              <button class="link" @click="openEdit(u)">编辑/重置密码</button>
              <button class="link danger" @click="removeUser(u)">删除</button>
            </td>
          </tr>
        </tbody>
      </table>
    </section>

    <!-- 编辑弹层 -->
    <div v-if="editTarget" class="modal-mask" @click.self="editTarget = null">
      <div class="modal-box">
        <h2>编辑账号：{{ editTarget.username }}</h2>
        <label>角色
          <select v-model="editRole">
            <option value="USER">普通用户</option>
            <option value="ADMIN">管理员</option>
          </select>
        </label>
        <label>状态
          <select v-model="editEnabled">
            <option :value="true">启用</option>
            <option :value="false">禁用</option>
          </select>
        </label>
        <label>重置密码（留空则不修改）<input v-model="editPwd" type="password" /></label>
        <div class="modal-actions">
          <button class="btn" @click="editTarget = null">取消</button>
          <button class="btn primary" @click="saveEdit">保存</button>
        </div>
      </div>
    </div>
  </div>
</template>
