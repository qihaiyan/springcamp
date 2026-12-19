# spring-jwt-auth

> [English](README.md) | 中文

为 Spring Boot REST 接口增加 JWT 认证：用户注册、签发 token 的登录过滤器、校验 token 的过滤器，以及无状态的 Spring Security 配置（SecurityFilterChain + lambda DSL）。

## 运行

无外部依赖（使用内嵌 H2 数据库）。

```bash
./gradlew :spring-jwt-auth:bootRun
```

```bash
# 注册用户
curl -H "Content-Type: application/json" -X POST -d '{
    "username": "admin",
    "password": "password"
}' http://localhost:8080/users/signup

# 登录，返回的 Authorization 响应头中即为 token
curl -i -H "Content-Type: application/json" -X POST -d '{
    "username": "admin",
    "password": "password"
}' http://localhost:8080/login

# 携带 token 调用接口
curl -H "Authorization: Bearer <token>" http://localhost:8080/hello
```

## 博客

[用JWT技术为SpringBoot的API增加授权保护](https://springcamp.cn/secure-spring-boot-APIs-with-JWT/)
