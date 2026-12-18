package com.campus;

import com.campus.entity.User;
import com.campus.repository.UserRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.net.http.WebSocketHandshakeException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * WebSocket 实时推送集成测试：真实端口 + JDK WebSocket 客户端（MockMvc 测不了升级握手）。
 *
 * <p>覆盖：握手鉴权（无效 token 返回 401）/ connected 事件 / 私信发送后接收方实时收到 message 事件 /
 * 打开会话已读后收到 unread 事件 / 报名成功通知实时收到 notification 事件。</p>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=jdbc:h2:mem:campus_ws_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE")
class WebSocketIntegrationTest {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private final HttpClient http = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(java.time.Duration.ofSeconds(10))
            .build();

    @BeforeEach
    void setUpUsers() {
        createIfAbsent("20240101", "林晓雨", "student", 130);
        createIfAbsent("teacher", "陈思远", "teacher", 0);
        createIfAbsent("admin", "管理员", "admin", 0);
    }

    private void createIfAbsent(String account, String name, String role, int points) {
        if (userRepository.existsByAccount(account)) {
            return;
        }
        User user = new User();
        user.setAccount(account);
        user.setPassword(passwordEncoder.encode("123456"));
        user.setName(name);
        user.setRole(role);
        user.setCollege("计算机与大数据学院");
        user.setClassName("计算机科学与技术2401");
        user.setBio("测试用户");
        user.setAvatarColor("#2f6fed");
        user.setPoints(points);
        user.setStatus(1);
        user.setCreateTime(LocalDateTime.now());
        userRepository.save(user);
    }

    // ------------------------------------------------------------------ HTTP 辅助

    private String baseUrl() {
        return "http://localhost:" + port;
    }

    private HttpResponse<String> post(String path, String token, String body) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl() + path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        return http.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private HttpResponse<String> get(String path, String token) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl() + path)).GET();
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        return http.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private String loginBody(String account) throws Exception {
        HttpResponse<String> response = post("/api/auth/login", null,
                "{\"account\":\"" + account + "\",\"password\":\"123456\"}");
        assertThat(response.statusCode()).as("login " + account + " -> " + response.body()).isEqualTo(200);
        return response.body();
    }

    private String login(String account) throws Exception {
        return JsonPath.read(loginBody(account), "$.token");
    }

    private WebSocket connect(String token) throws Exception {
        URI uri = URI.create("ws://localhost:" + port + "/ws?token=" + URLEncoder.encode(token, StandardCharsets.UTF_8));
        return http.newWebSocketBuilder()
                .connectTimeout(java.time.Duration.ofSeconds(10))
                .buildAsync(uri, new EventListener())
                .get(15, TimeUnit.SECONDS);
    }

    // ------------------------------------------------------------------ 测试

    @Test
    void handshakeWithoutValidTokenIsRejected() throws Exception {
        EventListener listener = new EventListener();
        CompletionStage<WebSocket> stage = http.newWebSocketBuilder()
                .buildAsync(URI.create("ws://localhost:" + port + "/ws?token=not-a-valid-token"), listener);
        Throwable error = null;
        try {
            stage.toCompletableFuture().get(10, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            error = e.getCause();
        }
        assertThat(error).isInstanceOf(WebSocketHandshakeException.class);
        assertThat(((WebSocketHandshakeException) error).getResponse().statusCode()).isEqualTo(401);
    }

    @Test
    void websocketPushesMessageAndNotificationAfterCommit() throws Exception {
        String studentLogin = loginBody("20240101");
        String studentToken = JsonPath.read(studentLogin, "$.token");
        long studentId = ((Number) JsonPath.read(studentLogin, "$.user.id")).longValue();
        String teacherToken = login("teacher");

        EventListener listener = new EventListener();
        URI wsUri = URI.create("ws://localhost:" + port + "/ws?token="
                + URLEncoder.encode(studentToken, StandardCharsets.UTF_8));
        WebSocket ws = http.newWebSocketBuilder()
                .connectTimeout(java.time.Duration.ofSeconds(10))
                .buildAsync(wsUri, listener)
                .get(15, TimeUnit.SECONDS);
        try {
            // 1) 连接建立后收到 connected（带当前未读数）
            String connected = listener.awaitType("connected", 10);
            assertThat(((Number) JsonPath.read(connected, "$.userId")).longValue()).isEqualTo(studentId);
            assertThat((Object) JsonPath.read(connected, "$.unreadMessages")).isNotNull();
            assertThat((Object) JsonPath.read(connected, "$.unreadNotifications")).isNotNull();

            // 2) 教师打开发起会话并发送私信 -> 学生 WebSocket 实时收到 message
            HttpResponse<String> conv = post("/api/messages/conversations/with/" + studentId,
                    teacherToken, "{}");
            assertThat(conv.statusCode()).as(conv.body()).isEqualTo(200);
            long conversationId = ((Number) JsonPath.read(conv.body(), "$.id")).longValue();
            String content = "WebSocket实时推送测试-" + System.currentTimeMillis();
            HttpResponse<String> sent = post("/api/messages/conversations/" + conversationId + "/messages",
                    teacherToken, "{\"content\":\"" + content + "\",\"type\":\"text\"}");
            assertThat(sent.statusCode()).as(sent.body()).isEqualTo(200);

            String messageEvent = listener.awaitType("message", 10);
            assertThat(((Number) JsonPath.read(messageEvent, "$.conversationId")).longValue()).isEqualTo(conversationId);
            assertThat((String) JsonPath.read(messageEvent, "$.message.content")).isEqualTo(content);
            assertThat((Boolean) JsonPath.read(messageEvent, "$.message.isMine")).isFalse();
            assertThat(((Number) JsonPath.read(messageEvent, "$.unreadMessages")).intValue()).isGreaterThanOrEqualTo(1);

            // 3) 学生打开会话（REST 标记已读）-> 收到 unread 事件，未读归零
            HttpResponse<String> msgs = get("/api/messages/conversations/" + conversationId
                    + "/messages?page=1&pageSize=50", studentToken);
            assertThat(msgs.statusCode()).as(msgs.body()).isEqualTo(200);
            String unreadEvent = listener.awaitType("unread", 10);
            assertThat(((Number) JsonPath.read(unreadEvent, "$.unreadMessages")).intValue()).isZero();

            // 4) 学生报名教师新建的活动 -> 收到「报名成功」通知的实时推送
            LocalDateTime start = LocalDateTime.now().plusDays(2).withHour(9).withMinute(0).withSecond(0).withNano(0);
            LocalDateTime end = start.plusHours(2);
            LocalDateTime deadline = LocalDateTime.now().plusDays(1);
            String createJson = String.format("{\"title\":\"WS测试活动-%d\",\"cover\":\"/uploads/cover-01.jpg\","
                            + "\"intro\":\"ws测试\",\"content\":\"ws测试\",\"category\":\"志愿服务\","
                            + "\"location\":\"测试地点\",\"startTime\":\"%s\",\"endTime\":\"%s\","
                            + "\"signupDeadline\":\"%s\",\"maxParticipants\":10,\"points\":5,"
                            + "\"needSignin\":false}",
                    System.currentTimeMillis(), TIME.format(start), TIME.format(end), TIME.format(deadline));
            HttpResponse<String> created = post("/api/activities", teacherToken, createJson);
            assertThat(created.statusCode()).as(created.body()).isEqualTo(200);
            long activityId = ((Number) JsonPath.read(created.body(), "$.id")).longValue();
            HttpResponse<String> enrolled = post("/api/activities/" + activityId + "/enroll",
                    studentToken, "{\"remark\":\"ws 测试报名\"}");
            assertThat(enrolled.statusCode()).as(enrolled.body()).isEqualTo(200);

            String notificationEvent = listener.awaitType("notification", 10);
            assertThat((String) JsonPath.read(notificationEvent, "$.notification.title")).isEqualTo("报名成功");
            assertThat((String) JsonPath.read(notificationEvent, "$.notification.type")).isEqualTo("activity");
            assertThat(((Number) JsonPath.read(notificationEvent, "$.unreadNotifications")).intValue()).isGreaterThanOrEqualTo(1);
        } finally {
            ws.sendClose(WebSocket.NORMAL_CLOSURE, "bye").get(5, TimeUnit.SECONDS);
        }
    }

    // ------------------------------------------------------------------ 监听器

    private static final class EventListener implements WebSocket.Listener {
        private final BlockingQueue<String> queue = new LinkedBlockingQueue<>();
        private final List<String> received = new CopyOnWriteArrayList<>();
        private final StringBuilder partial = new StringBuilder();

        @Override
        public void onOpen(WebSocket webSocket) {
            webSocket.request(1);
        }

        @Override
        public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
            partial.append(data);
            if (last) {
                queue.add(partial.toString());
                partial.setLength(0);
            }
            webSocket.request(1);
            return null;
        }

        @Override
        public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
            return null;
        }

        @Override
        public void onError(WebSocket webSocket, Throwable error) {
            System.err.println("WebSocket listener error: " + error);
        }

        String awaitType(String type, long seconds) throws InterruptedException {
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(seconds);
            while (true) {
                long remaining = deadline - System.nanoTime();
                if (remaining <= 0) {
                    throw new AssertionError("等待 WebSocket 事件超时：" + type + "，已收到：" + received);
                }
                String raw = queue.poll(remaining, TimeUnit.NANOSECONDS);
                if (raw == null) {
                    throw new AssertionError("等待 WebSocket 事件超时：" + type + "，已收到：" + received);
                }
                received.add(raw);
                if (type.equals(JsonPath.read(raw, "$.type"))) {
                    return raw;
                }
            }
        }
    }
}
