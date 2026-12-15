package com.campus;

import com.campus.entity.User;
import com.campus.repository.PostLikeRepository;
import com.campus.repository.UserRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 接口级集成测试（H2 内存库 + MockMvc，种子数据关闭）。
 *
 * <p>覆盖：登录 / 鉴权 / 学生发动态待审核 → 管理员审核 → 广场可见 / 活动报名-签到-评价闭环。</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
class CampusApiIntegrationTest {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PostLikeRepository postLikeRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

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

    // ------------------------------------------------------------------ 鉴权

    @Test
    void shouldLoginAndRejectWrongPassword() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"account\":\"20240101\",\"password\":\"123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.account").value("20240101"))
                .andExpect(jsonPath("$.user.role").value("student"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"account\":\"20240101\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    void shouldRejectRequestWithoutToken() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));

        String token = login("20240101", "123456");
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.account").value("20240101"))
                .andExpect(jsonPath("$.name").value("林晓雨"));
    }

    @Test
    void shouldRegisterNewStudent() throws Exception {
        String account = "20249999";
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"account\":\"" + account + "\",\"name\":\"测试同学\",\"password\":\"123456\""
                                + ",\"role\":\"student\",\"college\":\"外国语学院\",\"className\":\"英语2401\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.name").value("测试同学"));
        assertThat(login(account, "123456")).isNotBlank();
    }

    // ------------------------------------------------------------------ 动态审核闭环

    @Test
    void studentPostShouldBePendingUntilAdminApproves() throws Exception {
        String studentToken = login("20240101", "123456");
        String content = "集成测试动态-" + System.currentTimeMillis();

        MvcResult created = mockMvc.perform(post("/api/posts")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"" + content + "\",\"images\":[\"/uploads/post-01.jpg\"]"
                                + ",\"topic\":\"校园日常\",\"type\":\"normal\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("pending"))
                .andExpect(jsonPath("$.isMine").value(true))
                .andReturn();
        long postId = ((Number) JsonPath.read(body(created), "$.id")).longValue();

        // 列表默认只返回 approved，新建 pending 不可见
        MvcResult beforeApprove = mockMvc.perform(get("/api/posts").param("pageSize", "100")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(body(beforeApprove)).doesNotContain(content);

        // 管理员待审核列表可以看到
        String adminToken = login("admin", "123456");
        MvcResult pending = mockMvc.perform(get("/api/admin/posts")
                        .param("status", "pending").param("pageSize", "100")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").isNumber())
                .andReturn();
        assertThat(body(pending)).contains(content);

        // 审核通过
        mockMvc.perform(post("/api/admin/posts/" + postId + "/review")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"approve\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("approved"));

        // 广场可见
        MvcResult list = mockMvc.perform(get("/api/posts").param("pageSize", "100")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk()).andReturn();
        assertThat(body(list)).contains(content);

        // 作者收到 type=admin 的通知
        mockMvc.perform(get("/api/notifications/unread-count")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").isNumber());

        // 普通学生不能审核
        mockMvc.perform(post("/api/admin/posts/" + postId + "/review")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"reject\"}"))
                .andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------------ 活动报名-签到-评价闭环

    @Test
    void activityEnrollCheckinEvaluateFlow() throws Exception {
        String teacherToken = login("teacher", "123456");
        LocalDateTime start = LocalDateTime.now().plusDays(2).withHour(9).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime end = start.plusHours(3);
        LocalDateTime deadline = LocalDateTime.now().plusDays(1).withHour(20).withMinute(0).withSecond(0).withNano(0);
        String createJson = String.format("{\"title\":\"集成测试活动\",\"cover\":\"/uploads/cover-01.jpg\","
                        + "\"intro\":\"测试简介\",\"content\":\"测试活动详情\",\"category\":\"志愿服务\","
                        + "\"location\":\"测试地点\",\"startTime\":\"%s\",\"endTime\":\"%s\","
                        + "\"signupDeadline\":\"%s\",\"maxParticipants\":10,\"points\":15,"
                        + "\"needSignin\":true,\"signinCode\":\"8888\"}",
                TIME.format(start), TIME.format(end), TIME.format(deadline));
        MvcResult created = mockMvc.perform(post("/api/activities")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("集成测试活动"))
                .andExpect(jsonPath("$.signupCount").value(0))
                .andReturn();
        long activityId = ((Number) JsonPath.read(body(created), "$.id")).longValue();

        String studentToken = login("20240101", "123456");

        // 报名成功
        mockMvc.perform(post("/api/activities/" + activityId + "/enroll")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"remark\":\"希望参加\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("enrolled"));

        // 重复报名报错
        mockMvc.perform(post("/api/activities/" + activityId + "/enroll")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"remark\":\"再来一次\"}"))
                .andExpect(status().isBadRequest());

        // 错误签到码报错
        mockMvc.perform(post("/api/activities/" + activityId + "/checkin")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"0000\"}"))
                .andExpect(status().isBadRequest());

        // 正确签到 + 积分到账
        mockMvc.perform(post("/api/activities/" + activityId + "/checkin")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"8888\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("checked_in"))
                .andExpect(jsonPath("$.points").value(15));

        mockMvc.perform(get("/api/activities/" + activityId)
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enrolled").value(true))
                .andExpect(jsonPath("$.enrollment.status").value("checked_in"));

        // 评价成功，重复评价报错
        mockMvc.perform(post("/api/activities/" + activityId + "/evaluate")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"score\":5,\"content\":\"活动很有意义\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(5));
        mockMvc.perform(post("/api/activities/" + activityId + "/evaluate")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"score\":4,\"content\":\"再评一次\"}"))
                .andExpect(status().isBadRequest());

        // 详情展示评价平均分
        mockMvc.perform(get("/api/activities/" + activityId)
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.averageScore").value(5.0));
    }

    // ------------------------------------------------------------------ 删除活动（报名未截止）

    @Test
    void teacherCanDeleteActivityBeforeSignupDeadlineAndCascadeIsCleaned() throws Exception {
        String teacherToken = login("teacher", "123456");
        String studentToken = login("20240101", "123456");
        String adminToken = login("admin", "123456");
        String title = "集成测试待删除活动-" + System.currentTimeMillis();
        LocalDateTime start = LocalDateTime.now().plusDays(3).withHour(9).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime end = start.plusHours(2);
        LocalDateTime deadline = LocalDateTime.now().plusDays(2);
        String createJson = String.format("{\"title\":\"%s\",\"cover\":\"/uploads/cover-01.jpg\","
                        + "\"intro\":\"删除测试\",\"content\":\"删除测试\",\"category\":\"志愿服务\","
                        + "\"location\":\"测试地点\",\"startTime\":\"%s\",\"endTime\":\"%s\","
                        + "\"signupDeadline\":\"%s\",\"maxParticipants\":10,\"points\":5,"
                        + "\"needSignin\":true,\"signinCode\":\"6666\"}",
                title, TIME.format(start), TIME.format(end), TIME.format(deadline));
        MvcResult created = mockMvc.perform(post("/api/activities")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson))
                .andExpect(status().isOk())
                .andReturn();
        long activityId = ((Number) JsonPath.read(body(created), "$.id")).longValue();

        // 学生报名 + 收藏
        mockMvc.perform(post("/api/activities/" + activityId + "/enroll")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"remark\":\"报名后将被取消\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/activities/" + activityId + "/favorite")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.favorited").value(true));
        mockMvc.perform(post("/api/activities/" + activityId + "/like")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.liked").value(true))
                .andExpect(jsonPath("$.likeCount").value(1));

        // 学生不能删除
        mockMvc.perform(delete("/api/activities/" + activityId)
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());

        // 教师删除成功（报名未截止）
        mockMvc.perform(delete("/api/activities/" + activityId)
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.notified").value(1));

        // 详情 404
        mockMvc.perform(get("/api/activities/" + activityId)
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isNotFound());

        // 我的报名、我的收藏不再包含该活动
        MvcResult enrollments = mockMvc.perform(get("/api/my/enrollments")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk()).andReturn();
        assertThat(body(enrollments)).doesNotContain(title);
        MvcResult favorites = mockMvc.perform(get("/api/my/favorites")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk()).andReturn();
        assertThat(body(favorites)).doesNotContain(title);

        // 活动点赞记录已随活动删除清理
        assertThat(postLikeRepository.countByTargetTypeAndTargetId("activity", activityId)).isZero();

        // 学生收到「活动已取消」通知
        MvcResult notifications = mockMvc.perform(get("/api/notifications")
                        .param("pageSize", "100")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk()).andReturn();
        assertThat(body(notifications)).contains("活动已取消").contains(title);

        // 管理员可以删除任意教师发布的活动（报名未截止）
        String title2 = title + "-管理员删除";
        MvcResult created2 = mockMvc.perform(post("/api/activities")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson.replace(title, title2)))
                .andExpect(status().isOk()).andReturn();
        long activityId2 = ((Number) JsonPath.read(body(created2), "$.id")).longValue();
        mockMvc.perform(delete("/api/activities/" + activityId2)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    @Test
    void deletingActivityAfterDeadlineShouldBeRejected() throws Exception {
        String teacherToken = login("teacher", "123456");
        String title = "集成测试已截止活动-" + System.currentTimeMillis();
        LocalDateTime start = LocalDateTime.now().plusDays(2).withHour(9).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime end = start.plusHours(2);
        LocalDateTime deadline = LocalDateTime.now().minusHours(1);
        String createJson = String.format("{\"title\":\"%s\",\"cover\":\"/uploads/cover-01.jpg\","
                        + "\"intro\":\"已截止\",\"content\":\"已截止\",\"category\":\"志愿服务\","
                        + "\"location\":\"测试地点\",\"startTime\":\"%s\",\"endTime\":\"%s\","
                        + "\"signupDeadline\":\"%s\",\"maxParticipants\":10,\"points\":5,"
                        + "\"needSignin\":false}",
                title, TIME.format(start), TIME.format(end), TIME.format(deadline));
        MvcResult created = mockMvc.perform(post("/api/activities")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson))
                .andExpect(status().isOk()).andReturn();
        long activityId = ((Number) JsonPath.read(body(created), "$.id")).longValue();

        mockMvc.perform(delete("/api/activities/" + activityId)
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("报名已截止，无法删除该活动"));

        // 删除不存在的活动返回 404
        mockMvc.perform(delete("/api/activities/99999999")
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isNotFound());
    }

    // ------------------------------------------------------------------ 活动点赞

    @Test
    void activityLikeToggleShouldUpdateCountAndLiked() throws Exception {
        String teacherToken = login("teacher", "123456");
        String studentToken = login("20240101", "123456");
        String title = "集成测试点赞活动-" + System.currentTimeMillis();
        LocalDateTime start = LocalDateTime.now().plusDays(2).withHour(9).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime end = start.plusHours(2);
        LocalDateTime deadline = LocalDateTime.now().plusDays(1);
        String createJson = String.format("{\"title\":\"%s\",\"cover\":\"/uploads/cover-01.jpg\","
                        + "\"intro\":\"点赞测试\",\"content\":\"点赞测试\",\"category\":\"志愿服务\","
                        + "\"location\":\"测试地点\",\"startTime\":\"%s\",\"endTime\":\"%s\","
                        + "\"signupDeadline\":\"%s\",\"maxParticipants\":10,\"points\":5,"
                        + "\"needSignin\":false}",
                title, TIME.format(start), TIME.format(end), TIME.format(deadline));
        MvcResult created = mockMvc.perform(post("/api/activities")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson))
                .andExpect(status().isOk())
                .andReturn();
        long activityId = ((Number) JsonPath.read(body(created), "$.id")).longValue();

        // 未登录不能点赞
        mockMvc.perform(post("/api/activities/" + activityId + "/like"))
                .andExpect(status().isUnauthorized());

        // 学生点赞
        mockMvc.perform(post("/api/activities/" + activityId + "/like")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.liked").value(true))
                .andExpect(jsonPath("$.likeCount").value(1));

        // 学生看详情：liked=true、likeCount=1
        mockMvc.perform(get("/api/activities/" + activityId)
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.liked").value(true))
                .andExpect(jsonPath("$.likeCount").value(1));

        // 教师看详情：自己的活动 liked=false、likeCount=1
        mockMvc.perform(get("/api/activities/" + activityId)
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.liked").value(false))
                .andExpect(jsonPath("$.likeCount").value(1));

        // 列表也返回 likeCount
        mockMvc.perform(get("/api/activities").param("keyword", title).param("pageSize", "10")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.list[0].likeCount").value(1));

        // 再次点击取消点赞
        mockMvc.perform(post("/api/activities/" + activityId + "/like")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.liked").value(false))
                .andExpect(jsonPath("$.likeCount").value(0));
        mockMvc.perform(get("/api/activities/" + activityId)
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.liked").value(false))
                .andExpect(jsonPath("$.likeCount").value(0));
    }

    // ------------------------------------------------------------------ 辅助

    private String login(String account, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"account\":\"" + account + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(body(result), "$.token");
    }

    private static String body(MvcResult result) throws Exception {
        return result.getResponse().getContentAsString(StandardCharsets.UTF_8);
    }
}
