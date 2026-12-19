package cn.springcamp.spring.forwardedheaders;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * naming=rfc-7239：只认标准的 Forwarded 头，X-Forwarded-* 被忽略。
 * 只有整条链路（代理、负载均衡）都使用 Forwarded 头时才应该这样配置。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "server.request.header.forwarded.naming=rfc-7239")
class Rfc7239NamingTests {

    @LocalServerPort
    int port;

    Probe probe;

    @BeforeEach
    void setUp() {
        probe = new Probe(port);
    }

    @Test
    void forwardedHeaderIsUsedAndXForwardedHeadersAreIgnored() {
        Echo echo = probe.echo(Probe.PROXY_HEADERS, Probe.SPOOFED_FORWARDED);

        assertThat(echo.scheme()).isEqualTo("http");
        assertThat(echo.serverName()).isEqualTo("evil.example");
        assertThat(echo.serverPort()).isEqualTo(80);
        assertThat(echo.remoteAddr()).isEqualTo("127.0.0.1");
        assertThat(echo.requestURL()).isEqualTo("http://evil.example/echo");
    }

    @Test
    void xForwardedHeadersAloneHaveNoEffect() {
        Echo echo = probe.echo(Probe.PROXY_HEADERS);

        assertThat(echo.scheme()).isEqualTo("http");
        assertThat(echo.serverName()).isEqualTo("localhost");
        assertThat(echo.serverPort()).isEqualTo(port);
        assertThat(echo.requestURL()).isEqualTo("http://localhost:" + port + "/echo");
    }

    @Test
    void malformedForwardedHeaderIsRejected() {
        assertThat(probe.status(Probe.MALFORMED_FORWARDED).value()).isEqualTo(400);
    }
}
