# spring-forwarded-headers

> [English](README.md) | 中文

转发头（X-Forwarded-* 与 Forwarded）示例：Jetty + Spring Boot 4.2 的 `server.request.header.forwarded.*` 配置。默认只认 `X-Forwarded-*`，客户端伪造的 `Forwarded` 头被忽略；每种配置组合的行为都写成了测试。

## 运行

无外部依赖。

```bash
./gradlew :spring-forwarded-headers:bootRun
```

启动后模拟代理转发过来的请求，前三个头由代理写入，最后一个头是客户端伪造、被代理原样透传的：

```bash
curl -s http://localhost:8080/echo \
  -H 'X-Forwarded-For: 203.0.113.7' \
  -H 'X-Forwarded-Proto: https' \
  -H 'X-Forwarded-Host: www.example.com' \
  -H 'Forwarded: for=127.0.0.1;host=evil.example;proto=http'
```

返回的 `scheme`、`serverName`、`remoteAddr` 来自 `X-Forwarded-*`。把 `application.yml` 里的 `naming` 改成 `rfc-7239` 再请求一次，它们就变成了 `Forwarded` 头里的值。

## 测试

```bash
./gradlew :spring-forwarded-headers:test
```

| 测试类 | 配置 | 验证的行为 |
| --- | --- | --- |
| `DefaultNamingTests` | `web-server` + 默认命名 | 只认 `X-Forwarded-*`，忽略 `Forwarded` 和 `X-Forwarded-Prefix` |
| `Rfc7239NamingTests` | `web-server` + `naming=rfc-7239` | 只认 `Forwarded`，格式不合法时返回 400 |
| `FrameworkStrategyTests` | `framework` + 默认命名 | 改由 `ForwardedHeaderFilter` 处理，处理后转发头从请求里被去掉 |
| `UsePrefixTests` | `framework` + `use-prefix=true` | `X-Forwarded-Prefix` 变成 contextPath（Jetty 自身不支持这个头） |
| `LegacyFilterTests` | 无参构造的 `ForwardedHeaderFilter` | Spring Boot 4.2 之前的行为：两种头都认，`Forwarded` 优先，请求被伪造 |

## 配套博客

[Spring Boot 4.2 转发头安全默认值：X-Forwarded-* 与 Forwarded](https://springcamp.cn/spring-forwarded-headers/)
