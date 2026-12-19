package cn.springcamp.spring.forwardedheaders;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * use-prefix=true：根据 X-Forwarded-Prefix 还原被代理剥掉的路径前缀。
 * Jetty 自身不支持这个头，所以这里配合 framework 策略（web-server + use-prefix 在 Jetty 上启动失败）。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"server.request.header.forwarded.strategy=framework",
                "server.request.header.forwarded.use-prefix=true"})
class UsePrefixTests {

    @LocalServerPort
    int port;

    Probe probe;

    @BeforeEach
    void setUp() {
        probe = new Probe(port);
    }

    @Test
    void forwardedPrefixBecomesTheContextPath() {
        Echo echo = probe.echo(Probe.PROXY_HEADERS, Probe.PREFIX_API);

        assertThat(echo.contextPath()).isEqualTo("/api");
        assertThat(echo.requestURL()).isEqualTo("https://www.example.com/api/echo");
    }
}
