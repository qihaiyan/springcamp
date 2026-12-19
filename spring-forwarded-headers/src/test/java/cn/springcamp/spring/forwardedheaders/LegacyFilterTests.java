package cn.springcamp.spring.forwardedheaders;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.web.filter.ForwardedHeaderFilter;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 对照组：自己声明无参构造的 ForwardedHeaderFilter，也就是 Spring Boot 4.2 之前自动配置的行为。
 * 两种头都接受，Forwarded 优先，X-Forwarded-Prefix 默认生效，所以请求被伪造了。
 * 无参构造器在 Spring Framework 7.1 中已经废弃，这里只是为了演示旧行为。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "server.request.header.forwarded.strategy=framework")
@Import(LegacyFilterTests.LegacyForwardedHeaderFilter.class)
class LegacyFilterTests {

    @LocalServerPort
    int port;

    Probe probe;

    @BeforeEach
    void setUp() {
        probe = new Probe(port);
    }

    @Test
    void spoofedForwardedHeaderWinsOverXForwardedHeaders() {
        Echo echo = probe.echo(Probe.PROXY_HEADERS, Probe.SPOOFED_FORWARDED);

        assertThat(echo.scheme()).isEqualTo("http");
        assertThat(echo.serverName()).isEqualTo("evil.example");
        assertThat(echo.serverPort()).isEqualTo(80);
        assertThat(echo.remoteAddr()).isEqualTo("127.0.0.1");
        assertThat(echo.requestURL()).isEqualTo("http://evil.example/echo");
    }

    @Test
    void xForwardedPrefixIsEnabledByDefault() {
        Echo echo = probe.echo(Probe.PROXY_HEADERS, Probe.PREFIX_API);

        assertThat(echo.contextPath()).isEqualTo("/api");
    }

    @TestConfiguration
    static class LegacyForwardedHeaderFilter {

        @Bean
        @SuppressWarnings("removal")
        ForwardedHeaderFilter forwardedHeaderFilter() {
            return new ForwardedHeaderFilter();
        }
    }
}
