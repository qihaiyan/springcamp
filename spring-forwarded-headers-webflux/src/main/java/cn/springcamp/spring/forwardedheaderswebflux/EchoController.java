package cn.springcamp.spring.forwardedheaderswebflux;

import java.net.InetSocketAddress;
import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;

/**
 * 返回应用处理完转发头之后看到的请求信息。
 */
@RestController
public class EchoController {

    private static final String[] FORWARDED_HEADER_NAMES = {"Forwarded", "X-Forwarded-For", "X-Forwarded-Proto",
            "X-Forwarded-Host", "X-Forwarded-Prefix"};

    @GetMapping("/echo")
    public Map<String, Object> echo(ServerWebExchange exchange) {
        ServerHttpRequest request = exchange.getRequest();
        URI uri = request.getURI();
        InetSocketAddress remoteAddress = request.getRemoteAddress();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("scheme", uri.getScheme());
        result.put("serverName", uri.getHost());
        result.put("serverPort", uri.getPort());
        // getHostString() 对已解析、未解析的地址都可用：ForwardedHeaderTransformer 给出的是未解析的地址
        result.put("remoteAddr", remoteAddress == null ? null : remoteAddress.getHostString());
        result.put("remoteAddrResolved", remoteAddress != null && remoteAddress.getAddress() != null);
        result.put("path", uri.getRawPath());
        result.put("contextPath", request.getPath().contextPath().value());
        result.put("forwardedHeaders", forwardedHeaders(request.getHeaders()));
        return result;
    }

    /**
     * 应用仍然能看到的转发头原始值。web-server 策略下 Reactor Netty 不删除这些头，framework 策略下 Transformer 会把它们去掉。
     */
    private static Map<String, String> forwardedHeaders(HttpHeaders headers) {
        Map<String, String> result = new LinkedHashMap<>();
        for (String name : FORWARDED_HEADER_NAMES) {
            result.put(name, headers.getFirst(name));
        }
        return result;
    }
}
