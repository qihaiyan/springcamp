package cn.springcamp.spring.forwardedheaderswebflux;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * use-prefix=true：根据 X-Forwarded-Prefix 还原被代理剥掉的路径前缀。
 * Reactor Netty 自身支持这个头，Tomcat 和 Jetty 则需要改用 framework 策略。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "server.request.header.forwarded.use-prefix=true")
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

        assertThat(echo.path()).isEqualTo("/api/echo");
        assertThat(echo.contextPath()).isEqualTo("/api");
    }
}
