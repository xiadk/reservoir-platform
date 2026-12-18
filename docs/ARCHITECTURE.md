# 深圳水库生物调查数据平台 — 企业级架构方案

> 技术栈：Spring Boot 3.3.5 + Vue 3 + MySQL 8.0 + MyBatis-Plus + JWT
> 目标：把现有本地原型升级为多人协作、可鉴权、可持续运维的企业服务平台。
> 版本 v1.0 · 2026-12-19

---

## 1. 项目目标与约束确认

| 维度 | 结论 |
|---|---|
| 项目目标 | 水库调查数据（六类：浮游植物/浮游动物/鱼类/水质/湖库岸带/缓冲带面积）集中存储、按年份+水期检索、筛选后导出 Excel |
| 使用人群 | 内部科研人员（查询/导出）+ 数据管理员（导入/新增/删除）+ 系统管理员（用户与权限） |
| 访问规模 | 预计内部 20–100 人，数据量级：12 水库 × 6 类 × 7 年 × 2 期 × 若干点位 ≈ 数千至十万条 |
| 部署环境 | 本方案同时给出 dev（本机 H2/MySQL）与 prod（Linux + Docker + Nginx + MySQL 8）两套配置 |
| 关键约束 | 需真实账号登录与角色权限；数据可审计；Excel 导入导出；移动端友好 |

> 若上述假设与实际不符（如并发规模、是否有内网门户单点登录），需相应调整鉴权与部署方案。

---

## 2. 技术选型对比

### 2.1 后端框架

| 方案 | 优点 | 缺点 | 适用 |
|---|---|---|---|
| Spring Boot 3.x（推荐） | 生态最全、稳定、招人容易、Java 21 支持好 | 启动略慢、依赖较多 | 企业后台、REST API |
| Spring Boot 2.7 | 兼容性好、老系统常见 | 已停止主线维护 | 存量系统 |
| Quarkus / Micronaut | 启动快、内存低 | 生态与团队熟悉度较低 | Serverless / 云原生极致场景 |

**结论**：选 Spring Boot 3.3.5 + Java 21（LTS），兼顾稳定与长期支持。

### 2.2 ORM 层

| 方案 | 优点 | 缺点 |
|---|---|---|
| MyBatis-Plus（推荐） | CRUD  zero-SQL、条件构造器适合多条件筛选、分页插件成熟、SQL 可控 | 复杂关联需手写 SQL |
| Spring Data JPA | 领域模型清晰、自动建表 | 动态多条件筛选与复杂导出较繁琐 |
| 纯 MyBatis | 完全可控 | 样板代码多 |

**结论**：MyBatis-Plus，六类数据的联合筛选用 `QueryWrapper` 动态拼接。

### 2.3 鉴权

| 方案 | 优点 | 缺点 |
|---|---|---|
| Spring Security + JWT（推荐） | 标准、无状态、前后端分离友好 | 需自行处理刷新与登出失效 |
| Session + Cookie | 服务端可控、可即时失效 | 跨域与集群需共享 Session（Redis） |
| Sa-Token | 国产、API 简洁、功能全 | 生态与国际社区较小 |

**结论**：Spring Security + JJWT。角色 `ADMIN` / `USER`，接口级授权。生产建议加 Redis 黑名单实现登出失效与 token 刷新（见 §9）。

### 2.4 Excel

选用 **EasyExcel 3.3.2**（阿里）：流式读写、内存低、适合万级导出；表头按类别元数据动态生成。

### 2.5 前端

Vue 3 + Vite + TypeScript + Pinia + Vue Router + Element Plus。现有原生 HTML 原型可逐步迁移，接口契约见 §6。

---

## 3. 总体架构

```
浏览器 (Vue 3 / 现有原生前端)
   │  HTTPS / REST JSON
   ▼
Nginx  ── 静态资源托管 + /api 反向代理 + gzip + TLS 终止
   │
   ▼
Spring Boot 应用 (jar, 8080)
   ├─ Security Filter Chain  ── JWT 校验
   ├─ Controller 层          ── 参数校验 / 统一返回
   ├─ Service 层             ── 业务逻辑 / 事务
   ├─ Mapper 层 (MyBatis-Plus)
   └─ MySQL 8.0  ── sys_user / reservoir / survey_record
```

分层职责：

- **Controller**：只做参数校验与 DTO/VO 转换，不写业务。
- **Service**：业务规则、事务边界（`@Transactional`）。
- **Mapper**：数据访问，动态条件构造集中在此。
- **Common**：统一返回 `Result<T>`、分页 `PageResult<T>`、全局异常处理。

---

## 4. 数据库设计

### 4.1 表结构

| 表 | 说明 |
|---|---|
| `sys_user` | 用户：用户名、BCrypt 密码、角色（ADMIN/USER）、启用状态 |
| `reservoir` | 水库主数据：编码、名称、所属流域、行政区 |
| `survey_record` | 调查记录主表：公共列 + 六类专有列（品类字段以 `payload_json` 存储，兼顾灵活与索引） |

**为什么这样设计**：六类数据共享「采样日期/流域/水期/点位/序号」公共列，专有列差异大。采用「公共列固定 + 专有字段 JSON」的混合模式，既能对公共条件建索引高效筛选，又避免為六类建六张表导致导入导出逻辑重复。`payload_json` 由 `category` 决定结构，前端展示列由元数据驱动（见 §4.3）。

### 4.2 核心 DDL（详见 `sql/schema.sql`）

```sql
CREATE TABLE survey_record (
  id            BIGINT PRIMARY KEY AUTO_INCREMENT,
  reservoir_id  BIGINT NOT NULL,
  category      VARCHAR(32) NOT NULL COMMENT 'phytoplankton/zooplankton/fish/water/littoral/buffer',
  sample_date   DATE NOT NULL,
  year          INT NOT NULL,
  period        VARCHAR(8) NOT NULL COMMENT '丰水期/枯水期',
  basin         VARCHAR(64),
  site          VARCHAR(64),
  seq_no        INT,
  payload_json  JSON NOT NULL COMMENT '品类专有字段',
  created_by    BIGINT,
  created_at    DATETIME DEFAULT CURRENT_TIMESTAMP,
  updated_at    DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_res_cat_year_period (reservoir_id, category, year, period),
  INDEX idx_sample_date (sample_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

### 4.3 字段元数据驱动

后端提供 `GET /api/meta/categories`，返回每类的列定义（key、label、类型），前端据此渲染表格与 Excel 表头，前后端列定义单一来源，避免不一致。生物三类的列严格对齐用户原始表格：

`采样日期 | 所属流域 | 水期 | 点位 | 序号 | 目 | 科 | 属 | 种 | 拉丁文名 | 数量（尾）| 生物量(g) | 总数量（尾）| 总生物量(g)`

---

## 5. 模块划分与目录结构

```
backend/
├── pom.xml
├── src/main/java/com/pcxx/reservoir/
│   ├── ReservoirApplication.java
│   ├── common/        Result, ResultCode, PageResult, BusinessException, GlobalExceptionHandler
│   ├── config/        SecurityConfig, MybatisPlusConfig, CorsConfig, OpenApiConfig
│   ├── security/      JwtTokenProvider, JwtAuthFilter, LoginUser
│   ├── module/
│   │   ├── auth/      AuthController, AuthService, dto, vo
│   │   ├── reservoir/ ReservoirController, ReservoirService, entity, vo
│   │   └── record/    RecordController, RecordService, entity, dto, vo, meta
│   └── util/          ExcelUtil, CategoryMeta
├── src/main/resources/
│   ├── application.yml
│   ├── application-dev.yml   (H2 内存库，开箱即跑)
│   └── application-prod.yml  (MySQL 8)
├── sql/schema.sql
└── README.md
```

---

## 6. API 设计

统一前缀 `/api`，统一返回 `{"code":200,"message":"ok","data":...}`。除登录/注册/元数据外均需 `Authorization: Bearer <token>`。

| 方法 | 路径 | 说明 | 权限 |
|---|---|---|---|
| POST | `/api/auth/register` | 注册 | 公开（prod 可关闭） |
| POST | `/api/auth/login` | 登录，返回 JWT | 公开 |
| GET | `/api/auth/me` | 当前用户 | 登录 |
| GET | `/api/meta/categories` | 六类元数据 | 登录 |
| GET | `/api/reservoirs` | 水库列表（含各类计数） | 登录 |
| GET | `/api/records` | 分页筛选：reservoirId/category/year/period/site/keyword/page/size | 登录 |
| GET | `/api/records/stats` | 按当前筛选聚合统计 | 登录 |
| POST | `/api/records` | 新增记录 | ADMIN |
| DELETE | `/api/records/{id}` | 删除记录 | ADMIN |
| POST | `/api/records/import` | Excel 导入（multipart） | ADMIN |
| GET | `/api/records/export` | 按当前筛选导出 Excel | 登录 |

**筛选契约**：前端把筛选条件作为 query 参数传给 `/api/records` 与 `/api/records/export`，两者使用同一个 `RecordQuery` 对象构造 WHERE 条件，保证「所见即所得」的导出。

---

## 7. 鉴权与权限

- 密码 BCrypt 加盐哈希，永远不明文存储。
- 登录成功后签发 JWT（JJWT 0.12.6，HS256，默认 24h），前端存 localStorage 并在请求头携带。
- `JwtAuthFilter` 解析 token → 构造 `LoginUser`（含角色）放入 SecurityContext。
- 方法级授权：`@PreAuthorize("hasRole('ADMIN')")` 保护写操作。
- 首次启动自动创建管理员账号（`admin` / 配置指定密码），prod 强制要求修改。

---

## 8. 部署方案

### 8.1 dev（本机，开箱即跑）

```bash
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=dev
# 服务 http://localhost:8080  Swagger: /swagger-ui.html
```
dev 使用 H2 内存库，启动时自动建表并灌入少量示例数据，无需安装 MySQL。

### 8.2 prod（Linux + Docker + Nginx + MySQL 8）

```bash
# 1. 初始化数据库
mysql -uroot -p < sql/schema.sql

# 2. 构建
mvn -DskipTests clean package

# 3. 运行（示例）
java -jar target/reservoir-platform-1.0.0.jar --spring.profiles.active=prod \
  --SPRING_DATASOURCE_URL='jdbc:mysql://db:3306/reservoir?useUnicode=true&characterEncoding=utf8' \
  --SPRING_DATASOURCE_USERNAME=app --SPRING_DATASOURCE_PASSWORD=xxx \
  --APP_JWT_SECRET='your-64-char-secret'

# 4. Nginx 反代 /api 到 8080，静态资源指向 Vue 构建产物 dist/
```

Nginx 关键配置：

```nginx
location /api/ { proxy_pass http://127.0.0.1:8080; proxy_set_header Host $host; }
location / { root /var/www/reservoir-ui; try_files $uri $uri/ /index.html; }
```

---

## 9. 风险提示与常见坑

| 风险/坑 | 说明与对策 |
|---|---|
| JWT 登出无法即时失效 | 无状态 token 在过期前仍有效；prod 加 Redis 黑名单或缩短有效期 |
| 密钥泄露 | `jwt.secret` 不得写死在代码/仓库；用环境变量注入，prod 强制 ≥32 字符 |
| Excel 大文件 OOM | EasyExcel 流式读写；限制上传大小（如 20MB）与行数 |
| JSON 字段查询慢 | 高频筛选条件已提升为固定列并建索引；不要在 payload 上做 LIKE 全表扫描 |
| 跨域 | dev 用 CorsConfig 放开；prod 由 Nginx 同域反代，不开通配符 CORS |
| 时间与时区 | 统一 `serverTimezone=Asia/Shanghai`，日期用 `LocalDate` |
| 中文乱码 | 连接串 `useUnicode=true&characterEncoding=utf8`，表字符集 utf8mb4 |
| 权限绕过 | 所有写接口服务端校验角色，不依赖前端隐藏按钮 |

---

## 10. dev / prod 差异对照

| 项 | dev | prod |
|---|---|---|
| 数据库 | H2 内存库，自动建表 | MySQL 8 + schema.sql 初始化 |
| JWT 密钥 | 内置默认值方便调试 | 环境变量强制注入 |
| 注册接口 | 开放 | 默认关闭，由管理员创建用户 |
| Swagger | 开启 | 可关闭或加 IP 白名单 |
| 日志 | DEBUG，控制台 | INFO，落文件 + 轮转 |
| CORS | 放开本地 5173 | 同域反代，不开放 |

---

## 11. 落地路线（建议分三期）

1. **本期**：后端 API + JWT 鉴权 + 六类数据 CRUD/筛选/导出 + 元数据接口；同时提供 Vue 3 对接脚手架（`frontend-vue/`），原生原型可继续作为应急静态版。
2. **二期**：把 Vue 脚手架扩展为完整界面（角色管理、导入批次与审计日志）。
3. **三期**：Redis 缓存与 token 刷新、数据可视化看板、Docker Compose 一键部署、CI/CD。

> 本次已实际交付并验证：`backend/` 可编译运行、核心 API 全部通过冒烟测试；`frontend-vue/` 可构建，登录→名录→数据页全链路浏览器验证无错误。
