package cn.springcamp.spring.forwardedheaders;

import java.util.LinkedHashMap;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 返回应用处理完转发头之后看到的请求信息。
 */
@RestController
public class EchoController {

    private static final String[] FORWARDED_HEADER_NAMES = {"Forwarded", "X-Forwarded-For", "X-Forwarded-Proto",
            "X-Forwarded-Host", "X-Forwarded-Prefix"};

    @GetMapping("/echo")
    public Map<String, Object> echo(HttpServletRequest request) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("scheme", request.getScheme());
        result.put("serverName", request.getServerName());
        result.put("serverPort", request.getServerPort());
        result.put("remoteAddr", request.getRemoteAddr());
        result.put("requestURL", request.getRequestURL().toString());
        result.put("contextPath", request.getContextPath());
        result.put("forwardedHeaders", forwardedHeaders(request));
        return result;
    }

    /**
     * 应用仍然能看到的转发头原始值。web-server 策略下容器不删除这些头，framework 策略下 Filter 会把它们藏起来。
     */
    private static Map<String, String> forwardedHeaders(HttpServletRequest request) {
        Map<String, String> headers = new LinkedHashMap<>();
        for (String name : FORWARDED_HEADER_NAMES) {
            headers.put(name, request.getHeader(name));
        }
        return headers;
    }
}
