package cn.springcamp.spring.ai.htmxchat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.deepseek.DeepSeekChatModel;
import org.springframework.ai.deepseek.DeepSeekChatOptions;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.reactive.function.BodyInserters;
import reactor.core.publisher.Flux;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ApplicationTest {

    @LocalServerPort
    int port;

    /** mock 掉大模型，测试不依赖真实的 DeepSeek API Key */
    @MockitoBean
    DeepSeekChatModel chatModel;

    WebTestClient client;

    @BeforeEach
    void setUp() {
        client = WebTestClient.bindToServer()
                .baseUrl("http://localhost:" + port)
                .responseTimeout(Duration.ofSeconds(10))
                .build();
    }

    @Test
    void indexPageLoads() {
        client.get().uri("/").exchange()
                .expectStatus().isOk()
                .expectBody(String.class)
                .value(html -> {
                    assertThat(html).contains("htmx.org@4.0.0");
                    assertThat(html).contains("alpinejs@3.17.2");
                    assertThat(html).contains("hx-ext=\"sse\"");
                    assertThat(html).contains("hx-post=\"/chat\"");
                    assertThat(html).contains("x-data=\"chatApp()\"");
                });
    }

    @Test
    void chatStreamsSkeletonThenPartialEvents() {
        when(chatModel.getOptions()).thenReturn(DeepSeekChatOptions.builder().build());
        when(chatModel.stream(any(Prompt.class))).thenReturn(Flux.just(
                chatResponse("你好"), chatResponse("，世界")));

        client.post().uri("/chat")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(BodyInserters.fromFormData("message", "你好").with("conversationId", "c1"))
                .exchange()
                .expectStatus().isOk()
                .expectHeader().contentTypeCompatibleWith(MediaType.TEXT_EVENT_STREAM)
                .expectBody(String.class)
                .value(body -> {
                    // 第 1 条 SSE 消息：用户气泡 + 带唯一 id 和打字动画的 AI 气泡骨架
                    assertThat(body).contains("message user");
                    assertThat(body).contains("你好");
                    assertThat(body).contains("typing-dots");
                    assertThat(body).contains("id=\"ans-");
                    // 后续消息：hx-partial 整段替换 AI 气泡文本，内容逐 token 累积
                    assertThat(body).contains("hx-partial");
                    assertThat(body).contains("你好");
                    assertThat(body).contains("你好，世界");
                });
    }

    @Test
    void clearRemovesConversation() {
        client.delete().uri("/chat?conversationId=c1").exchange()
                .expectStatus().isOk();
    }

    @Test
    void historyIsCarriedAcrossTurnsOfTheSameConversation() {
        stubModelEchoesTheQuestion();

        chat("c-memory", "第一轮问题");
        chat("c-memory", "第二轮问题");
        chat("c-other", "另一个会话的问题");

        List<Prompt> prompts = promptsSentToModel();
        // 第 1 轮没有历史
        assertThat(historyOf(prompts.get(0))).isEmpty();
        // 第 2 轮：第 1 轮的问答作为历史带给了模型
        assertThat(historyOf(prompts.get(1)))
                .extracting(Message::getText)
                .containsExactly("第一轮问题", "答第一轮问题");
        // 不同会话 id 之间互相隔离
        assertThat(historyOf(prompts.get(2))).isEmpty();
    }

    @Test
    void deletingAConversationClearsItsHistory() {
        stubModelEchoesTheQuestion();

        chat("c-clear", "删除前的问题");
        client.delete().uri("/chat?conversationId=c-clear").exchange().expectStatus().isOk();
        chat("c-clear", "删除后的问题");

        List<Prompt> prompts = promptsSentToModel();
        assertThat(historyOf(prompts.get(1))).isEmpty();
    }

    @Test
    void historyIsLimitedToTheLastTwentyMessages() {
        stubModelEchoesTheQuestion();

        for (int i = 1; i <= 12; i++) {
            chat("c-window", "问题" + i);
        }

        // 每轮问答占 2 条消息：第 11 轮时前 10 轮共 20 条，刚好都在窗口内
        List<Prompt> prompts = promptsSentToModel();
        assertThat(historyOf(prompts.get(10)))
                .extracting(Message::getText)
                .contains("问题1", "答问题1", "问题10", "答问题10");
        // 第 12 轮：窗口只取最近 20 条，第 1 轮滑出
        assertThat(historyOf(prompts.get(11))).hasSize(20);
        assertThat(historyOf(prompts.get(11)))
                .extracting(Message::getText)
                .doesNotContain("问题1", "答问题1")
                .contains("问题2", "答问题2", "问题11", "答问题11");
    }

    /** 让 mock 模型把本轮提问原样回显，便于在后续请求的提示词里认出上一轮的问答 */
    private void stubModelEchoesTheQuestion() {
        when(chatModel.getOptions()).thenReturn(DeepSeekChatOptions.builder().build());
        when(chatModel.stream(any(Prompt.class))).thenAnswer(invocation -> {
            Prompt prompt = invocation.getArgument(0);
            String question = prompt.getInstructions().stream()
                    .filter(m -> m.getMessageType() == MessageType.USER)
                    .map(Message::getText)
                    .reduce((first, second) -> second)   // 最后一条用户消息就是本轮提问
                    .orElse("");
            return Flux.just(chatResponse("答" + question));
        });
    }

    private void chat(String conversationId, String message) {
        client.post().uri("/chat")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(BodyInserters.fromFormData("message", message).with("conversationId", conversationId))
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class);   // 读完整个 SSE 流，本轮回答才算结束
    }

    /** mock 模型收到的提示词，按调用先后排列 */
    private List<Prompt> promptsSentToModel() {
        return Mockito.mockingDetails(chatModel).getInvocations().stream()
                .filter(i -> i.getMethod().getName().equals("stream"))
                .map(i -> (Prompt) i.getArgument(0))
                .toList();
    }

    /** 提示词里除 system 消息和本轮提问之外的历史消息 */
    private static List<Message> historyOf(Prompt prompt) {
        List<Message> nonSystem = prompt.getInstructions().stream()
                .filter(m -> m.getMessageType() != MessageType.SYSTEM)
                .toList();
        return nonSystem.subList(0, nonSystem.size() - 1);
    }

    private static ChatResponse chatResponse(String text) {
        return new ChatResponse(List.of(new Generation(new AssistantMessage(text))));
    }
}
