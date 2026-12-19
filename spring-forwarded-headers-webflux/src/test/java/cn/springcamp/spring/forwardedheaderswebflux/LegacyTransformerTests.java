package cn.springcamp.spring.forwardedheaderswebflux;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.web.server.adapter.ForwardedHeaderTransformer;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 对照组：自己声明无参构造的 ForwardedHeaderTransformer，也就是 Spring Boot 4.2 之前自动配置的行为。
 * 两种头都接受，Forwarded 优先，X-Forwarded-Prefix 默认生效，所以请求被伪造了。
 * 无参构造器在 Spring Framework 7.1 中已经废弃，这里只是为了演示旧行为。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "server.request.header.forwarded.strategy=framework")
@Import(LegacyTransformerTests.LegacyForwardedHeaderTransformer.class)
class LegacyTransformerTests {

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
        assertThat(echo.remoteAddr()).isEqualTo("127.0.0.1");
        assertThat(echo.path()).isEqualTo("/echo");
    }

    @Test
    void xForwardedPrefixIsEnabledByDefault() {
        Echo echo = probe.echo(Probe.PROXY_HEADERS, Probe.PREFIX_API);

        assertThat(echo.path()).isEqualTo("/api/echo");
        assertThat(echo.contextPath()).isEqualTo("/api");
    }

    @TestConfiguration
    static class LegacyForwardedHeaderTransformer {

        // bean 的名字必须是 forwardedHeaderTransformer，WebHttpHandlerBuilder 按名字查找它
        @Bean
        @SuppressWarnings("removal")
        ForwardedHeaderTransformer forwardedHeaderTransformer() {
            return new ForwardedHeaderTransformer();
        }
    }
}
