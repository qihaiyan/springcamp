package cn.springcamp.spring.forwardedheaderswebflux;

import java.util.Objects;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * strategy=framework：由 Spring 的 ForwardedHeaderTransformer 处理，与容器无关。
 * 默认命名下同样只认 X-Forwarded-*；处理完之后 Transformer 会把转发头从请求里去掉。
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
        assertThat(echo.remoteAddr()).isEqualTo("203.0.113.7");
        assertThat(echo.path()).isEqualTo("/echo");
    }

    @Test
    void remoteAddressIsUnresolved() {
        Echo echo = probe.echo(Probe.PROXY_HEADERS);

        // Transformer 给出的是未解析的地址：getAddress() 为 null，取 IP 要用 getHostString()
        assertThat(echo.remoteAddr()).isEqualTo("203.0.113.7");
        assertThat(echo.remoteAddrResolved()).isFalse();
    }

    @Test
    void forwardedHeadersAreHiddenFromTheApplication() {
        Echo echo = probe.echo(Probe.PROXY_HEADERS, Probe.SPOOFED_FORWARDED, Probe.PREFIX_API);

        assertThat(echo.forwardedHeaders().values()).allMatch(Objects::isNull);
    }

    @Test
    void malformedForwardedHeaderIsNotParsed() {
        assertThat(probe.status(Probe.MALFORMED_FORWARDED)).isEqualTo(200);
    }
}
