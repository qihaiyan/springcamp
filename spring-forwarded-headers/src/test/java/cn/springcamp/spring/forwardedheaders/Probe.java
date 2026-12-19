package cn.springcamp.spring.forwardedheaders;

import java.util.function.Consumer;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.client.RestClient;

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

    private final RestClient restClient;

    Probe(int port) {
        this.restClient = RestClient.builder().baseUrl("http://localhost:" + port).build();
    }

    /**
     * 应用处理完请求头之后看到的结果。
     */
    Echo echo(HeaderSet... headerSets) {
        return restClient.get().uri("/echo").headers(combine(headerSets)).retrieve().body(Echo.class);
    }

    /**
     * 响应状态码，4xx、5xx 不抛异常。
     */
    HttpStatusCode status(HeaderSet... headerSets) {
        return restClient.get().uri("/echo").headers(combine(headerSets)).retrieve()
                .onStatus(ignored -> true, (request, response) -> {
                }).toEntity(String.class).getStatusCode();
    }

    private static Consumer<HttpHeaders> combine(HeaderSet... headerSets) {
        return headers -> {
            for (HeaderSet headerSet : headerSets) {
                headerSet.apply(headers);
            }
        };
    }
}
