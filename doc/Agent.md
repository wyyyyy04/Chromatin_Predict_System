# AI 助手开发必读规范（Agent.md）

> 本文件是本仓库对 AI 编程助手的**强制约束**。开始任何任务前必须先读完本文件和 [ARCHITECTURE.MD](./ARCHITECTURE.MD)。
> 约束优先级：**本文件 > 用户当次指令中的“顺手改一下” > 你的个人判断**。当你认为某条规则应该被打破时，先停下来向用户说明原因，得到确认后再动手。

---

## 1. 项目定位与总目标

- 项目名：**Chromatin Predict System**（染色质预测系统，毕业设计项目）。
- 底座：RuoYi-Vue 3.9.2（Spring Boot 4.0.3 / JDK 17 / Vue 2 + Element UI）。目前**尚未有业务代码**，`ruoyi-admin` 下全部是框架自带控制器。
- 名称与版本：**染色质相互作用预测平台 / Chromatin Interaction Prediction Platform（CIPP）**，预测模型 **SDP-ChroNet**；项目版本 **1.0.0**（`application.yml` 的 `ruoyi.version`、前端 `package.json` 的 `version`）。注意 `ruoyi.version` 现在表示**项目版本**，不再是若依框架版本；底座框架版本（RuoYi-Vue 3.9.2、Spring Boot 4.0.3）见 [ARCHITECTURE.MD](./ARCHITECTURE.MD) §1。AI 判断框架能力时以 Spring Boot 4.0.3 + 若依架构约定为准，不要因为 `ruoyi.version=1.0.0` 而误判底层版本。
- 前端已拆分为**独立仓库** `Chromatin_Predict_UI`（`C:\projects\graduation\Chromatin_Predict_UI`，Vue 2 + Element UI，源自同一套若依前端、已开始去品牌）。**本仓库只含后端**；前端改动去独立仓库做，不要在本仓库重建 `ruoyi-ui` 或新建前端目录。
- 本项目当前阶段的目标只有两件事：
  1. **去品牌化**：从外观、数据库初始化数据、文档中移除若依品牌与官方外链，让项目对外呈现为独立系统。
  2. **叠加业务**：在不动框架骨架的前提下新增业务模块。
- **明确不是目标**：重构若依、升级框架版本、更换技术栈、把 Spring Boot 换成别的、重写权限体系。看到“不够优雅”的框架代码时，默认**不碰**——那不是你的任务。

---

## 2. 硬性红线（MUST NOT）

以下任一行为视为破坏架构，**禁止执行**，除非用户明文要求：

1. 禁止修改 / 重命名 / 删除以下“受保护资产”：
   - `ruoyi-admin/src/main/java/com/ruoyi/web/core/config/SecurityConfig.java` 的过滤器链与放行规则
   - `ruoyi-framework/src/main/java/com/ruoyi/framework/security/**`（JWT 过滤器、认证入口、登出处理）
   - `ruoyi-framework/src/main/java/com/ruoyi/framework/web/service/PermissionService.java`、`TokenService.java`、`SysPermissionService.java`
   - `ruoyi-common/src/main/java/com/ruoyi/common/core/domain/BaseEntity.java`、`AjaxResult.java`、`ruoyi-common/.../core/page/TableDataInfo.java`
   - 根 `pom.xml` 的 `<dependencyManagement>` 与 `<properties>` 中已锁定的版本
   - `sql/ry_20260417.sql` 的**表结构**（新增列可以走增量脚本，见 §7）
2. 禁止反向或横向新增模块依赖（依赖方向见 §4）。
3. 禁止在 `ruoyi-common` / `ruoyi-framework` 中写业务代码（包括“临时放一下”）。
4. 禁止重命名或删除 `sys_*` / `gen_*` 表、列、MyBatis Mapper 的 statement id；禁止改动已有 REST 路径与响应体契约（`AjaxResult` / `TableDataInfo` 结构）。
5. 禁止未经确认新增第三方依赖（`pom.xml`、`package.json` 新增坐标都算）。需要时先列出：用途、替代方案、为什么不能用已有依赖。
6. 禁止扩大范围：任务之外的文件不动；禁止“顺手重构”“统一格式”“优化命名”“删除看起来没用的代码”。若发现确实有问题，写进回复的“发现但未改动”部分。
7. 禁止在未运行验证（§9）的情况下声称“已完成”。
8. 禁止直接向 `master` 提交。改动只在用户指定的工作分支上提交，且必须小步提交（见 §6）。
9. 禁止修改 `LICENSE` 中的版权声明行（MIT 协议要求保留，见 §8）。

---

## 3. 动手前必须做的事

1. 读取 `doc/Agent.md`、`doc/ARCHITECTURE.MD`、`doc/DECISIONS.md`（如存在）。
2. 用 Glob/Grep 定位目标文件并**实际读一遍**再改，不凭记忆猜若依的代码。
3. 改动超过 2 个文件，或涉及 SQL / 配置 / 前端路由时，先输出一份**变更计划**，包含：
   - 将修改的文件清单（路径级）
   - 明确**不会**碰的文件
   - 验收方式（跑哪条命令、看到什么结果算通过）
   - 得到的用户确认后再开始编辑
4. 把“改完可能影响哪些现有功能”想清楚并在计划里写明（例如改 `sys_menu` 字段影响动态路由和权限）。

---

## 4. 模块与依赖约束

实际依赖（由各模块 `pom.xml` 决定，不得反向）：

```
ruoyi-admin  ──► ruoyi-framework ──► ruoyi-system ──► ruoyi-common
     │
     ├────────► ruoyi-generator ──► ruoyi-common
     └────────► ruoyi-quartz    ──► ruoyi-common
```

- `ruoyi-common`：纯工具、常量、注解、基础领域对象（`BaseEntity`、`AjaxResult`、`TreeEntity` 等）。**不依赖任何模块**，不放业务。
- `ruoyi-system`：系统管理领域对象、Mapper、Service（用户/角色/菜单/部门/字典/参数/通知/日志/岗位）。
- `ruoyi-framework`：横切配置与安全（Security、JWT、Redis、MyBatis、Druid、AOP、全局异常、异步）。**不写业务**。
- `ruoyi-admin`：应用入口 `RuoYiApplication`、全部 Controller、`SwaggerConfig`、启动配置。
- `ruoyi-generator`：代码生成器（Velocity 模板在 `src/main/resources/vm/**`，模板里的包名也是 `com.ruoyi`，改名时不要漏）。
- `ruoyi-quartz`：定时任务（`sys_job` / `sys_job_log`）。

跨层规则：
- Controller 只做参数校验、权限注解、调用 Service、返回 `AjaxResult`；业务逻辑在 Service；数据访问在 Mapper。
- Service 接口以 `I` 开头、实现放 `service/impl`，这是项目既有约定，新代码保持一致。
- 禁止 Controller 直接调 Mapper。

---

## 5. 新业务代码放置规则

- 新增业务一律**新建独立模块或独立业务包**，不要塞进 `ruoyi-system` 的现有类里。推荐结构（在 `ruoyi-admin` 下或新建 `chromatin` 模块，由用户定）：
  - 包名：`com.chromatin.*`（若用户尚未确定包名，先问，不要沿用 `com.ruoyi` 起新业务名）。
  - 分层：`controller` / `service` / `service/impl` / `mapper` / `domain`，MyBatis XML 放 `src/main/resources/mapper/chromatin/*Mapper.xml`（会被 `classpath*:mapper/**/*Mapper.xml` 自动扫描）。
  - 数据库表：**新表使用业务前缀**（如 `cp_`），不要用 `sys_` / `gen_`；不要修改 `sys_*` 表结构来适配业务。
  - 菜单与权限：新页面通过 `sys_menu` 数据配置（动态路由），权限标识遵循 `模块:功能:操作`（如 `chromatin:dataset:list`），后端用 `@PreAuthorize("@ss.hasPermi('chromatin:dataset:list')")`。
- 业务代码不得依赖若依内部实现细节（直接 new 若依的 Service/Util 跨领域调用），只通过接口调用。
- 需要免登录接口时，使用已有的 `@Anonymous` 注解（`com.ruoyi.common.annotation.Anonymous`），**不要**去改 `SecurityConfig` 的放行规则。
- 后端接口/菜单字段/响应契约的变更会影响前端时，在回复中列出需要到 `Chromatin_Predict_UI` 同步的改动点，不在本仓库直接改前端。

---

## 6. 工作流协议

1. **先方案后动手**：见 §3。用户确认计划前不编辑文件。需求梳理/优先级/路线图文档只说明“做什么、先后顺序”，不能代替实施方案；进入某阶段或功能点编码前，必须先补充该阶段的详细方案（接口与字段、改动文件、数据流、SQL 脚本、验证方式）并获用户确认。
2. **最小改动**：能用 1 个文件解决就不动 3 个。改完用 `git diff --stat` 自查，触及的文件数/范围超出计划立即停下说明。
3. **小步提交**：一次提交只做一件事。提交信息说明做了什么、验证了什么。
4. **机械替换不用 AI 凭感觉改**：涉及全库标识符替换（包名、模块名、类名）时，优先用 IDE 重构或脚本 + 人工审 diff，并逐项核对：Java import、`com.ruoyi` typeAlias、`@MapperScan`、`application.yml` 的 `typeAliasesPackage` / `logging.level`、logback、Velocity 模板、`mybatis-config.xml`。
5. **独立评审**：涉及受保护资产或超过 10 个文件的改动，完成后建议用户用全新上下文的评审再看一遍 diff。
6. **决策落盘**：每个阶段定下的取舍记入 `doc/DECISIONS.md`（一行一条：日期 / 决定 / 原因）。**下次会话不得推翻已有决策**，除非用户明确要求。
7. **发现但未改动（Out of scope）**：任务过程中发现的其他问题单独列出，不顺手修。

---

## 7. 数据库与初始化数据

- `sql/ry_20260417.sql` 是初始化脚本（含 `sys_*`、`gen_*` 表及初始数据），`sql/quartz.sql` 是 Quartz 表。库名默认 `ry-vue`。
- **去品牌化时数据库里的数据同样要改**，只改源码不够。已完成：`sys_dept` 部门树改为“平台 → 管理端 / 用户端”、`sys_notice` 三条公告改为项目文案、删除 `sys_menu` 的“若依官网”外链菜单（menu_id=4）及对应 `sys_role_menu`、`sys_user` 昵称改为 admin=管理员 / ry=演示用户。改动初始 SQL 时同步维护 `sql/upgrade/` 下的增量脚本（已有 `sql/upgrade/20261231_debrand.sql` 用于已导入的旧库），初始 SQL 与增量脚本保持一致。
- 表结构变更使用**增量 SQL 脚本**（如 `sql/upgrade/YYYYMMDD_xxx.sql`），不要直接改写原初始化脚本里的建表语句去“覆盖历史”。
- **SQL 先落盘再执行**：涉及表结构、菜单、权限等数据库变更时，必须先修改后端仓库的 SQL 脚本（`sql/ry_20260417.sql` 与 `sql/upgrade/YYYYMMDD_xxx.sql` 保持一致），再执行 SQL 脚本到数据库；禁止只手动改库不更新脚本，也禁止先执行再补脚本。
- 任何涉及 `sys_menu` 的改动（菜单名、组件路径、权限标识）必须同步检查：前端 `views` 下对应组件路径是否存在、后端是否有对应 `@PreAuthorize`、`sys_role_menu` 中的授权是否仍有效。

---

## 8. 去品牌化规则

- 目标：对外（界面、接口文档、构建产物、文档）看不到若依品牌与官方链接。前端在独立仓库 `Chromatin_Predict_UI` 维护，界面侧的品牌残留（含其 `dist` 构建产物，不入库但验证时要查）去该仓库检查。
- 必须改的触点清单见 [ARCHITECTURE.MD](./ARCHITECTURE.MD) §9；其中**最容易被漏掉**的：`.env.development / .env.production / .env.staging` 的 `VUE_APP_TITLE`、`src/settings.js` 的 `footerContent`、`src/views/index.vue` 的欢迎页与公告、`src/layout/components/Navbar.vue` 的 Git/Doc 图标、`SwaggerConfig` 的标题描述、`application.yml` 的 `ruoyi.name`、`banner.txt`、SQL 初始数据。
- **保留**：`LICENSE` 中 `Copyright (c) 2018 RuoYi`（MIT 要求保留版权声明）。README 可改写为项目自己的说明，建议保留一句“基于 RuoYi-Vue 二次开发”的致谢（可选，由用户决定）。
- 代码层改名（`com.ruoyi` 包名、`ruoyi-*` 模块名）属于**独立阶段**，只做机械替换，不改变任何逻辑；改名后必须完整验证（§9）。
- 禁止伪造其他开源框架/产品的名称或版权信息来冒充。

---

## 9. 验证与“完成”的定义

项目目前**没有任何自动化测试**（`src/test` 为空），因此以下检查是最低标准：

```bash
# 后端构建（在仓库根目录）
mvn -q clean package -DskipTests

# 后端启动（确认 8080 可访问；需本地 MySQL + Redis，库 ry-vue）
java -jar ruoyi-admin/target/ruoyi-admin.jar

# 前端构建（在独立前端仓库 C:\projects\graduation\Chromatin_Predict_UI 执行，不在本仓库）
npm run build:prod

# 去品牌门禁（阶段 1 验收，在独立前端仓库执行）：输出应为空
grep -rn "若依\|ruoyi.vip\|RuoYi" dist || echo "OK: 无残留"
```

接口冒烟（后端启动后）：`GET /captchaImage` 返回 `code=200`；`POST /login`（admin/admin123，带验证码）返回 token；携带 `Authorization: Bearer <token>` 请求 `GET /getInfo` 返回 `code=200`。

“完成”必须同时满足：
- 变更严格符合已确认的计划，未碰计划外文件；
- 上述构建/启动/冒烟通过，并在回复中**贴出实际命令与关键输出**（不是“应该可以”）；
- 若未执行某项验证（例如本机没有 MySQL/Redis），如实说明哪一步没跑、原因是什么。

---

## 10. 若依特有陷阱（避坑清单）

- 动态路由来自数据库 `sys_menu`，不是纯前端路由表；改菜单/权限要改数据，不要改前端 `router/index.js` 硬编码（只有常量路由如 login/404 在那里）。
- 鉴权靠 `Authorization: Bearer <token>`，`TokenService` 把 `LoginUser` 缓存在 Redis（`login_tokens:*` 前缀），key 与 JWT 中的 uuid 对应；改 token 逻辑需同时考虑缓存失效。
- 权限注解是 `@PreAuthorize("@ss.hasPermi('...')")` 与 `@ss.hasRole('...')`，`@ss` 是 `PermissionService` 的 Bean 名；`admin` 用户拥有全部权限（*:*:*）。
- 数据权限通过 `@DataScope` 注解 + `DataScopeAspect` 切面拼 SQL，写 Mapper 时注意 `params.dataScope` 占位。
- 分页靠 PageHelper，Controller 调 `startPage()` 前的是 `TableSupport` 解析的请求参数。
- 响应体固定为 `AjaxResult`（`code/msg/data`）和表格 `TableDataInfo`（`code/msg/rows/total`），前端 `utils/request.js` 依赖这套结构，不要自创格式。
- 重复提交、限流分别靠 `@RepeatSubmit`、`@RateLimiter` 注解，新增写接口时按需加上。
- 文件上传根目录由 `ruoyi.profile` 配置（默认 `D:/chromatin/uploadPath`），资源映射在 `ResourcesConfig`，改路径要同步考虑静态资源访问。
- 后端开了 devtools 热部署；前端代理 `/dev-api → localhost:8080`、开发端口默认 80，配置在独立前端仓库 `Chromatin_Predict_UI` 的 `vue.config.js`。
- `ruoyi-common` 的 `AddressUtils` 会外呼 `whois.pconline.com.cn` 查 IP 归属地，由 `application.yml` 的 `ruoyi.addressEnabled` 控制（默认 `false`）；本项目不存在任何回连若依服务器的遥测/更新逻辑。
