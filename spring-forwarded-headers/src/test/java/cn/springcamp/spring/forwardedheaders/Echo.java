package cn.springcamp.spring.forwardedheaders;

import java.util.Map;

/**
 * /echo 的返回值：应用处理完转发头之后看到的请求信息。
 */
record Echo(String scheme, String serverName, int serverPort, String remoteAddr, String requestURL,
            String contextPath, Map<String, String> forwardedHeaders) {
}
