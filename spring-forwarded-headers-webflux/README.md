# spring-forwarded-headers-webflux

> English | [中文](README.zh-CN.md)

The WebFlux version of the forwarded headers (`X-Forwarded-*` vs `Forwarded`) example: Reactor Netty on Spring Boot 4.2 and the `server.request.header.forwarded.*` properties. Only `X-Forwarded-*` is honored by default, so a `Forwarded` header injected by the client is ignored. Every configuration is covered by a test.

## Run

No external dependencies.

```bash
./gradlew :spring-forwarded-headers-webflux:bootRun
```

Simulate a request forwarded by a proxy. The first three headers are written by the proxy; the last one is injected by the client and passed through untouched:

```bash
curl -s http://localhost:8080/echo \
  -H 'X-Forwarded-For: 203.0.113.7' \
  -H 'X-Forwarded-Proto: https' \
  -H 'X-Forwarded-Host: www.example.com' \
  -H 'Forwarded: for=127.0.0.1;host=evil.example;proto=http'
```

`scheme`, `serverName` and `remoteAddr` come from the `X-Forwarded-*` headers. Change `naming` to `rfc-7239` in `application.yml` and send the request again: now they are taken from the `Forwarded` header.

## Tests

```bash
./gradlew :spring-forwarded-headers-webflux:test
```

| Test class | Configuration | What it checks |
| --- | --- | --- |
| `DefaultNamingTests` | `web-server` + default naming | Only `X-Forwarded-*` is honored; `Forwarded` and `X-Forwarded-Prefix` are ignored |
| `Rfc7239NamingTests` | `web-server` + `naming=rfc-7239` | Only `Forwarded` is honored; a malformed value is rejected with 400 |
| `FrameworkStrategyTests` | `framework` + default naming | Handled by `ForwardedHeaderTransformer` instead; the `remoteAddress` it sets is unresolved, so `getAddress()` returns null |
| `UsePrefixTests` | `web-server` + `use-prefix=true` | `X-Forwarded-Prefix` becomes the context path (Reactor Netty itself supports this header) |
| `LegacyTransformerTests` | no-arg `ForwardedHeaderTransformer` | Behavior before Spring Boot 4.2: both kinds are accepted, `Forwarded` wins, the request is spoofed |

## Blog

[Spring Boot 4.2 转发头安全默认值：X-Forwarded-* 与 Forwarded](https://springcamp.cn/spring-forwarded-headers/)（Chinese）
