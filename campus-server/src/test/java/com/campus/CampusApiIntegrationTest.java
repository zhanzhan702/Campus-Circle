package com.campus;

import com.campus.entity.Activity;
import com.campus.entity.ActivityCategory;
import com.campus.entity.Topic;
import com.campus.entity.User;
import com.campus.repository.ActivityCategoryRepository;
import com.campus.repository.ActivityRepository;
import com.campus.repository.TopicRepository;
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
import java.util.List;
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
    private ActivityRepository activityRepository;

    @Autowired
    private TopicRepository topicRepository;

    @Autowired
    private ActivityCategoryRepository activityCategoryRepository;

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

        // 未到活动开始时间，不能签到（签到窗口 = 活动开始 ~ 结束）
        mockMvc.perform(post("/api/activities/" + activityId + "/checkin")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"8888\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("签到尚未开始，请在活动开始后签到"));

        // 把活动时间调整到「进行中」，用于测试签到码校验与签到
        Activity live = activityRepository.findById(activityId).orElseThrow();
        live.setStartTime(LocalDateTime.now().minusMinutes(30));
        live.setEndTime(LocalDateTime.now().plusHours(2));
        activityRepository.save(live);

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
                .andExpect(jsonPath("$.enrollment.status").value("checked_in"))
                .andExpect(jsonPath("$.evaluated").value(false));

        // 活动尚未结束：不能评价
        mockMvc.perform(post("/api/activities/" + activityId + "/evaluate")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"score\":5,\"content\":\"活动很有意义\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("活动尚未结束，暂不能评价"));

        // 活动结束后才能评价
        Activity ended = activityRepository.findById(activityId).orElseThrow();
        ended.setEndTime(LocalDateTime.now().minusMinutes(1));
        activityRepository.save(ended);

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
                .andExpect(jsonPath("$.averageScore").value(5.0))
                .andExpect(jsonPath("$.evaluated").value(true));
    }

    @Test
    void cancelDeadlineCheckinWindowSigninTypeAndMyActivities() throws Exception {
        String teacherToken = login("teacher", "123456");
        String studentToken = login("20240101", "123456");
        String title = "集成测试我的活动-" + System.currentTimeMillis();
        LocalDateTime start = LocalDateTime.now().plusDays(2).withHour(9).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime end = start.plusHours(3);
        LocalDateTime deadline = LocalDateTime.now().plusDays(1);
        String createJson = String.format("{\"title\":\"%s\",\"cover\":\"/uploads/cover-01.jpg\","
                        + "\"intro\":\"我的活动测试\",\"content\":\"我的活动测试\",\"category\":\"志愿服务\","
                        + "\"location\":\"测试地点\",\"startTime\":\"%s\",\"endTime\":\"%s\","
                        + "\"signupDeadline\":\"%s\",\"maxParticipants\":10,\"points\":5,"
                        + "\"needSignin\":true,\"signinCode\":\"4321\",\"signinType\":\"qr\"}",
                title, TIME.format(start), TIME.format(end), TIME.format(deadline));
        MvcResult created = mockMvc.perform(post("/api/activities")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.signinType").value("qr"))
                .andReturn();
        long activityId = ((Number) JsonPath.read(body(created), "$.id")).longValue();

        // 学生报名（签到方式=二维码，仍用同一签到码校验）
        mockMvc.perform(post("/api/activities/" + activityId + "/enroll")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"remark\":\"我的活动测试报名\"}"))
                .andExpect(status().isOk());

        // 「我的活动」：学生看到参与者视角，不返回签到码
        MvcResult studentMine = mockMvc.perform(get("/api/my/activities")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk()).andReturn();
        List<Map<String, Object>> studentItems = JsonPath.read(body(studentMine), "$[?(@.activityId == " + activityId + ")]");
        assertThat(studentItems).hasSize(1);
        Map<String, Object> studentItem = studentItems.get(0);
        assertThat(studentItem.get("role")).isEqualTo("participant");
        assertThat(studentItem.get("phase")).isEqualTo("pending");
        assertThat(studentItem.get("signinType")).isEqualTo("qr");
        assertThat(studentItem.get("evaluated")).isEqualTo(false);
        assertThat(studentItem).doesNotContainKey("signinCode");
        assertThat(studentItem.get("creatorName")).isEqualTo("陈思远");

        // 「我的活动」：教师作为负责人，带签到码
        MvcResult teacherMine = mockMvc.perform(get("/api/my/activities")
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk()).andReturn();
        List<Map<String, Object>> teacherItems = JsonPath.read(body(teacherMine), "$[?(@.activityId == " + activityId + ")]");
        assertThat(teacherItems).hasSize(1);
        assertThat(teacherItems.get(0).get("role")).isEqualTo("owner");
        assertThat(teacherItems.get(0).get("signinCode")).isEqualTo("4321");

        // 报名截止前可以取消报名
        mockMvc.perform(delete("/api/activities/" + activityId + "/enroll")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("cancelled"));

        // 可重新报名；把报名截止时间调到过去后不允许取消
        mockMvc.perform(post("/api/activities/" + activityId + "/enroll")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"remark\":\"重新报名\"}"))
                .andExpect(status().isOk());
        Activity act = activityRepository.findById(activityId).orElseThrow();
        act.setSignupDeadline(LocalDateTime.now().minusMinutes(1));
        activityRepository.save(act);
        mockMvc.perform(delete("/api/activities/" + activityId + "/enroll")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("报名已截止，无法取消报名"));

        // 开始时间未到：不能签到；活动进行中：用二维码对应的签到码可签到
        mockMvc.perform(post("/api/activities/" + activityId + "/checkin")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"4321\"}"))
                .andExpect(status().isBadRequest());
        Activity live = activityRepository.findById(activityId).orElseThrow();
        live.setStartTime(LocalDateTime.now().minusMinutes(5));
        live.setEndTime(LocalDateTime.now().plusHours(1));
        activityRepository.save(live);
        mockMvc.perform(post("/api/activities/" + activityId + "/checkin")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"4321\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("checked_in"));

        // 我的活动：已经变为进行中 + 已签到 + 未评价
        MvcResult studentMine2 = mockMvc.perform(get("/api/my/activities")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk()).andReturn();
        List<Map<String, Object>> studentItems2 = JsonPath.read(body(studentMine2), "$[?(@.activityId == " + activityId + ")]");
        assertThat(studentItems2).hasSize(1);
        assertThat(studentItems2.get(0).get("phase")).isEqualTo("ongoing");
        assertThat(studentItems2.get(0).get("enrollStatus")).isEqualTo("checked_in");
    }

    @Test
    void makeupApplicationRejectApproveAndReviewRules() throws Exception {
        String teacherToken = login("teacher", "123456");
        String studentToken = login("20240101", "123456");

        // ---------- 场景 1：申请 → 负责人驳回 → 显示未参与且不能再申请 ----------
        String title1 = "集成测试补签驳回-" + System.currentTimeMillis();
        LocalDateTime start1 = LocalDateTime.now().plusDays(2).withHour(9).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime end1 = start1.plusHours(2);
        LocalDateTime deadline1 = LocalDateTime.now().plusDays(1);
        String createJson1 = String.format("{\"title\":\"%s\",\"cover\":\"/uploads/cover-01.jpg\","
                        + "\"intro\":\"补签测试\",\"content\":\"补签测试\",\"category\":\"志愿服务\","
                        + "\"location\":\"补签测试地点\",\"startTime\":\"%s\",\"endTime\":\"%s\","
                        + "\"signupDeadline\":\"%s\",\"maxParticipants\":10,\"points\":9,"
                        + "\"needSignin\":true,\"signinCode\":\"7788\"}",
                title1, TIME.format(start1), TIME.format(end1), TIME.format(deadline1));
        MvcResult created1 = mockMvc.perform(post("/api/activities")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson1))
                .andExpect(status().isOk())
                .andReturn();
        long activity1 = ((Number) JsonPath.read(body(created1), "$.id")).longValue();
        mockMvc.perform(post("/api/activities/" + activity1 + "/enroll")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"remark\":\"补签测试报名\"}"))
                .andExpect(status().isOk());

        // 活动未结束，暂不能申请补签
        mockMvc.perform(post("/api/activities/" + activity1 + "/makeup")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"现场人多没签上\",\"image\":\"/uploads/makeup-proof.png\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("活动尚未结束，暂不能申请补签"));

        Activity act1 = activityRepository.findById(activity1).orElseThrow();
        act1.setStartTime(LocalDateTime.now().minusHours(3));
        act1.setEndTime(LocalDateTime.now().minusHours(1));
        act1.setSignupDeadline(LocalDateTime.now().minusHours(4));
        activityRepository.save(act1);

        // 活动已结束未签到 → 我的活动出现「待补签」状态（makeupStatus=null）
        MvcResult beforeApply = mockMvc.perform(get("/api/my/activities")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk()).andReturn();
        List<Map<String, Object>> beforeItems = JsonPath.read(body(beforeApply), "$[?(@.activityId == " + activity1 + ")]");
        assertThat(beforeItems).hasSize(1);
        assertThat(beforeItems.get(0).get("phase")).isEqualTo("finished");
        assertThat(beforeItems.get(0).get("enrollStatus")).isEqualTo("enrolled");
        assertThat(beforeItems.get(0).get("makeupStatus")).isNull();

        // 理由、图片必填
        mockMvc.perform(post("/api/activities/" + activity1 + "/makeup")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\" \",\"image\":\"/uploads/makeup-proof.png\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("请填写补签理由"));
        mockMvc.perform(post("/api/activities/" + activity1 + "/makeup")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"现场人多没签上\",\"image\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("请上传到场图片"));

        // 正常提交 → pending
        mockMvc.perform(post("/api/activities/" + activity1 + "/makeup")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"现场人多没签上\",\"image\":\"/uploads/makeup-proof.png\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.makeupStatus").value("pending"))
                .andExpect(jsonPath("$.enrollment.makeupStatus").value("pending"))
                .andExpect(jsonPath("$.enrollment.makeupReason").value("现场人多没签上"))
                .andExpect(jsonPath("$.enrollment.makeupImage").value("/uploads/makeup-proof.png"));
        // 重复申请被拒
        mockMvc.perform(post("/api/activities/" + activity1 + "/makeup")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"再次申请\",\"image\":\"/uploads/makeup-proof.png\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("补签申请已提交，请等待负责人审核"));

        // 学生视角：我的活动 / 活动详情都带 makeupStatus=pending
        MvcResult pendingMine = mockMvc.perform(get("/api/my/activities")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk()).andReturn();
        List<Map<String, Object>> pendingItems = JsonPath.read(body(pendingMine), "$[?(@.activityId == " + activity1 + ")]");
        assertThat(pendingItems).hasSize(1);
        assertThat(pendingItems.get(0).get("makeupStatus")).isEqualTo("pending");
        mockMvc.perform(get("/api/activities/" + activity1)
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enrollment.makeupStatus").value("pending"));

        // 负责人可看到申请（含理由/图片/学生）；学生不能看审核列表
        MvcResult reqResult = mockMvc.perform(get("/api/activities/" + activity1 + "/makeup-requests")
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk()).andReturn();
        List<Map<String, Object>> reqs = JsonPath.read(body(reqResult), "$");
        assertThat(reqs).hasSize(1);
        assertThat(reqs.get(0).get("makeupStatus")).isEqualTo("pending");
        assertThat(reqs.get(0).get("reason")).isEqualTo("现场人多没签上");
        assertThat(reqs.get(0).get("image")).isEqualTo("/uploads/makeup-proof.png");
        Map<?, ?> reqUser = (Map<?, ?>) reqs.get(0).get("user");
        assertThat(reqUser.get("name")).isEqualTo("林晓雨");
        long enrollmentId1 = ((Number) reqs.get(0).get("enrollmentId")).longValue();
        mockMvc.perform(get("/api/activities/" + activity1 + "/makeup-requests")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().is4xxClientError());

        // 审核操作非法 → 400
        mockMvc.perform(post("/api/activities/" + activity1 + "/makeup-requests/" + enrollmentId1 + "/review")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"whatever\"}"))
                .andExpect(status().isBadRequest());

        // 驳回 → rejected；我的活动 makeupStatus=rejected，enrollStatus 保持 enrolled
        mockMvc.perform(post("/api/activities/" + activity1 + "/makeup-requests/" + enrollmentId1 + "/review")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"reject\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.makeupStatus").value("rejected"))
                .andExpect(jsonPath("$.enrollment.status").value("enrolled"));
        MvcResult rejectedMine = mockMvc.perform(get("/api/my/activities")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk()).andReturn();
        List<Map<String, Object>> rejectedItems = JsonPath.read(body(rejectedMine), "$[?(@.activityId == " + activity1 + ")]");
        assertThat(rejectedItems).hasSize(1);
        assertThat(rejectedItems.get(0).get("makeupStatus")).isEqualTo("rejected");
        assertThat(rejectedItems.get(0).get("enrollStatus")).isEqualTo("enrolled");
        // 未通过后不可重新申请
        mockMvc.perform(post("/api/activities/" + activity1 + "/makeup")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"想再试一次\",\"image\":\"/uploads/makeup-proof.png\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("补签申请未通过，不能重复申请"));

        // ---------- 场景 2：申请 → 负责人通过 → 已补签 → 可评价，并计入签到统计 ----------
        String title2 = "集成测试补签通过-" + System.currentTimeMillis();
        String createJson2 = String.format("{\"title\":\"%s\",\"cover\":\"/uploads/cover-01.jpg\","
                        + "\"intro\":\"补签测试2\",\"content\":\"补签测试2\",\"category\":\"志愿服务\","
                        + "\"location\":\"补签测试地点\",\"startTime\":\"%s\",\"endTime\":\"%s\","
                        + "\"signupDeadline\":\"%s\",\"maxParticipants\":10,\"points\":9,"
                        + "\"needSignin\":true,\"signinCode\":\"7799\"}",
                title2, TIME.format(start1.plusDays(1)), TIME.format(end1.plusDays(1)), TIME.format(deadline1));
        MvcResult created2 = mockMvc.perform(post("/api/activities")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson2))
                .andExpect(status().isOk())
                .andReturn();
        long activity2 = ((Number) JsonPath.read(body(created2), "$.id")).longValue();
        mockMvc.perform(post("/api/activities/" + activity2 + "/enroll")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"remark\":\"补签通过测试报名\"}"))
                .andExpect(status().isOk());
        Activity act2 = activityRepository.findById(activity2).orElseThrow();
        act2.setStartTime(LocalDateTime.now().minusHours(3));
        act2.setEndTime(LocalDateTime.now().minusHours(1));
        act2.setSignupDeadline(LocalDateTime.now().minusHours(4));
        activityRepository.save(act2);
        mockMvc.perform(post("/api/activities/" + activity2 + "/makeup")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"现场网络不好没签到\",\"image\":\"/uploads/makeup-proof.png\"}"))
                .andExpect(status().isOk());
        MvcResult reqResult2 = mockMvc.perform(get("/api/activities/" + activity2 + "/makeup-requests")
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk()).andReturn();
        List<Map<String, Object>> reqs2 = JsonPath.read(body(reqResult2), "$");
        assertThat(reqs2).hasSize(1);
        long enrollmentId2 = ((Number) reqs2.get(0).get("enrollmentId")).longValue();
        mockMvc.perform(post("/api/activities/" + activity2 + "/makeup-requests/" + enrollmentId2 + "/review")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"approve\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.makeupStatus").value("approved"))
                .andExpect(jsonPath("$.enrollment.status").value("checked_in"))
                .andExpect(jsonPath("$.enrollment.makeupStatus").value("approved"));
        // 已补签：我的活动显示 makeupStatus=approved + checked_in
        MvcResult approvedMine = mockMvc.perform(get("/api/my/activities")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk()).andReturn();
        List<Map<String, Object>> approvedItems = JsonPath.read(body(approvedMine), "$[?(@.activityId == " + activity2 + ")]");
        assertThat(approvedItems).hasSize(1);
        assertThat(approvedItems.get(0).get("makeupStatus")).isEqualTo("approved");
        assertThat(approvedItems.get(0).get("enrollStatus")).isEqualTo("checked_in");
        assertThat(approvedItems.get(0).get("evaluated")).isEqualTo(false);
        // 重复审核被拒
        mockMvc.perform(post("/api/activities/" + activity2 + "/makeup-requests/" + enrollmentId2 + "/review")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"reject\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("该补签申请已处理，请勿重复操作"));
        // 通过后可计入签到统计
        mockMvc.perform(get("/api/activities/" + activity2 + "/statistics")
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.signupCount").value(1))
                .andExpect(jsonPath("$.checkedInCount").value(1))
                .andExpect(jsonPath("$.rate").value(100));
        // 通过后活动已结束：可以评价
        mockMvc.perform(post("/api/activities/" + activity2 + "/evaluate")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"score\":4,\"content\":\"补签通过后可以评价\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(4));
        mockMvc.perform(get("/api/activities/" + activity2)
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enrollment.makeupStatus").value("approved"))
                .andExpect(jsonPath("$.evaluated").value(true));
    }

    @Test
    void activityRecommendationNotificationSkipsTeacherAndAdmin() throws Exception {
        String adminToken = login("admin", "123456");
        String teacherToken = login("teacher", "123456");
        String studentToken = login("20240101", "123456");

        // 指定教师角色发送「活动推荐」：不创建、不推送，返回 count=0
        mockMvc.perform(post("/api/admin/notifications")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"活动推荐\",\"content\":\"教师不应收到活动推荐\",\"target\":\"role\",\"role\":\"teacher\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(0));
        // 指定管理员角色发送「活动推荐」：同样被过滤
        mockMvc.perform(post("/api/admin/notifications")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"活动推荐\",\"content\":\"管理员不应收到活动推荐\",\"target\":\"role\",\"role\":\"admin\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(0));

        // 广播给全体：学生照常收到，教师 / 管理员被跳过
        String recTitle = "活动推荐-角色过滤-" + System.currentTimeMillis();
        MvcResult sent = mockMvc.perform(post("/api/admin/notifications")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"" + recTitle + "\",\"content\":\"只给学生看\",\"target\":\"all\"}"))
                .andExpect(status().isOk())
                .andReturn();
        int count = ((Number) JsonPath.read(body(sent), "$.count")).intValue();
        assertThat(count).isGreaterThanOrEqualTo(1);

        mockMvc.perform(get("/api/notifications").param("pageSize", "100")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(content -> assertThat(body(content)).contains(recTitle));
        mockMvc.perform(get("/api/notifications").param("pageSize", "100")
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(content -> assertThat(body(content)).doesNotContain(recTitle).doesNotContain("教师不应收到活动推荐"));
        mockMvc.perform(get("/api/notifications").param("pageSize", "100")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(content -> assertThat(body(content)).doesNotContain(recTitle).doesNotContain("管理员不应收到活动推荐"));
    }

    @Test
    void publicUserSearchFindsStudentsByKeyword() throws Exception {
        String studentToken = login("20240101", "123456");

        // 按姓名搜索（精确/前缀优先）
        MvcResult byName = mockMvc.perform(get("/api/users/search").param("keyword", "林晓雨").param("page", "1").param("pageSize", "20")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andReturn();
        List<Map<String, Object>> nameList = JsonPath.read(body(byName), "$.list");
        assertThat(nameList).isNotEmpty();
        assertThat(nameList.get(0).get("name")).isEqualTo("林晓雨");
        assertThat(body(byName)).doesNotContain("password");
        assertThat(((Number) JsonPath.read(body(byName), "$.total")).intValue()).isGreaterThanOrEqualTo(1);

        // 按学号搜索
        MvcResult byAccount = mockMvc.perform(get("/api/users/search").param("keyword", "20240101")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andReturn();
        List<Map<String, Object>> accountList = JsonPath.read(body(byAccount), "$.list");
        assertThat(accountList).anyMatch(u -> "林晓雨".equals(u.get("name")));

        // 按学院搜索
        MvcResult byCollege = mockMvc.perform(get("/api/users/search").param("keyword", "计算机")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andReturn();
        List<Map<String, Object>> collegeList = JsonPath.read(body(byCollege), "$.list");
        assertThat(collegeList).anyMatch(u -> "林晓雨".equals(u.get("name")));

        // 空关键词返回空列表（不返回全部用户）
        mockMvc.perform(get("/api/users/search").param("keyword", "")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0))
                .andExpect(jsonPath("$.list.length()").value(0));

        // 未登录不可访问
        mockMvc.perform(get("/api/users/search").param("keyword", "林晓雨"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void postTopicsAndActivityCategoriesAreManyToMany() throws Exception {
        String teacherToken = login("teacher", "123456");
        String stamp = String.valueOf(System.currentTimeMillis()).substring(6);
        String topicAName = "多对多话题A-" + stamp;
        String topicBName = "多对多话题B-" + stamp;
        Topic topicA = new Topic();
        topicA.setName(topicAName);
        topicRepository.save(topicA);
        Topic topicB = new Topic();
        topicB.setName(topicBName);
        topicRepository.save(topicB);

        // 教师发布（直接 approved）时带两个 topicIds → 关联表写入两条，旧 topic 字段取首话题
        String postContent = "多对多动态-" + stamp;
        mockMvc.perform(post("/api/posts")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"" + postContent + "\",\"type\":\"normal\",\"topicIds\":[" + topicA.getId() + "," + topicB.getId() + "]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.topics.length()").value(2))
                .andExpect(jsonPath("$.topics[0].name").value(topicAName))
                .andExpect(jsonPath("$.topics[1].name").value(topicBName))
                .andExpect(jsonPath("$.topic").value(topicAName));

        // 按任一个关联话题筛选都能找到
        mockMvc.perform(get("/api/posts").param("topic", topicBName).param("pageSize", "100")
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(content -> assertThat(body(content)).contains(postContent));
        mockMvc.perform(get("/api/posts").param("topic", topicAName).param("pageSize", "100")
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(content -> assertThat(body(content)).contains(postContent));

        // /api/topics 带话题 id，并统计每个关联话题下 approved 动态数（两条话题都应 >=1）
        MvcResult topicsRes = mockMvc.perform(get("/api/topics")
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk()).andReturn();
        List<Map<String, Object>> topicRows = JsonPath.read(body(topicsRes), "$");
        Map<String, Object> rowA = topicRows.stream().filter(t -> topicAName.equals(t.get("name"))).findFirst().orElse(null);
        Map<String, Object> rowB = topicRows.stream().filter(t -> topicBName.equals(t.get("name"))).findFirst().orElse(null);
        assertThat(rowA).isNotNull();
        assertThat(rowB).isNotNull();
        assertThat(((Number) rowA.get("id")).longValue()).isEqualTo(topicA.getId());
        assertThat(((Number) rowB.get("postCount")).intValue()).isGreaterThanOrEqualTo(1);
        assertThat(((Number) rowA.get("postCount")).intValue()).isGreaterThanOrEqualTo(1);

        // 活动分类多对多：分类字典 + 双分类发布 + 任一分类筛选 + 分类字典接口
        String catAName = "多对多分类A-" + stamp;
        String catBName = "多对多分类B-" + stamp;
        ActivityCategory catA = new ActivityCategory();
        catA.setName(catAName);
        activityCategoryRepository.save(catA);
        ActivityCategory catB = new ActivityCategory();
        catB.setName(catBName);
        activityCategoryRepository.save(catB);
        String title = "多对多活动-" + stamp;
        LocalDateTime start = LocalDateTime.now().plusDays(3).withHour(9).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime end = start.plusHours(2);
        LocalDateTime deadline = LocalDateTime.now().plusDays(2);
        String createJson = String.format("{\"title\":\"%s\",\"cover\":\"/uploads/cover-01.jpg\","
                        + "\"intro\":\"多分类测试\",\"content\":\"多分类测试\",\"location\":\"测试地点\","
                        + "\"startTime\":\"%s\",\"endTime\":\"%s\",\"signupDeadline\":\"%s\","
                        + "\"maxParticipants\":10,\"points\":5,\"needSignin\":false,\"categoryIds\":[%d,%d]}",
                title, TIME.format(start), TIME.format(end), TIME.format(deadline), catA.getId(), catB.getId());
        MvcResult actRes = mockMvc.perform(post("/api/activities")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categories.length()").value(2))
                .andExpect(jsonPath("$.categories[0].name").value(catAName))
                .andExpect(jsonPath("$.categories[1].name").value(catBName))
                .andExpect(jsonPath("$.category").value(catAName))
                .andReturn();
        long activityId = ((Number) JsonPath.read(body(actRes), "$.id")).longValue();
        mockMvc.perform(get("/api/activities").param("category", catBName).param("pageSize", "100")
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(content -> assertThat(body(content)).contains(title));
        mockMvc.perform(get("/api/activities").param("category", catAName).param("pageSize", "100")
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(content -> assertThat(body(content)).contains(title));
        mockMvc.perform(get("/api/activity-categories")
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(content -> assertThat(body(content)).contains(catAName).contains(catBName));
        mockMvc.perform(get("/api/activities/" + activityId)
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categories.length()").value(2));
        // 删除活动时关联表行级联清理（若外键阻塞/孤立，后续删除会失败）
        mockMvc.perform(delete("/api/activities/" + activityId)
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk());
    }

    @Test
    void overviewExposesRealUnreadCounts() throws Exception {
        String token = login("20240101", "123456");
        MvcResult overview = mockMvc.perform(get("/api/my/overview")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadMessages").isNumber())
                .andExpect(jsonPath("$.unreadNotifications").isNumber())
                .andReturn();
        int unreadMessages = ((Number) JsonPath.read(body(overview), "$.unreadMessages")).intValue();
        int unreadNotifications = ((Number) JsonPath.read(body(overview), "$.unreadNotifications")).intValue();
        int totalNotifications = ((Number) JsonPath.read(body(overview), "$.notifications")).intValue();
        MvcResult messageUnread = mockMvc.perform(get("/api/messages/unread-count")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn();
        MvcResult notificationUnread = mockMvc.perform(get("/api/notifications/unread-count")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn();
        assertThat(unreadMessages).isEqualTo(((Number) JsonPath.read(body(messageUnread), "$.count")).intValue());
        assertThat(unreadNotifications).isEqualTo(((Number) JsonPath.read(body(notificationUnread), "$.count")).intValue());
        assertThat(totalNotifications).isGreaterThanOrEqualTo(unreadNotifications);
    }

    @Test
    void userBlockPreventsMessagingAndHidesBlockedAuthorsPosts() throws Exception {
        String studentToken = login("20240101", "123456");
        String teacherToken = login("teacher", "123456");
        Long studentId = userRepository.findByAccount("20240101").orElseThrow().getId();
        Long teacherId = userRepository.findByAccount("teacher").orElseThrow().getId();
        String content = "黑名单测试动态-" + System.currentTimeMillis();

        // 教师发布一条 approved 动态：未拉黑前学生可见
        MvcResult created = mockMvc.perform(post("/api/posts")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"" + content + "\",\"type\":\"normal\"}"))
                .andExpect(status().isOk()).andReturn();
        long postId = ((Number) JsonPath.read(body(created), "$.id")).longValue();
        mockMvc.perform(get("/api/posts/" + postId).header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk());
        // 先建立会话，用于验证拉黑后既有会话也不能发送
        MvcResult convRes = mockMvc.perform(post("/api/messages/conversations/with/" + studentId)
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk()).andReturn();
        long convId = ((Number) JsonPath.read(body(convRes), "$.id")).longValue();

        // 学生把教师加入黑名单
        mockMvc.perform(post("/api/blocks/" + teacherId)
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.blocked").value(true));
        // 黑名单列表
        MvcResult blocks = mockMvc.perform(get("/api/blocks")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk()).andReturn();
        List<Map<String, Object>> blockList = JsonPath.read(body(blocks), "$");
        assertThat(blockList).hasSize(1);
        assertThat(blockList.get(0).get("id")).isEqualTo(teacherId.intValue());
        // 公开资料带 blocked / blockedBy 标记
        mockMvc.perform(get("/api/users/" + teacherId).header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.blocked").value(true))
                .andExpect(jsonPath("$.blockedBy").value(false));
        mockMvc.perform(get("/api/users/" + studentId).header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.blocked").value(false))
                .andExpect(jsonPath("$.blockedBy").value(true));

        // 不能拉黑自己
        mockMvc.perform(post("/api/blocks/" + studentId).header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("不能将自己加入黑名单"));

        // 拉黑后学生看不到教师动态（列表/搜索、详情、首页热帖都不出现）
        mockMvc.perform(get("/api/posts").param("keyword", content).param("pageSize", "100")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(contentResult -> assertThat(body(contentResult)).doesNotContain(content).contains("\"total\":0"));
        mockMvc.perform(get("/api/posts/" + postId).header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/home").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(contentResult -> assertThat(body(contentResult)).doesNotContain(content));
        // 教师本人仍然能看到自己的动态（黑名单是单向的）
        mockMvc.perform(get("/api/posts/" + postId).header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk());

        // 被拉黑的教师不能向学生发起私信（新建/打开会话），既有会话也不能发送
        mockMvc.perform(post("/api/messages/conversations/with/" + studentId)
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("对方已将你加入黑名单，无法发起私信"));
        mockMvc.perform(post("/api/messages/conversations/" + convId + "/messages")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"拉黑期间不应发送成功\",\"type\":\"text\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("对方已将你加入黑名单，无法发送消息"));

        // 移除黑名单：教师动态重新对学生可见，私信恢复
        mockMvc.perform(delete("/api/blocks/" + teacherId).header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.blocked").value(false));
        mockMvc.perform(get("/api/blocks").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(get("/api/posts/" + postId).header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/messages/conversations/" + convId + "/messages")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"黑名单解除后可以发送\",\"type\":\"text\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/users/" + teacherId).header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.blocked").value(false));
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
