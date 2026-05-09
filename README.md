# Hypertension Management Server

高血压管理后端服务，基于中国高血压临床指南（2024版）实现高血压筛查、诊断、心血管风险评估及个性化用药方案。

## 技术栈

| 层级 | 技术 | 版本 |
|------|------|------|
| 语言 | Java | 17 |
| 框架 | Spring Boot | 3.2.5 |
| ORM | MyBatis-Plus | 3.5.6 |
| 数据库 | MySQL | 8.0.33 |
| 数据库迁移 | Flyway | 随 Spring Boot 管理 |
| 安全框架 | Spring Security + JWT (jjwt) | 0.12.5 |
| API 文档 | SpringDoc OpenAPI (Swagger UI) | 2.5.0 |
| 构建工具 | Maven | — |

## 项目结构

```
src/main/java/com/company/hypertension/
├── common/          # 统一响应体、全局异常处理、数据包信封
├── config/          # CORS、Spring Security、响应加密配置
├── security/        # JWT 鉴权、RSA+AES-GCM 数据包加解密
├── auth/            # 用户认证模块（注册/登录/登出）
├── dict/            # 业务字典模块（表单选项配置化）
├── diagnosis/       # 核心诊断模块（三大临床评估 + 综合评价）
└── resources/
    └── db/migration/   # Flyway 脚本 V1~V5
```

## 环境要求

- Java 17+
- Maven 3.x
- MySQL 8.x（数据库名：`hypertension_management`）

## 快速启动

```bash
# 克隆项目后执行
mvn spring-boot:run
```

- 服务端口：`8081`
- 上下文路径：`/api`
- Swagger UI：http://localhost:8081/api/swagger-ui/index.html

> 首次启动时 Flyway 会自动建表并初始化业务字典数据。

## 核心功能

### 1. 用户认证

| 方法 | 路径 | 鉴权 | 说明 |
|------|------|------|------|
| POST | `/api/auth/register` | 否 | 用户注册 |
| POST | `/api/auth/login` | 否 | 用户登录，返回 JWT |
| GET | `/api/auth/packet-public-key` | 否 | 获取 RSA-2048 公钥 |
| GET | `/api/auth/me` | 是 | 获取当前用户信息 |
| POST | `/api/auth/logout` | 是 | 退出登录 |

### 2. 业务字典

| 方法 | 路径 | 鉴权 | 说明 |
|------|------|------|------|
| GET | `/api/system/dict/data/all` | 是 | 获取全量业务字典（按模块分组） |

字典分为四个模块：`common`（通用）、`preliminaryDiagnosis`（初步诊断）、`cardiovascularRisk`（心血管风险）、`objectivesAndMedication`（目标与用药）。

### 3. 高血压诊断

| 方法 | 路径 | 鉴权 | 说明 |
|------|------|------|------|
| POST | `/api/hypertension/diagnosis/submit` | 是 | 提交诊断表单 |

根据 `moduleCode` 分发到三个诊断引擎：

- **`preliminaryDiagnosis`** — 初步诊断：血压分级、危险分层、靶器官损害评估、用药建议
- **`cardiovascularRisk`** — 心血管风险评估：10年ASCVD风险分层（低/中/高/极高危）
- **`objectivesAndMedication`** — 个体化目标与用药：基于合并症的降压目标和药物方案

### 4. 诊断记录

| 方法 | 路径 | 鉴权 | 说明 |
|------|------|------|------|
| GET | `/api/hypertension/record/{patientId}?module=xxx` | 是 | 获取患者最新诊断记录 |
| GET | `/api/hypertension/record/{patientId}/history?module=xxx` | 是 | 获取患者诊断历史 |
| GET | `/api/hypertension/record/{patientId}/comprehensive` | 是 | 综合评价（聚合三个模块结果） |

## 数据库表结构

| 表名 | 说明 |
|------|------|
| `sys_user` | 系统用户（用户名、BCrypt密码、状态等） |
| `sys_biz_dict_type` | 业务字典类型（按模块分组） |
| `sys_biz_dict_item` | 业务字典项（选项标签、值、排序） |
| `diagnosis_record` | 诊断记录（患者ID、模块、表单JSON、结果JSON） |

所有表由 Flyway 脚本自动管理，脚本位于 `src/main/resources/db/migration/`。

## 安全特性

- **JWT 无状态鉴权**：HMAC-SHA 签名，2小时过期
- **BCrypt 密码哈希**
- **RSA+AES-GCM 数据包加密**（可选）：客户端获取公钥后，通过混合加密实现请求/响应端到端加密，含时间戳防重放校验
- **CORS**：允许所有来源

## 统一响应格式

```json
{
  "code": 200,
  "msg": "success",
  "data": { ... }
}
```
