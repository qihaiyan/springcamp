# spring-jwt-auth

> English | [中文](README.zh-CN.md)

JWT authentication for Spring Boot REST APIs: user signup, a login filter that issues tokens, a filter that validates tokens, and a stateless Spring Security configuration (SecurityFilterChain + lambda DSL).

## Run

No external dependencies (embedded H2 database).

```bash
./gradlew :spring-jwt-auth:bootRun
```

```bash
# signup
curl -H "Content-Type: application/json" -X POST -d '{
    "username": "admin",
    "password": "password"
}' http://localhost:8080/users/signup

# login, the token is in the Authorization response header
curl -i -H "Content-Type: application/json" -X POST -d '{
    "username": "admin",
    "password": "password"
}' http://localhost:8080/login

# call the API with the token
curl -H "Authorization: Bearer <token>" http://localhost:8080/hello
```

## Blog

[用JWT技术为SpringBoot的API增加授权保护](https://springcamp.cn/secure-spring-boot-APIs-with-JWT/)（Chinese）
