# 本草济世 · 中医商城 TCM Mall

![本草济世商城轮播图，青瓷药臼与人参、黄芪、当归、枸杞](tcm-mall-frontend/public/images/banners/banner-herbs.png)

一个以中药材、茶饮和养生器具为主题的前后端分离商城。顾客可以从一句「想给父母挑一款新会陈皮」开始，比较在售商品、下单并跟踪物流。运营人员按角色管理商品、入库、发货与退款，最终在看板上核对销售和库存变化。

**Spring Boot 3.3.5 · Java 17 · MyBatis · MySQL 8.0 / H2 · Vue 3 · Pinia · Element Plus · Vite**

[快速启动](#快速启动) · [演示账号与权限](#演示账号与权限) · [本草智能导购](#本草智能导购) · [接口与测试](#接口与测试)

## 核心亮点

| 场景 | 实现与演示要点 |
| --- | --- |
| 新中式本草美学 UI | 米白底色、草木绿和朱红点缀搭配宋体标题。轮播图与商品图随前端发布，商品目录包含产地、规格、性味、用法和禁忌等字段。 |
| 交易闭环 | 购物车结算或立即购买 → 模拟支付 → 后台发货 → 确认收货 → 评价。支持待付款取消、退款申请与审核、采购入库和订单 CSV 导出。支付只模拟状态变化，不发生真实扣款。 |
| 防越权与原子库存 | 后端校验地址、购物车和订单归属。下单事务按商品顺序扣减库存，SQL 同时检查在售状态和 `stock >= 购买数量`，任一项失败即回滚。取消未支付订单或批准退款时回补库存。 |
| JWT + BCrypt + RBAC | BCrypt 校验密码，JWT 默认有效期 7 天。每次受保护请求校验账号状态、令牌版本和当前授权。后台接口还须通过 `@RequirePermission` 权限码检查，未声明权限的管理接口默认拒绝访问。 |
| AI 本草导购 | 按用户意图检索有库存的商品和商城规则，结合最近对话生成回答。支持 DeepSeek、本地 RAG 兜底和 SSE 增量输出，推荐商品卡片来自数据库。 |
| ECharts 数据看板 | `GET /api/admin/dashboard` 提供近 7 日销售趋势、分类销售额、热销商品、待发货与待退款数量。无成交日期补零，已批准退款的订单不计入营收。 |

## 系统架构

```mermaid
flowchart LR
    U["顾客 / 运营人员"] --> Web["浏览器 · Vue 3 + Pinia"]
    Web -->|Compose · 5173| NG["Nginx · 80"]
    Web -->|本地开发 · 5173| V["Vite"]
    NG -->|API · SSE · 上传资源| App["Spring Boot · 8080"]
    V -->|开发代理| App
    App --> Auth["JWT 鉴权与 RBAC"]
    Auth --> Biz["交易 / 库存 / 运营"]
    Biz --> Mapper["MyBatis"]
    App --> AI["本草导购 · 目录检索"]
    AI --> Mapper
    AI --> Local["本地规则与推荐"]
    AI -. 可选 .-> DS["DeepSeek"]
    Mapper --> DB[("MySQL 8.0 或内存 H2")]
    App --> Files[("上传目录")]
```

```text
.
├── docker-compose.yml                 # MySQL、Spring Boot、Nginx
├── .env.example                       # Compose 环境变量模板
├── tcm-mall-backend/
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/tcmmall/     # controller、interceptor、security、service、mapper
│       ├── main/resources/            # application*.yml、mapper XML、db/h2/
│       └── test/java/com/tcmmall/     # MockMvc 集成测试
├── tcm-mall-frontend/
│   ├── Dockerfile
│   ├── nginx.conf
│   ├── public/images/                 # 轮播图与商品图
│   └── src/                           # api、store、router、components、views
└── tcm-mall-sql/tcm_mall.sql          # MySQL 空库建表与演示数据
```

## 快速启动

以下命令使用 **PowerShell**，每个新终端都从仓库根目录开始。三种方式任选其一，避免同时占用 `5173`。

| 方式 | 本机准备 | 数据生命周期 |
| --- | --- | --- |
| Docker Compose | Docker 引擎与 Compose v2.17+，使用 Linux 容器 | MySQL 与上传文件分别保存在命名卷中 |
| H2 本地演示 | JDK 17、Maven 3.9、Node.js（推荐 22.22.2 或更新的 22.x）、npm | 每次重启后端重新初始化内存数据库 |
| 本地 MySQL | 与 H2 方式相同，另需 MySQL 8.0 服务与客户端 | 数据保存在本机 MySQL |

### 方式一 · Docker Compose 一键部署

**首次配置**时，将 [`.env.example`](.env.example) 复制为 `.env` 并填写 `MYSQL_ROOT_PASSWORD`、`MYSQL_PASSWORD` 和 `JWT_SECRET`。也可直接运行下方命令生成配置和三个独立的随机值，已有 `.env` 时自动跳过。

```powershell
if (-not (Test-Path .env)) {
    $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
    $lines = Get-Content .env.example -Encoding UTF8 | ForEach-Object {
        if ($_ -match '^(MYSQL_ROOT_PASSWORD|MYSQL_PASSWORD|JWT_SECRET)=$') {
            $bytes = New-Object byte[] 32
            $rng.GetBytes($bytes)
            $_ + [BitConverter]::ToString($bytes).Replace('-', '')
        } else { $_ }
    }
    $rng.Dispose()
    New-Item -Path .env -ItemType File -Value ($lines -join [Environment]::NewLine) | Out-Null
}
```

**构建并启动**前先检查配置，`--wait` 会等待三个服务通过健康检查。

```powershell
docker compose config --quiet
docker compose up -d --build --wait
docker compose ps
docker compose exec frontend nginx -t
```

打开 [商城首页](http://localhost:5173/) 或 [健康检查](http://localhost:5173/actuator/health)。如端口冲突，将 `.env` 中的 `FRONTEND_PORT` 改为可用端口，再执行 `docker compose up -d`。宿主机已有的同名环境变量优先于 `.env`。

- **首次启动**时，MySQL 在空数据卷上执行 `01-init.sql`。应用账号通过 TCP 查询评价表成功后，后端才以 `mysql` 配置启动。后端就绪后启动 Nginx，最后检查首页和经代理访问的健康接口。
- **容器网络**默认仅将 Nginx 的 HTTP 端口绑定到 `127.0.0.1`。后端与 MySQL 均不发布宿主机端口。后端以非 root 用户运行，用独立账号 `tcm_app` 连接 `mysql:3306/tcm_mall`。如确需外部访问，在完成下方安全配置后将 `.env` 的 `BIND_HOST` 指定为对外网卡地址，或用 `0.0.0.0` 监听所有 IPv4 网卡。
- **数据持久化**使用两个命名卷。`mysql_data` 保存数据库，`uploads` 挂载到 `/app/uploads`。已有数据库卷不会重复导入 SQL，也不会随 `.env` 自动更新数据库密码。
- 用 `docker compose logs --tail=100 mysql backend frontend` 查看日志。执行 `docker compose down` 可停止并移除容器，保留命名卷。

> **生产部署前必须修改 `admin` 等所有演示账号的初始密码，或禁用不用的账号。** 数据库密码和 JWT 密钥不会改变商城登录密码。请清理演示数据、配置 HTTPS 并限制 Swagger 与运维端点的访问。请勿提交 `.env`。

登录页默认显示演示账号。生产环境在根目录 `.env` 设置 `VITE_SHOW_DEMO_ACCOUNTS=false` 后执行 `docker compose up -d --build frontend`。直接用 Vite 构建时，在前端目录先执行 `$env:VITE_SHOW_DEMO_ACCOUNTS = 'false'`，再运行 `npm run build`。此开关仅隐藏快捷填充和直接登录入口，账号仍可正常登录。

### 方式二 · H2 零外部数据库演示

在 **终端 A** 启动后端。H2 自动加载 `db/h2/schema.sql` 和 `db/h2/data.sql`，无需安装 MySQL。未设置 `JWT_SECRET` 时使用进程临时密钥，重启后需重新登录。

```powershell
Set-Location .\tcm-mall-backend
mvn -B clean package -DskipTests
java -jar target/tcm-mall-backend.jar --spring.profiles.active=h2
```

在 **终端 B** 启动 Vite。首次安装或锁文件更新后执行 `npm ci`。

```powershell
Set-Location .\tcm-mall-frontend
npm ci
npm run dev -- --strictPort
```

访问 [http://localhost:5173](http://localhost:5173)。Vite 将 `/api` 和 `/uploads` 代理到 `http://localhost:8080`。本地上传文件默认写入后端工作目录的 `uploads/`，重启 H2 不会清理这些文件。

### 方式三 · 本地 MySQL 8.0 生产模式

从仓库根目录连接 MySQL，**仅在空库中执行初始化脚本**。脚本包含 `CREATE DATABASE IF NOT EXISTS tcm_mall` 和 `USE tcm_mall`。已有业务数据时请跳过导入。

```powershell
mysql --default-character-set=utf8mb4 -h 127.0.0.1 -P 3306 -u root -p
```

在 `mysql>` 提示符下执行下列命令。示例为本机应用创建专用账号，请先把占位密码换成独立随机密码。如果已有应用账号，可跳过建用户和授权两行。

```sql
SOURCE tcm-mall-sql/tcm_mall.sql
CREATE USER 'tcm_app'@'127.0.0.1' IDENTIFIED BY '替换为独立随机密码';
GRANT SELECT, INSERT, UPDATE, DELETE ON tcm_mall.* TO 'tcm_app'@'127.0.0.1';
EXIT
```

在 **终端 A** 设置连接参数并启动。直接运行 JAR 时不会自动读取仓库根目录的 `.env`。为 `JWT_SECRET` 准备至少 32 字节的随机密钥，并在重启和多实例之间保持一致。

```powershell
Set-Location .\tcm-mall-backend
$env:MYSQL_HOST = '127.0.0.1'
$env:MYSQL_PORT = '3306'
$env:MYSQL_DB = 'tcm_mall'
$env:MYSQL_USER = 'tcm_app'
$env:MYSQL_PASSWORD = [Net.NetworkCredential]::new('', (Read-Host 'MySQL 应用密码' -AsSecureString)).Password
$env:JWT_SECRET = [Net.NetworkCredential]::new('', (Read-Host 'JWT 签名密钥' -AsSecureString)).Password
mvn -B clean package -DskipTests
java -jar target/tcm-mall-backend.jar --spring.profiles.active=mysql
```

**终端 B** 复用方式二的 Vite 命令。`mysql` 是后端默认配置，Spring 不会自动建表。Vite 用于本地联调，正式发布前端时可采用方式一的 Nginx 静态部署。

## 演示账号与权限

MySQL 和 H2 的初始账号一致。以下是种子数据授予的权限，后台重新分配角色或权限后，以数据库当前授权为准。

| 用户名 | 初始密码 | 角色 | 前台购物 | 看板 | 商品、分类 | 采购入库 | 订单、退款 | 轮播、评价 | 公告 | 用户、角色、权限 |
| --- | --- | --- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| `admin` | `123456` | 系统管理员 | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| `goodsadmin` | `123456` | 商品管理员 | ✓ | ✓ | ✓ | ✓ | — | ✓ | — | — |
| `orderadmin` | `123456` | 订单管理员 | ✓ | ✓ | — | ✓ | ✓ | — | ✓ | — |
| `user` | `123456` | 普通用户 | ✓ | — | — | — | — | — | — | — |

### 推荐演示路线

1. 在 [智能导购](http://localhost:5173/ai) 询问「想给父母挑一款新会陈皮」，核对回答、推荐商品与详情页的价格和库存。
2. 用 `user` [登录](http://localhost:5173/login)，选择收货地址并下单，完成模拟支付。记下订单号，换 `orderadmin` 在 [订单管理](http://localhost:5173/admin/order) 发货，再切回 `user` 确认收货。
3. 用 `goodsadmin` 查看 [经营看板](http://localhost:5173/admin) 与商品库存。使用同一账号请求 `GET /api/admin/order/list`，可验证服务端拒绝越权操作并返回 HTTP 403。

## 本草智能导购

默认无需密钥。`CatalogRetrieval` 从问题和近期对话中提取意图与关键词，在有库存的在售商品中筛选、排序，并补充运费、下单和售后规则。`LocalAdvisor` 根据检索结果生成本地回答。

| 配置项 | 默认值 | 用途 |
| --- | --- | --- |
| `DEEPSEEK_API_KEY` | 空 | 填入有效密钥后尝试调用 DeepSeek。未配置或上游调用失败时使用 `local-rag`。 |
| `DEEPSEEK_MODEL` | `deepseek-flash` | 项目配置的模型名。可按账号实际可用模型调整。 |

- **Compose** 在根目录 `.env` 设置以上变量，执行 `docker compose up -d` 使变更生效。
- **本地 JAR** 在启动后端的 PowerShell 终端执行下方命令，再运行所选模式的 `java -jar` 命令。

```powershell
$env:DEEPSEEK_API_KEY = [Net.NetworkCredential]::new('', (Read-Host 'DeepSeek API Key' -AsSecureString)).Password
```

远端模式会把提问、部分历史与检索上下文发送给模型服务。请勿在对话中提交敏感个人信息。导购仅供选购参考，不提供个体诊断或处方。

用以下 PowerShell 命令**检查 SSE 流**。`curl.exe -N` 禁用客户端缓冲，发送的问题是「新会陈皮」。JSON 使用 Unicode 转义，兼容 Windows PowerShell 管道编码。

```powershell
'{"message":"\u65b0\u4f1a\u9648\u76ae","history":[]}' |
    curl.exe -N -H "Content-Type: application/json" -H "Accept: text/event-stream" --data-binary "@-" http://localhost:5173/api/ai/chat/stream
```

正常事件顺序为 `meta`（`engine` 为 `local-rag` 或 `deepseek`）→ `delta`（增量文本）→ `products`（商品卡片）→ `done`。如果远端已输出部分文字后中断，会再次收到 `meta`，标明已切换到本地引擎。Nginx 对该接口单独关闭代理缓冲、缓存和 gzip，读取超时为 180 秒。后端模型请求默认超时为 25 秒。

## 接口与测试

| 入口 | Docker Compose 默认地址 | 本地 JAR 默认地址 |
| --- | --- | --- |
| Swagger UI | [接口调试](http://localhost:5173/swagger-ui.html) | [接口调试](http://localhost:8080/swagger-ui.html) |
| OpenAPI JSON | [接口定义](http://localhost:5173/v3/api-docs) | [接口定义](http://localhost:8080/v3/api-docs) |
| Actuator | [健康检查](http://localhost:5173/actuator/health) | [健康检查](http://localhost:8080/actuator/health) |

后端直接从根路径提供服务。健康时 `GET /actuator/health` 返回 `{"status":"UP"}`。在 Swagger UI 中调用 `POST /api/user/login`，请求体填 `{"username":"admin","password":"123456"}`。复制响应中的 `data.token` 到 **Authorize**，只粘贴令牌本身。其他客户端需发送 `Authorization: Bearer <token>`。

| 操作 | 方法与路径 | 访问要求 |
| --- | --- | --- |
| 商品检索 | `GET /api/goods/list?keyword=陈皮` | 公开 |
| 导购建议、整段问答、流式问答 | `GET /api/ai/suggestions`、`POST /api/ai/chat`、`POST /api/ai/chat/stream` | 公开，默认每 IP 每分钟共 30 次 |
| 购物车结算、立即购买 | `POST /api/order/create`、`POST /api/order/buy-now` | 登录，校验资源归属 |
| 上传图片 | `POST /api/upload/image` | 登录，multipart 字段 `file`，单文件 ≤ 5 MB，整个请求 ≤ 6 MB。Nginx 上限为 10 MB |
| 经营看板 | `GET /api/admin/dashboard` | `dashboard:view` |
| 发货、审核退款、导出 CSV | `PUT /api/admin/order/ship/{id}`、`PUT /api/admin/order/refund/{id}`、`GET /api/admin/order/export` | `order:manage` |

### 运行测试与构建

从仓库根目录执行。后端集成测试使用 H2，覆盖认证授权、资源归属、订单库存、商品运营和 AI 导购。前端测试由 Vitest 执行，Vite 生产构建输出到 `dist/`。

```powershell
Set-Location .\tcm-mall-backend
mvn test

Set-Location ..\tcm-mall-frontend
npm ci
npm test
npm run build
```

前端镜像使用 `node:22-alpine` 构建，运行阶段只保留 Nginx 和静态文件。使用 Node.js 22 在本地开发时，请选择 22.22.2 或更新的 22.x，以满足测试工具的版本要求。

在 `tcm-mall-frontend/` 运行 `npm audit` 可检查锁文件中的依赖。测试工具 `@vue/test-utils` 通过 `js-beautify` 引入 `glob` 和 `minimatch`。项目用 `overrides` 将它们限定在已修复的版本范围。升级测试工具时，可检查上游的版本范围是否已包含修复，再决定是否移除覆盖配置。

对于支持 `allowScripts` 的 npm 版本，项目只允许锁定版本的 `esbuild` 和 `vue-demi` 运行安装脚本。升级后可用 `npm install-scripts ls` 查看需要重新审查的脚本。

## 许可证

本项目采用 [MIT License](LICENSE)。Copyright (c) 2026 Caesar-Kaslana。
