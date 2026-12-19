package cn.springcamp.spring.forwardedheaderswebflux;

import java.time.Duration;
import java.util.function.Consumer;

import org.springframework.http.HttpHeaders;
import org.springframework.test.web.reactive.server.WebTestClient;

/**
 * 向 /echo 发送探测请求，模拟"代理写入的真实头"和"客户端伪造、被代理透传的头"同时到达应用的场景。
 */
final class Probe {

    /**
     * 一组要加到请求上的头。
     */
    interface HeaderSet {

        void apply(HttpHeaders headers);
    }

    /** 可信代理写入的头：客户端真实 IP、协议、域名 */
    static final HeaderSet PROXY_HEADERS = headers -> {
        headers.set("X-Forwarded-For", "203.0.113.7");
        headers.set("X-Forwarded-Proto", "https");
        headers.set("X-Forwarded-Host", "www.example.com");
    };

    /** 恶意客户端自己带上、大多数代理会原样透传的头 */
    static final HeaderSet SPOOFED_FORWARDED =
            headers -> headers.set("Forwarded", "for=127.0.0.1;host=evil.example;proto=http");

    /** 代理在转发前剥掉的路径前缀 */
    static final HeaderSet PREFIX_API = headers -> headers.set("X-Forwarded-Prefix", "/api");

    /** 端口不合法的 Forwarded 头：只有解析它的配置才会返回 400 */
    static final HeaderSet MALFORMED_FORWARDED =
            headers -> headers.set("Forwarded", "host=example.com:invalidport");

    private final WebTestClient client;

    Probe(int port) {
        this.client = WebTestClient.bindToServer()
                .baseUrl("http://localhost:" + port)
                .responseTimeout(Duration.ofSeconds(10))
                .build();
    }

    /**
     * 应用处理完请求头之后看到的结果。
     */
    Echo echo(HeaderSet... headerSets) {
        return client.get().uri("/echo").headers(combine(headerSets))
                .exchange().expectStatus().isOk()
                .expectBody(Echo.class).returnResult().getResponseBody();
    }

    /**
     * 响应状态码。
     */
    int status(HeaderSet... headerSets) {
        return client.get().uri("/echo").headers(combine(headerSets))
                .exchange().returnResult(String.class).getStatus().value();
    }

    private static Consumer<HttpHeaders> combine(HeaderSet... headerSets) {
        return headers -> {
            for (HeaderSet headerSet : headerSets) {
                headerSet.apply(headers);
            }
        };
    }
}
