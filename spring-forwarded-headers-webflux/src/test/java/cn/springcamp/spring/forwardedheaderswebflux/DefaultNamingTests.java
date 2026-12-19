package cn.springcamp.spring.forwardedheaderswebflux;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 默认配置：strategy=web-server，naming=x-forwarded。
 * 只认 X-Forwarded-*，客户端伪造的 Forwarded 头被忽略。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class DefaultNamingTests {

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
        assertThat(echo.remoteAddrResolved()).isTrue();
        assertThat(echo.path()).isEqualTo("/echo");
        assertThat(echo.contextPath()).isEmpty();
    }

    @Test
    void forwardedHeaderAloneHasNoEffect() {
        Echo echo = probe.echo(Probe.SPOOFED_FORWARDED);

        assertThat(echo.scheme()).isEqualTo("http");
        assertThat(echo.serverName()).isEqualTo("localhost");
        assertThat(echo.serverPort()).isEqualTo(port);
        assertThat(echo.path()).isEqualTo("/echo");
    }

    @Test
    void xForwardedPrefixIsIgnoredByDefault() {
        Echo echo = probe.echo(Probe.PROXY_HEADERS, Probe.PREFIX_API);

        assertThat(echo.path()).isEqualTo("/echo");
        assertThat(echo.contextPath()).isEmpty();
    }

    @Test
    void malformedForwardedHeaderIsNotParsed() {
        assertThat(probe.status(Probe.MALFORMED_FORWARDED)).isEqualTo(200);
    }
}
