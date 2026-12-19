package cn.springcamp.spring.forwardedheaders;

import java.util.Objects;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * strategy=framework：由 Spring 的 ForwardedHeaderFilter 处理，与容器无关。
 * 默认命名下同样只认 X-Forwarded-*；处理完之后 Filter 会把转发头从请求里去掉。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "server.request.header.forwarded.strategy=framework")
class FrameworkStrategyTests {

    @LocalServerPort
    int port;

    Probe probe;

    @BeforeEach
    void setUp() {
        probe = new Probe(port);
    }

    @Test
    void xForwardedHeadersAreUsedAndSpoofedForwardedIsIgnored() {
        Echo echo = probe.echo(Probe.PROXY_HEADERS, Probe.SPOOFED_FORWARDED);

        assertThat(echo.scheme()).isEqualTo("https");
        assertThat(echo.serverName()).isEqualTo("www.example.com");
        assertThat(echo.serverPort()).isEqualTo(443);
        assertThat(echo.remoteAddr()).isEqualTo("203.0.113.7");
        assertThat(echo.requestURL()).isEqualTo("https://www.example.com/echo");
    }

    @Test
    void forwardedHeaderAloneHasNoEffect() {
        Echo echo = probe.echo(Probe.SPOOFED_FORWARDED);

        assertThat(echo.scheme()).isEqualTo("http");
        assertThat(echo.serverName()).isEqualTo("localhost");
        assertThat(echo.serverPort()).isEqualTo(port);
        assertThat(echo.requestURL()).isEqualTo("http://localhost:" + port + "/echo");
    }

    @Test
    void forwardedHeadersAreHiddenFromTheApplication() {
        Echo echo = probe.echo(Probe.PROXY_HEADERS, Probe.SPOOFED_FORWARDED, Probe.PREFIX_API);

        assertThat(echo.forwardedHeaders().values()).allMatch(Objects::isNull);
    }

    @Test
    void malformedForwardedHeaderIsNotParsed() {
        assertThat(probe.status(Probe.MALFORMED_FORWARDED).value()).isEqualTo(200);
    }
}
