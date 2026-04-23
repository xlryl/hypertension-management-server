# Hypertension Management Server

基于 Spring Boot 3 + MyBatis-Plus + Flyway 的后端基础工程。

当前已实现：
- 用户注册 `/api/auth/register`
- 用户登录 `/api/auth/login`
- 获取当前用户 `/api/auth/me`
- 退出登录 `/api/auth/logout`
- JWT 鉴权与统一返回体
- `sys_user` 表 Flyway 初始化

## 运行

```bash
mvn spring-boot:run
```

默认端口：`8080`
默认上下文：`/api`

## 默认数据库

当前默认使用本地 H2 文件数据库，便于先把注册/登录联调跑通。
后续切到 MySQL 时，只需修改 `application.yml` 数据源配置，并保留 Flyway 脚本继续迁移。

## Swagger

启动后访问：
- `http://localhost:8080/api/swagger-ui/index.html`

## 当前接口

- `POST /api/auth/register`
- `POST /api/auth/login`
- `GET /api/auth/me`
- `POST /api/auth/logout`
