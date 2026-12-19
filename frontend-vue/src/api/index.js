import request from './request'

export const authApi = {
  login: (username, password) => request.post('/auth/login', { username, password }),
  register: (username, password) => request.post('/auth/register', { username, password }),
  me: () => request.get('/auth/me'),
  changePassword: (oldPassword, newPassword) => request.post('/auth/change-password', { oldPassword, newPassword }),
}

// 管理员：账号管理
export const userApi = {
  list: () => request.get('/auth/users'),
  create: (data) => request.post('/auth/users', data),
  update: (id, data) => request.put(`/auth/users/${id}`, data),
  remove: (id) => request.delete(`/auth/users/${id}`),
}

export const metaApi = {
  categories: () => request.get('/meta/categories'),
}

export const reservoirApi = {
  list: () => request.get('/reservoirs'),
  create: (data) => request.post('/reservoirs', data),
  remove: (id) => request.delete(`/reservoirs/${id}`),
}

// 列表/统计/导出共用同一组筛选参数，保证「所见即所得」
export const recordApi = {
  page: (params) => request.get('/records', { params }),
  stats: (params) => request.get('/records/stats', { params }),
  create: (data) => request.post('/records', data),
  update: (id, data) => request.put(`/records/${id}`, data),
  remove: (id) => request.delete(`/records/${id}`),
  // 智能导入：自动识别重复表头/日期序列号/点位
  importSmart: (file, category) => {
    const fd = new FormData()
    fd.append('file', file)
    if (category) fd.append('category', category)
    return request.post('/records/import-smart', fd, { headers: { 'Content-Type': 'multipart/form-data' } })
  },
  // 导出直接用带 token 的 URL 触发浏览器下载
  exportUrl: (params) => {
    const q = new URLSearchParams(params).toString()
    return `/api/records/export?${q}`
  },
}
