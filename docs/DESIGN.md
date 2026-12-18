# 深圳水库生物调查数据统计平台 — UI/UX 设计规范

> 版本 v1.0 · 移动优先 · WCAG 2.2 AA · 面向水库生态调查数据的录入、筛选、调阅与导出

---

## 1. 产品与信息架构

| 层级 | 页面/视图 | 说明 |
|---|---|---|
| L0 | 登录门 Login（本机演示） | 注册/登录切换、用户名与密码（加盐哈希存储）、演示性质提示；未登录时拦截全部页面 |
| L1 | 封面首页 Cover | 全屏水槽/山体意象头图、平台标题、统计概览（水库数/记录数/年份跨度）、"进入数据库"主按钮；右上角用户名与退出 |
| L2 | 水库列表 Library | 水库卡片网格（名称、所属流域、记录条数、覆盖年份）、全局搜索、流域筛选 |
| L3 | 水库详情 Detail（浮层） | 点击水库卡片弹出。顶部 6 类数据 Tab：浮游植物 / 浮游动物 / 鱼类 / 水质 / 湖库岸带 / 缓冲带面积 |
| L4 | 数据表 Table | 每类数据按 年份 + 水期（枯水期/丰水期）筛选，展示表格与统计卡，支持"导出 Excel（筛选后）" |

六类数据全部按「年份 + 水期」组织；每年固定枯水期、丰水期两期。

---

## 2. 移动优先布局与断点

基线从 320px 起步，单列布局；随空间增大渐进增强。

| 断点 | 范围 | 布局行为 |
|---|---|---|
| `xs` | 320–575px | 单列；卡片全宽；表格横向滚动（首列 sticky）；浮层为全屏 bottom-sheet |
| `sm` | ≥576px | 单列居中，最大宽度收拢；筛选控件两列排列 |
| `md` | ≥768px | 水库卡片 2 列；表格可完整展示主要列；浮层居中 modal |
| `lg` | ≥992px | 水库卡片 3 列；详情浮层宽 960px |
| `xl` | ≥1200px | 水库卡片 4 列；内容最大宽度 1280px 居中 |

栅格实现：

```css
/* 免媒体查询的响应式网格 */
.reservoir-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(280px, 1fr)); gap: 16px; }
```

页面结构用 Grid（页面骨架），组件内部用 Flexbox。间距全部取 8px 基线倍数：4 / 8 / 12 / 16 / 24 / 32 / 48 / 64。

---

## 3. 配色方案

主题取「水库青 + 洁净水」，主色用于品牌与操作，语义色用于水期区分（不单靠颜色传达信息，均配文字/图标）。

### 主色阶（Teal / 水库青）

| Token | 色值 | 用途 |
|---|---|---|
| primary-50 | #F0FDFA | 浅底色、选中行背景 |
| primary-100 | #CCFBF1 | 标签底、hover 浅色 |
| primary-200 | #99F6E4 | 图表浅色、分隔强调 |
| primary-300 | #5EEAD4 | 图表系列 2 |
| primary-400 | #2DD4BF | 图标点缀 |
| primary-500 | #14B8A6 | 品牌基准 |
| primary-600 | #0D9488 | 链接、次级按钮 |
| primary-700 | #0F766E | **主按钮/主色**（白字对比 5.47:1 ✅） |
| primary-800 | #115E59 | hover 态（白字对比 7.58:1 ✅） |
| primary-900 | #134E4A | 标题深色、头图叠加 |

### 中性色（Slate）

| Token | 色值 | 用途 |
|---|---|---|
| ink-900 | #0F172A | 正文主色（白底 17.85:1 ✅） |
| ink-700 | #334155 | 次级正文 |
| ink-500 | #64748B | 辅助文字（白底 4.76:1 ✅ 达 AA） |
| ink-300 | #CBD5E1 | 边框 |
| ink-100 | #F1F5F9 | 表头/斑马纹底 |
| ink-50 | #F8FAFC | 页面底色 |
| white | #FFFFFF | 卡片/浮层底 |

### 语义色

| Token | 色值 | 用途 | 对比度 |
|---|---|---|---|
| success | #15803D | 成功提示 | 白底 5.1:1 ✅ |
| error | #B91C1C | 错误/删除 | 白底 6.5:1 ✅ |
| warning | #B45309 | 警告（枯水期标签底 Amber） | 白底 5.02:1 ✅ |
| info | #1D4ED8 | 丰水期标签（底 #EFF6FF） | 6.16:1 ✅ |

水期标签：`丰水期` = 蓝色胶囊（info），`枯水期` = 琥珀胶囊（warning），同时带水滴/太阳图标，避免仅靠颜色区分。

---

## 4. 字体系统

最多两种字体：中文系统字体栈 + 数字等宽字体。8px 模块化刻度。

```css
--font-sans: "PingFang SC", "Microsoft YaHei", "Noto Sans SC", system-ui, sans-serif;
--font-num: "SF Mono", "Roboto Mono", ui-monospace, monospace; /* 表格数字对齐 */
```

| 层级 | 字号/行高 | 字重 | 用途 |
|---|---|---|---|
| display | 40/48px | 700 | 封面主标题（移动端 28/36px） |
| h1 | 30/38px | 700 | 列表页标题 |
| h2 | 24/32px | 600 | 浮层标题、分组标题 |
| h3 | 18/26px | 600 | 卡片标题 |
| body-lg | 16/24px | 400 | 引导文案 |
| body | 14/22px | 400 | 正文、表格内容 |
| caption | 12/18px | 500 | 标签、辅助信息 |

表格中的数量、生物量等数值统一用 `font-num` + 右对齐，便于纵向比较。

---

## 5. 组件清单与状态

| 组件 | 状态 |
|---|---|
| Button 主/次/文字按钮 | default / hover / active / focus-visible / disabled / loading |
| SearchInput 搜索框 | default / focus / filled / clear / empty-result |
| Select 年份/水期筛选 | default / open / selected / disabled |
| ReservoirCard 水库卡 | default / hover(抬升) / focus / selected |
| Tab 六类数据切换 | inactive / active / focus / 键盘左右切换 |
| DataTable 数据表 | 空态 / 加载骨架 / 常规 / 斑马纹 / sticky 首列 |
| StatCard 统计概览 | 数值加载动画 / 单位 |
| Modal / BottomSheet 浮层 | enter / open / exit / 全屏（移动端） |
| Toast 轻提示 | success / error / info |
| FileInput 导入 Excel | idle / dragover / parsing / done / error |

---

## 6. 微交互参数

- 按钮 hover：`scale(1.05)`；active：`scale(0.95)`；时长 `0.2s`，`ease-out`。
- 卡片 hover：`translateY(-4px)` + 阴影加深；时长 `0.25s`。
- 浮层进入：`opacity 0→1` + `translateY(16px)→0`；时长 `0.25s`。
- 骨架屏：渐变背景位移动画；数值卡计数动画 `0.6s`。
- 仅动画 `transform` 与 `opacity`（GPU 加速）；`prefers-reduced-motion` 下全部关闭。

---

## 7. 无障碍检查清单（WCAG 2.2 AA）

- [x] 正文对比度 ≥ 4.5:1，大字号/UI 组件 ≥ 3:1（已逐项计算，见配色表）
- [x] 所有交互元素可键盘操作，Tab 顺序符合视觉顺序，焦点可见（`:focus-visible` 2px outline）
- [x] 浮层支持 `Esc` 关闭、焦点陷阱、关闭后焦点回归触发元素
- [x] Tab 组件支持 `←/→` 方向键切换，`role="tablist"` + `aria-selected`
- [x] 语义化 HTML：`header/main/section/nav/table`，表格含 `<caption>` 与 `<th scope>`
- [x] 水期、状态等不仅靠颜色，配文字标签与图标
- [x] 图片/图标按钮提供 `aria-label`
- [x] 表单控件均有 `<label>` 关联
- [x] 移动端表格可横向滚动，不截断数据
- [x] `prefers-reduced-motion` 尊重系统减弱动效设置

---

## 8. 数据字段定义

## 9. 账号登录（本机演示门）

用户选择了本机登录方案（云服务确认框未批准）。实现要点：

- 首次访问引导创建本机账号；已有账号时显示登录页；两种模式可切换。
- 密码以 `salt + SHA-256` 加盐哈希存储（非安全上下文自动回退到纯 JS 哈希），不明文保存密码。
- 会话用 `sessionStorage` 保持，刷新不丢失；右上角显示用户名并可退出登录。
- 未登录时强制显示登录门，拦截主站全部页面。
- **重要限制**：账号仅存于当前浏览器，不具备服务端鉴权、密码找回、跨设备同步等真实安全能力，页面内已明确标注。若需正式账号体系，需开通云服务启用 Auth 模块。

生物类（浮游植物/浮游动物/鱼类）统一列：

`采样日期 | 所属流域 | 水期 | 点位 | 序号 | 目 | 科 | 属 | 种 | 拉丁文名 | 数量（尾） | 生物量(g) | 总数量（尾） | 总生物量(g)`

其他三类（水质/湖库岸带/缓冲带面积）保留前 5 个公共列，并按类别扩展专有列（详见 `data.js` 的 CATEGORY_META.columns），保证筛选与导出逻辑一致。
