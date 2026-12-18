import request from './request'

export const authApi = {
  login: (username, password) => request.post('/auth/login', { username, password }),
  register: (username, password) => request.post('/auth/register', { username, password }),
  me: () => request.get('/auth/me'),
}

export const metaApi = {
  categories: () => request.get('/meta/categories'),
}

export const reservoirApi = {
  list: () => request.get('/reservoirs'),
}

// 列表/统计/导出共用同一组筛选参数，保证「所见即所得」
export const recordApi = {
  page: (params) => request.get('/records', { params }),
  stats: (params) => request.get('/records/stats', { params }),
  create: (data) => request.post('/records', data),
  remove: (id) => request.delete(`/records/${id}`),
  // 导出直接用带 token 的 URL 触发浏览器下载
  exportUrl: (params) => {
    const q = new URLSearchParams(params).toString()
    return `/api/records/export?${q}`
  },
}
