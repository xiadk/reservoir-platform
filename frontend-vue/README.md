# reservoir-platform-ui（Vue 3 前端）

后端 Spring Boot API 的 Vue 3 对接脚手架，实现登录 → 水库名录 → 六类数据表格/筛选/统计/导出。

## 运行

```bash
cd frontend-vue
npm install
npm run dev       # http://localhost:5173，/api 自动代理到 127.0.0.1:8080
npm run build     # 产物在 dist/，交给 Nginx 托管
```

需先启动后端（见 `../backend/README.md`）。

## 结构

```
src/
├── api/
│   ├── request.js     axios 封装：注入 JWT、拆包 Result、401 跳登录
│   └── index.js       auth / meta / reservoir / record 接口
├── router/index.js    路由 + 登录守卫（meta.requiresAuth）
├── stores/auth.js     Pinia：token/user 持久化、login/logout、isAdmin
├── views/
│   ├── LoginView.vue  登录页
│   ├── HomeView.vue   水库名录卡片
│   └── RecordsView.vue 六类数据 Tab + 筛选 + 表格 + 统计 + 导出
└── styles.css         复用设计规范（水库青主色、移动优先）
```

## 关键设计点

- **列定义单一来源**：表格列由 `GET /api/meta/categories` 返回，后端 Excel 导出用同一份元数据，前后端列完全一致。
- **所见即所得的导出**：列表、统计、导出共用同一个 `filters` 对象拼接 query 参数。
- **导出下载**：用 `window.location.href = exportUrl` 携带 header 里的 token；生产若需更严谨，可改为后端返回文件 URL 或前端 fetch blob 下载。
- **权限**：`auth.isAdmin()` 控制新增/删除按钮的显示；服务端 `@PreAuthorize` 才是真正的权限边界。

## 从原生 HTML 原型迁移

现有 `../index.html`（原生 JS + localStorage）可保留为静态应急版。迁移路径：把 `data.js` 的 CATEGORY_META 与后端 `CategoryRegistry` 对齐 → 用 `api/*.js` 替换本地 localStorage 读写 → 逐步把封面/名录/详情搬成 Vue 视图。
