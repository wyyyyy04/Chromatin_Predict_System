# 染色质相互作用预测平台 · 后端（CIPP Backend）

染色质相互作用预测平台（Chromatin Interaction Prediction Platform，CIPP）的后端服务，面向实验室内部使用，提供用户/权限管理、数据管理、基于 **SDP-ChroNet** 模型的染色质相互作用预测等能力。

## 功能概览

- **管理端**：平台管理、模型管理、用户与权限管理、数据管理、系统运维（用户、角色、菜单、部门、字典、参数、日志、定时任务、代码生成、服务监控）
- **用户端**：登录后使用平台提供的预测功能与数据管理
- **认证授权**：JWT + Spring Security，菜单/按钮权限、数据权限
- **预测模型**：SDP-ChroNet

## 技术栈

- Java 17 / Spring Boot 4.0.3
- Spring Security + JWT（token 缓存于 Redis）
- MyBatis + PageHelper + Druid
- MySQL、Redis
- springdoc-openapi（Swagger UI：`/swagger-ui.html`）
- Quartz（定时任务）、Velocity（代码生成）

## 仓库结构

| 模块 | 说明 |
|---|---|
| `ruoyi-admin` | 启动模块、Controller、配置文件、Swagger |
| `ruoyi-framework` | 安全、JWT、Redis/MyBatis/Druid 配置、切面、全局异常 |
| `ruoyi-system` | 用户、角色、菜单、部门、字典、参数、公告、日志等系统管理 |
| `ruoyi-common` | 通用工具、注解、基础领域对象 |
| `ruoyi-quartz` | 定时任务 |
| `ruoyi-generator` | 代码生成器 |
| `sql/` | 数据库初始化脚本（`ry_20260417.sql`、`quartz.sql`）及增量脚本 `sql/upgrade/` |

前端为独立仓库 `Chromatin_Predict_UI`（`https://github.com/wyyyyy04/Chromatin_Predict_UI`）。

## 快速开始

环境要求：JDK 17、Maven、MySQL、Redis。

1. 创建数据库 `ry-vue`（utf8mb4），依次导入 `sql/quartz.sql`、`sql/ry_20260417.sql`。
2. 修改 `ruoyi-admin/src/main/resources/application-druid.yml` 中的 MySQL / Redis 连接信息。
3. 在 `ruoyi-admin/src/main/resources/application.yml` 中按需修改 `ruoyi.profile`（文件上传根目录，需事先创建）等配置。
4. 构建并启动：

```bash
mvn clean package -DskipTests
java -jar ruoyi-admin/target/ruoyi-admin.jar
```

后端默认端口 `8080`，Swagger 文档地址 `http://localhost:8080/swagger-ui.html`，Druid 监控 `/druid/`。

## 文档

- [doc/ARCHITECTURE.MD](doc/ARCHITECTURE.MD) —— 系统架构说明
- [doc/Agent.md](doc/Agent.md) —— AI 助手开发规范
- [doc/平台环境使用手册.docx](doc/平台环境使用手册.docx) —— 环境使用手册

## 开源协议

[MIT](LICENSE)
