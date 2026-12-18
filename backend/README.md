# reservoir-platform 后端服务

深圳水库生物调查数据平台 Spring Boot 后端。

## 技术栈

Spring Boot 3.3.5 · Java 21 · MyBatis-Plus 3.5.7 · MySQL 8 / H2 · JJWT 0.12.6 · EasyExcel 3.3.2 · springdoc 2.6.0

## 一、快速启动（dev，零外部依赖）

```bash
cd backend
mvn -DskipTests clean package
java -jar target/reservoir-platform-1.0.0.jar --spring.profiles.active=dev
```

- 服务地址：`http://localhost:8080`
- Swagger：`http://localhost:8080/swagger-ui.html`
- H2 控制台：`http://localhost:8080/h2-console`（JDBC URL `jdbc:h2:mem:reservoir`，用户 `sa`，空密码）
- dev 使用 H2 内存库，自动建表并灌入示例数据；启动日志会打印默认账号密码。

默认账号（可用环境变量 `APP_ADMIN_PASSWORD` / `APP_DEMO_PASSWORD` 覆盖）：

| 用户名 | 密码 | 角色 | 权限 |
|---|---|---|---|
| admin | Admin@123456 | ADMIN | 全部，含新增/删除/导入 |
| demo | Demo@123456 | USER | 查询/统计/导出 |

## 二、生产启动（MySQL 8）

```bash
# 1. 初始化库表
mysql -uroot -p < backend/sql/schema.sql

# 2. 构建
mvn -DskipTests clean package

# 3. 以 prod 运行（敏感配置全部走环境变量）
java -jar target/reservoir-platform-1.0.0.jar --spring.profiles.active=prod \
  --SPRING_DATASOURCE_URL='jdbc:mysql://127.0.0.1:3306/reservoir?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai' \
  --SPRING_DATASOURCE_USERNAME=reservoir \
  --SPRING_DATASOURCE_PASSWORD='your-db-password' \
  --APP_JWT_SECRET='a-very-long-random-secret-at-least-32-chars'
```

生产必须设置 `APP_JWT_SECRET`（≥32 字符），否则启动失败。生产 `sql.init.mode=never`，表结构由 `sql/schema.sql` 手工管理。

## 三、接口速查

| 方法 | 路径 | 说明 | 权限 |
|---|---|---|---|
| POST | `/api/auth/login` | 登录，返回 JWT | 公开 |
| POST | `/api/auth/register` | 注册（USER） | 公开 |
| GET | `/api/auth/me` | 当前用户 | 登录 |
| GET | `/api/meta/categories` | 六类列定义 | 登录 |
| GET | `/api/reservoirs` | 水库列表+统计 | 登录 |
| GET | `/api/records` | 分页筛选 | 登录 |
| GET | `/api/records/stats` | 筛选统计 | 登录 |
| GET | `/api/records/export` | 导出筛选结果 Excel | 登录 |
| POST | `/api/records` | 新增记录 | ADMIN |
| DELETE | `/api/records/{id}` | 删除记录 | ADMIN |
| POST | `/api/records/import` | Excel 导入 | ADMIN |

筛选参数（列表/统计/导出共用）：`reservoirId` `category` `year` `period` `site` `keyword` `page` `size`。

## 四、自测命令

```bash
# 登录取 token
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"Admin@123456"}' | jq -r .data.token)

# 六类元数据 / 水库列表 / 筛选 / 导出
curl -s http://localhost:8080/api/meta/categories -H "Authorization: Bearer $TOKEN"
curl -s http://localhost:8080/api/reservoirs -H "Authorization: Bearer $TOKEN"
curl -s 'http://localhost:8080/api/records?reservoirId=1&category=phytoplankton' -H "Authorization: Bearer $TOKEN"
curl -s -o out.xlsx 'http://localhost:8080/api/records/export?reservoirId=1&category=phytoplankton' -H "Authorization: Bearer $TOKEN"
```

## 五、常见问题

- **端口占用**：`-Dserver.port=8081`。
- **Maven 拉不到依赖**：`pom.xml` 已配置阿里云镜像；公司内网可改为自有 Nexus。
- **H2 启动报 `year` 语法错误**：dev JDBC URL 已加 `NON_KEYWORDS=YEAR`，勿删除。
- **springdoc 启动报 `LiteWebJarsResourceResolver`**：springdoc 版本必须与 Boot 3.3.x 匹配（2.6.0）；2.8.x 需要 Boot 3.4+。
- **循环依赖**：`PasswordEncoder` 已独立到 `PasswordConfig`，`AuthService` 登录直接校验密码，勿改回注入 `AuthenticationManager`。
