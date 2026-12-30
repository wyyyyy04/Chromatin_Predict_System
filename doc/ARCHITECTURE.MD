# 系统架构文档（ARCHITECTURE.MD）

> 项目：Chromatin Predict System（染色质预测系统）
> 底座：RuoYi-Vue 3.9.2 —— Spring Boot 4.0.3 / JDK 17 / Vue 2 + Element UI 前后端分离
> 本文描述**当前代码的真实结构**；开发约束见 [Agent.md](./Agent.md)。本文与代码不符时以代码为准，并请同步修订本文。

---

## 1. 总体概览

```
┌────────────────────────────┐        HTTP / JSON         ┌──────────────────────────────────┐
│ Chromatin_Predict_UI (SPA) │  Authorization: Bearer JWT │  ruoyi-admin (Spring Boot 4)      │
│  Vue Router / Vuex /       │ ─────────────────────────► │  ├─ ruoyi-framework (安全/配置/AOP)│
│  Element UI / axios        │ ◄───────────────────────── │  ├─ ruoyi-system   (系统管理底座)  │
│  独立仓库, 开发端口 80      │                            │  ├─ ruoyi-generator(代码生成)      │
│  (代理 /dev-api)            │                            │  └─ ruoyi-quartz   (定时任务)      │
└────────────────────────────┘                            │  端口 8080, context-path /        │
                                                          └───────┬────────────────┬──────────┘
                                                                  │ MyBatis/Druid  │ Spring Data Redis
                                                             ┌────▼────┐      ┌────▼────┐
                                                             │ MySQL   │      │ Redis   │
                                                             │ ry-vue  │      │ token/  │
                                                             └─────────┘      │ 缓存    │
                                                                              └─────────┘
```

- **前端是独立仓库** `Chromatin_Predict_UI`（`C:\projects\graduation\Chromatin_Predict_UI`，远程 `github.com/wyyyyy04/Chromatin_Predict_UI`），不在本仓库内；本仓库只含后端，原 `ruoyi-ui` 目录已删除。
- **无外部服务依赖**：没有消息队列、没有第三方开放平台回调；唯一外呼是 `AddressUtils` 查询 IP 归属地（`ruoyi.addressEnabled=false` 默认关闭）。
- **无遥测、无版本检查**：后端不存在任何回连框架官方服务器的逻辑。

### 技术栈与版本（来自根 `pom.xml` 锁定）

| 项 | 值 |
|---|---|
| Java | 17 |
| Spring Boot | 4.0.3（依赖由 `spring-boot-dependencies` BOM 管理） |
| 持久层 | MyBatis + MyBatis-Spring-Boot 4.0.1、PageHelper 2.1.1、Druid 1.2.28 |
| 认证 | Spring Security + JWT（jjwt 0.9.1），token 缓存在 Redis |
| 缓存 | Redis（FastJson2 序列化）、RedisCache 封装 |
| 数据库 | MySQL（`jdbc:mysql://localhost:3306/ry-vue`） |
| 接口文档 | springdoc-openapi 3.0.2（Swagger UI `/swagger-ui.html`，`/v3/api-docs`） |
| 代码生成 | Velocity 2.3 |
| 工具 | fastjson2 2.0.61、POI 4.1.2、oshi 6.10.0、kaptcha 2.3.3、yauaa 8.1.0 |
| 前端（独立仓库 `Chromatin_Predict_UI`） | Vue 2、Vue Router 3、Vuex 3、Element UI、axios；Vue CLI + webpack |

---

## 2. 模块拓扑

| 模块 | 职责 | 依赖 |
|---|---|---|
| `ruoyi-common` | 通用工具、常量、注解、XSS 过滤、基础领域对象（`BaseEntity`、`AjaxResult`、`TreeEntity`、`R`、`TableDataInfo`）、`RedisCache`、`@Anonymous`/`@DataScope`/`@Log`/`@RateLimiter`/`@RepeatSubmit`/`@Excel` 等注解 | 无内部依赖 |
| `ruoyi-system` | 系统管理领域模型 / Mapper / Service：用户、角色、菜单、部门、岗位、字典、参数、通知公告、操作日志、登录日志 | `ruoyi-common` |
| `ruoyi-framework` | 横切能力：`SecurityConfig`、JWT 过滤器、`TokenService`、`PermissionService`、全局异常、数据源/Redis/MyBatis/线程池配置、切面（数据权限、日志、限流、数据源）、`AsyncManager` | `ruoyi-system` |
| `ruoyi-quartz` | 定时任务调度（`sys_job`、`sys_job_log`），任务执行通过 `JobInvokeUtil` 反射调用 Spring Bean | `ruoyi-common` |
| `ruoyi-generator` | 代码生成器：读取 `gen_table` / `gen_table_column`，Velocity 模板（`resources/vm/**`）渲染 Controller/Service/Mapper/XML/Vue/SQL | `ruoyi-common` |
| `ruoyi-admin` | 启动模块：`RuoYiApplication`、全部 Controller（`web/controller/{common,monitor,system,tool}`）、`SwaggerConfig`、`resources/application*.yml`、`logback.xml`、`mybatis/mybatis-config.xml` | `ruoyi-framework`、`ruoyi-generator`、`ruoyi-quartz` |

**依赖方向是硬约束**：`admin → framework → system → common`，`admin → generator/quartz → common`。禁止反向依赖。

### 包命名

```
com.ruoyi
├── common        # ruoyi-common
│   ├── annotation / config / constant / core(domain, page, redis, text, controller.BaseController) / enums / exception / filter / utils / xss
├── system        # ruoyi-system
│   └── domain(vo) / mapper / service(impl)
├── framework     # ruoyi-framework
│   └── aspectj / config(properties) / datasource / interceptor / manager / security(context, filter, handle) / web(domain/server, exception, service)
├── quartz        # ruoyi-quartz
├── generator     # ruoyi-generator
└── web           # ruoyi-admin
    ├── controller/{common, monitor, system, tool}
    └── core/config/SwaggerConfig.java
```

---

## 3. 后端关键组件

### 3.1 受保护资产（改动需审批，见 Agent.md §2）

| 组件 | 位置 | 作用 |
|---|---|---|
| `SecurityConfig` | `ruoyi-framework/.../config/SecurityConfig.java` | 无状态 SecurityFilterChain：禁用 CSRF、JWT 过滤器前置、放行 `/login` `/register` `/captchaImage`、静态资源与 swagger/druid、其余认证；`@Anonymous` 标注的 URL 自动放行（`PermitAllUrlProperties`）；异常交给 `AuthenticationEntryPointImpl` / `LogoutSuccessHandlerImpl` |
| `JwtAuthenticationTokenFilter` | `ruoyi-framework/.../security/filter/` | 从请求头取 token → `TokenService.getLoginUser` → 校验并刷新有效期 → 写入 `SecurityContextHolder` |
| `TokenService` | `ruoyi-framework/.../web/service/` | 生成 JWT（`header=Authorization`，`secret`，`expireTime=30` 分钟），`LoginUser` 以 uuid 为 key 存入 Redis（`login_tokens:` 前缀），负责刷新、注销、登录用户缓存查询 |
| `SysLoginService` | 同上 | 校验验证码（`CaptchaController` 生成，Redis 存 `captcha_codes:`）、密码重试锁定（`maxRetryCount=5`、`lockTime=10` 分钟）、调用 `AuthenticationManager`、生成 token |
| `UserDetailsServiceImpl` | 同上 | 按用户名加载 `SysUser` 及角色/权限集合，校验状态与密码 |
| `SysPermissionService` | 同上 | 组装 `LoginUser` 的 roles / permissions（`admin` 拥有 `*:*:*`） |
| `PermissionService`（Bean 名 `ss`） | 同上 | `@PreAuthorize("@ss.hasPermi('x:y:z')")` / `hasRole` 的判定实现 |
| `BaseEntity` / `AjaxResult` / `TableDataInfo` | `ruoyi-common/.../core/domain`、`core/page` | 实体基类（创建人/时间/更新人/时间/备注/params）、统一响应体 `{code,msg,data}`、分页响应 `{code,msg,rows,total}` |
| `BaseController` | `ruoyi-common/.../core/controller/` | `startPage()`、`getDataTable()`、`toAjax()`、`getLoginUser()` 等快捷方法 |
| 根 `pom.xml` | 根目录 | 版本锁定与模块聚合 |

### 3.2 横切能力

- **数据权限**：`@DataScope` + `DataScopeAspect`，按用户角色/部门把 SQL 片段写入 `params.dataScope`，Mapper XML 用 `${params.dataScope}` 拼接。
- **操作日志**：`@Log` + `LogAspect`，异步写入 `sys_oper_log`（`AsyncManager`）。
- **限流 / 重复提交**：`@RateLimiter` → `RateLimiterAspect`（Redis Lua）；`@RepeatSubmit` → `RepeatSubmitInterceptor`。
- **数据源**：`DynamicDataSource` + `@DataSource` 注解 + `DataSourceAspect`；主从配置在 `application-druid.yml`。
- **全局异常**：`GlobalExceptionHandler`，统一转 `AjaxResult`。
- **XSS**：`XssFilter`（`xss.enabled=true`，匹配 `/system/*,/monitor/*,/tool/*`）。
- **文件上传**：`ruoyi.profile` 指定本地上传根目录（默认 `D:/ruoyi/uploadPath`），`ResourcesConfig` 映射 `/profile/**`；`CommonController` 提供上传/下载。
- **缓存**：`RedisCache`（`ruoyi-common`）封装 Redis 操作；`RedisConfig` 使用 FastJson2 序列化。
- **接口文档**：`SwaggerConfig`（springdoc），地址 `/swagger-ui.html`。

### 3.3 请求生命周期

```
HTTP 请求
  └─► Tomcat (8080)
      └─► SecurityFilterChain
            ├─ XssFilter / RepeatSubmitFilter(如启用) …
            ├─ JwtAuthenticationTokenFilter → TokenService.getLoginUser → SecurityContext
            └─ 授权: @PreAuthorize("@ss.hasPermi(...)") → PermissionService
                └─► Controller (@RestController, com.ruoyi.web.controller.*)
                      ├─ 参数校验 / @Log / @DataScope 切面
                      └─► Service (I*Service) ─► Mapper (MyBatis XML: resources/mapper/**/*Mapper.xml)
                                                  └─► MySQL (Druid)
                ◄─ AjaxResult / TableDataInfo
      ◄─ 异常: GlobalExceptionHandler → AjaxResult
```

MyBatis 配置（`application.yml`）：
- `typeAliasesPackage: com.ruoyi.**.domain`
- `mapperLocations: classpath*:mapper/**/*Mapper.xml`（新增模块的 XML 放 `resources/mapper/<模块>/` 会被自动加载）
- `configLocation: classpath:mybatis/mybatis-config.xml`
- 分页：PageHelper，`helperDialect: mysql`

---

## 4. 认证与权限模型

### 4.1 登录流程（前后端）

```
浏览器                       ruoyi-admin                         Redis / MySQL
  │ GET /captchaImage        │ CaptchaController                    │
  │ ◄─ {uuid, img(base64)}    │ 存 captcha_codes:{uuid} ────────────►│
  │ POST /login {username,    │ SysLoginService.login                │
  │   password, code, uuid}   │  校验验证码 / 密码重试计数            │
  │                           │  AuthenticationManager               │
  │                           │  UserDetailsServiceImpl → sys_user   │
  │                           │  TokenService.createToken            │
  │                           │    LoginUser 存 login_tokens:{uuid} ─►│
  │ ◄─ {token}                │    JWT 载荷含 uuid                    │
  │                           │                                      │
  │ (之后每个请求带 Authorization: Bearer <token>)                    │
  │ GET /getInfo              │ JwtAuthenticationTokenFilter          │
  │ ◄─ {user, roles, perms}   │  解析 JWT → 查 Redis LoginUser → 刷新  │
  │ GET /getRouters           │ SysMenuService.buildMenus             │
  │ ◄─ 动态菜单树(路由)        │                                      │
  │ 前端 generateRoutes →     │                                      │
  │ router.addRoutes(动态路由) │                                      │
```

### 4.2 权限三要素

1. **用户** `sys_user` ←多对多→ **角色** `sys_role`（通过 `sys_user_role`）
2. **角色** ←多对多→ **菜单/权限** `sys_menu`（通过 `sys_role_menu`）；`sys_menu` 同时承载：目录(M)/菜单(C)/按钮(F) 三类，字段 `perms` 是权限标识（如 `system:user:list`），`component` 对应前端 `views` 下的组件路径，`path` 是路由地址。
3. **角色数据范围** `sys_role.data_scope` + `sys_role_dept`（全部/自定/本部门/本部门及以下/仅本人），配合 `@DataScope` 在查询中注入过滤条件。

默认账号：`admin / admin123`（`sys_user.user_id=1`，在 `SysPermissionService` 中视为拥有全部权限）。

### 4.3 前端权限控制

- 路由守卫：`Chromatin_Predict_UI/src/permission.js`（白名单 `/login`、`/register`；有 token 但无用户信息时拉取 `GetInfo` → `GetRouters` → 生成动态路由）。
- 按钮权限：自定义指令（`v-hasPermi`、`v-hasRole`，位于 `src/directive`）。
- 静态路由仅 `constantRoutes`（redirect/login/register/404/401/首页等），业务页面路由全部由 `sys_menu` 动态下发。

---

## 5. 数据模型（`sql/ry_20260417.sql`）

| 分组 | 表 |
|---|---|
| 用户与组织 | `sys_user`、`sys_dept`、`sys_post`、`sys_user_post` |
| 角色与权限 | `sys_role`、`sys_user_role`、`sys_role_menu`、`sys_role_dept` |
| 菜单 | `sys_menu` |
| 字典 / 参数 / 公告 | `sys_dict_type`、`sys_dict_data`、`sys_config`、`sys_notice`、`sys_notice_read` |
| 日志 | `sys_oper_log`、`sys_logininfor` |
| 定时任务 | `sys_job`、`sys_job_log`（`sql/quartz.sql` 另含 Quartz 自身的 `QRTZ_*` 表） |
| 代码生成 | `gen_table`、`gen_table_column` |

- 数据库名：`ry-vue`；初始化脚本 `sql/ry_20260417.sql`（先导入 `quartz.sql` 再导入本脚本）。
- 无业务表（`cp_` 前缀）——业务开发新增，不改 `sys_*` 结构。
- 初始化数据中含若依品牌内容（见 §9）。

---

## 6. 前端架构（独立仓库 `Chromatin_Predict_UI`）

> 前端已拆分为独立仓库 `C:\projects\graduation\Chromatin_Predict_UI`（远程 `github.com/wyyyyy04/Chromatin_Predict_UI`），本仓库不再包含 `ruoyi-ui` 目录。以下结构描述该仓库，路径均相对其根目录。

```
Chromatin_Predict_UI/
├── .env.development / .env.production / .env.staging   # VUE_APP_TITLE（已改为“染色质相互作用预测平台”）、VUE_APP_BASE_API
├── vue.config.js                                      # devServer 端口 80，代理 /dev-api → localhost:8080
├── package.json                                       # description 已改为项目名；name/author/repository 仍为若依（见 §9）
├── public/index.html                                  # 页面 title 使用 VUE_APP_TITLE
├── doc/local-dev-setup.md                             # 前后端本地启动清单
└── src/
    ├── main.js            # 挂载 Vue、Element UI、全局指令/插件、router、store
    ├── App.vue / settings.js   # 全局设置（标题、侧栏主题、tagsView、footerContent 已改为 SDP-ChroNet）
    ├── permission.js      # 全局路由守卫（登录态、动态路由、锁屏）
    ├── router/index.js    # 常量路由 + 动态路由生成逻辑
    ├── store/modules/     # app、dict、lock、permission、settings、tagsView、user
    ├── layout/            # 布局：Sidebar、Navbar、TagsView、AppMain、Settings、InnerLink
    ├── api/               # 按模块封装的请求（system/*、monitor/*、tool/*、login.js、menu.js）
    ├── utils/request.js   # axios 实例：自动带 token、统一处理 code/401/500
    ├── directive/         # v-hasPermi / v-hasRole 等
    ├── components/        # 通用组件（表格、分页、文件上传、RuoYi/{Git,Doc} 等）
    └── views/             # 页面：dashboard、chromatin.vue（业务页）、system/*、monitor/*、tool/*、error、login、register、lock、redirect、index(.vue)
```

- 请求链路：`src/utils/request.js`（baseURL = `VUE_APP_BASE_API`，开发默认 `/dev-api`）→ devServer 代理到后端 8080；生产环境由 Nginx 转发（`/dev-api`、`/prod-api` 前缀按部署重写）。
- 状态：Vuex，`user` 存 token/roles/perms，`permission` 存动态路由，`settings` 存主题与标题，`dict` 存字典缓存。
- 页面标题：`settings.js` 的 `title` + 路由 `meta.title`，默认取自 `VUE_APP_TITLE`。
- 构建：`npm run dev`（开发，80 端口）/ `npm run build:prod`（输出独立仓库的 `dist/`）。

---

## 7. 配置地图

| 配置 | 位置 | 关键项 |
|---|---|---|
| 应用配置 | `ruoyi-admin/src/main/resources/application.yml` | `ruoyi.name/version/copyrightYear/profile/addressEnabled/captchaType`、`server.port=8080`、`server.servlet.context-path=/`、`logging.level.com.ruoyi=debug`、`token.header/secret/expireTime`、`user.password.maxRetryCount/lockTime`、`mybatis.*`、`pagehelper.helperDialect=mysql`、`xss.*`、`spring.profiles.active=druid`、`spring.devtools.restart.enabled=true`、上传大小 10MB/20MB |
| 数据源/Redis | `ruoyi-admin/src/main/resources/application-druid.yml` | MySQL `localhost:3306/ry-vue`（root）、Druid 监控（`/druid/**`，`login-username: ruoyi`）、Redis 连接、主从数据源 |
| 日志 | `ruoyi-admin/src/main/resources/logback.xml` | 包名引用 `com.ruoyi`，日志路径 |
| MyBatis 全局 | `ruoyi-admin/src/main/resources/mybatis/mybatis-config.xml` | 全局设置 |
| 启动横幅 | `ruoyi-admin/src/main/resources/banner.txt` | 含若依字样 |
| 国际化 | `ruoyi-admin/src/main/resources/i18n/messages.properties` | 少量消息文案 |
| 前端环境 | `Chromatin_Predict_UI/.env.*` | `VUE_APP_TITLE`、`VUE_APP_BASE_API` |
| 前端全局设置 | `Chromatin_Predict_UI/src/settings.js` | 标题、主题、`footerContent`、侧栏/标签页开关 |

---

## 8. 扩展点：如何新增一个业务功能

以“染色质预测数据集管理（`chromatin:dataset:*`）”为例，标准做法：

1. **建表**：新增增量 SQL，表名用业务前缀 `cp_dataset`，不修改 `sys_*`。
2. **后端代码**：新包 `com.chromatin.dataset`（或用户确认后的包名），`controller` → `service`/`impl` → `mapper` + `resources/mapper/chromatin/CpDatasetMapper.xml`；`domain` 继承 `BaseEntity`，列表接口返回 `TableDataInfo`（`startPage()` + `getDataTable()`）。
3. **权限注解**：`@PreAuthorize("@ss.hasPermi('chromatin:dataset:list')")`，写接口加 `@Log(title=..., businessType=...)`，需要防重时加 `@RepeatSubmit`。
4. **菜单数据**：往 `sys_menu` 插入目录/菜单/按钮记录，`component` 指向前端 `views` 下组件路径，`perms` 与注解对应；`sys_role_menu` 给角色授权。
5. **前端页面**（在独立前端仓库 `Chromatin_Predict_UI`）：`src/views/chromatin/dataset/index.vue`，API 封装放 `src/api/chromatin/dataset.js`，用 `request`；按钮用 `v-hasPermi`。
6. **验证**：`mvn package` + `npm run build:prod`，登录后能看到菜单、能增删改查、无权限账号看不到按钮。

备选：用内置代码生成器（`tool/gen`，读取 `gen_table` 生成）加速 CRUD，但生成物里的包名/路径需按上述结构调整，并检查模板残留的品牌字样。

---

## 9. 去品牌化触点清单（当前状态）

| 类别 | 位置 | 现状 |
|---|---|---|
| 前端环境 | `Chromatin_Predict_UI/.env.development`、`.env.production`、`.env.staging` | 已改为 `VUE_APP_TITLE = 染色质相互作用预测平台` |
| 前端设置 | `Chromatin_Predict_UI/src/settings.js` | `footerContent` 已改为 `Copyright © 2024-2027 SDP-ChroNet. All Rights Reserved.` |
| 前端首页 | `Chromatin_Predict_UI/src/views/index.vue` | 已替换为项目页面；新增业务页 `src/views/chromatin.vue` |
| 顶部导航 | `Chromatin_Predict_UI/src/layout/components/Navbar.vue`、`src/components/RuoYi/{Git,Doc}` | 模板中的 Git/Doc 图标已移除，但组件文件及 import 仍在（指向 gitee 仓库与 doc.ruoyi.vip），待清理 |
| 包信息 | `Chromatin_Predict_UI/package.json`、`vue.config.js` 注释 | `description` 已改；`name`/`author`（若依）/`repository`（gitee）未清理 |
| 后端配置 | `application.yml`（`ruoyi.name`、`version`、`profile` 路径注释）、`banner.txt`、`logback.xml` | 未改：名称 RuoYi、默认上传目录 D:/ruoyi、启动 banner |
| 接口文档 | `SwaggerConfig` | 未改：标题“若依管理系统_接口文档”、描述文案 |
| 数据库初始数据 | `sql/ry_20260417.sql`（16 处） | 未改：`sys_menu`“若依官网”、`sys_config` 皮肤说明、公告等 |
| 前端构建产物 | `Chromatin_Predict_UI/dist`（构建生成，不入库） | 构建后需确认无残留 |
| 文档 | `README.md`、`doc/若依环境使用手册.docx`、`ry.bat`/`ry.sh`/`bin/` | 未改：README 为若依官方，含外链广告 |
| 代码标识符（可选阶段） | `com.ruoyi` 包名、`ruoyi-*` 模块、`RuoYiApplication`、`Ry*` 类前缀 | 未改：后端多处引用（含注释/import/XML/模板）；原 `ruoyi-ui` 已从本仓库删除 |
| 需保留 | `LICENSE` | MIT 协议，保留 `Copyright (c) 2018 RuoYi` |

> 当前状态记录于 2026-12-30（前端拆分后更新），去品牌各阶段完成后请同步更新本表。

---

## 10. 现状与已知风险

- **零自动化测试**：`src/test` 为空，回归依赖构建 + 手动冒烟（见 Agent.md §9）。
- **Spring Boot 4.0.3 / springdoc 3.0.2** 为较新版本，第三方资料和排错经验少于 2.x/3.x；不要随意升级或降级版本。
- **默认安全配置较弱，投入使用前需改**：`token.secret`、Druid 监控账号（`ruoyi`）、MySQL root 账号密码、默认管理员密码 `admin123`、`application.yml` 中 `logging.level.com.ruoyi=debug`。
- **`ruoyi.addressEnabled=false`**：未开启 IP 归属地查询，因此无外呼；开启后会请求 `whois.pconline.com.cn`。
- **无 CI**：没有流水线，构建和门禁脚本需本地执行。
- **`doc/若依环境使用手册.docx`** 为底座官方文档，去品牌阶段一并移除或替换为本项目文档。
- **前端已拆分**：原 `ruoyi-ui` 目录（307 个文件）已从本仓库删除，由独立仓库 `Chromatin_Predict_UI` 维护；本仓库 git 历史（初始提交 `385922f`）中仍保留该目录，若需彻底移除需改写历史。
- **`.claude/settings.local.json`** 为本地个人配置（权限规则），已加入 `.gitignore`，不入库。
