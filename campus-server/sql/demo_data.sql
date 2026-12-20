-- ============================================================
-- 校园圈 · 答辩演示数据（MySQL 8）
-- 用法：mysql --default-character-set=utf8mb4 -uroot campus_community < 演示数据.sql
--   或运行同目录的 导入演示数据.ps1 / 导入演示数据.bat
--
-- 效果（可重复执行，每次会先清理旧的「答辩演示」数据再重新插入）：
--   1) 进行中活动「答辩演示·社团开放日」（学生 20240101 已报名，签到码 1234，10 积分）
--      -> 现场演示：我的报名 -> 去签到 -> 输入 1234 -> 评价
--   2) 报名中活动「答辩演示·志愿服务报名」（学生未报名）
--      -> 现场演示：活动 Tab -> 该活动 -> 立即报名
--   3) 一条待审核动态（学生 20240101 发布）
--      -> 现场演示：管理员 -> 内容审核 -> 通过 -> 学生收到系统通知
--   4) 一条「报名成功」系统通知（学生端消息中心可见）
-- ============================================================

SET NAMES utf8mb4;
SET @now := NOW();

-- ---------- 0. 清理旧的演示数据（可重复执行） ----------
DELETE FROM enrollments
 WHERE activity_id IN (SELECT id FROM activities WHERE title LIKE '答辩演示·%');
DELETE FROM evaluations
 WHERE activity_id IN (SELECT id FROM activities WHERE title LIKE '答辩演示·%');
DELETE FROM notifications
 WHERE ref_type = 'activity' AND ref_id IN (SELECT id FROM activities WHERE title LIKE '答辩演示·%');
DELETE FROM notifications
 WHERE ref_type = 'post' AND ref_id IN (SELECT id FROM posts WHERE content LIKE '答辩演示%');
DELETE FROM comments
 WHERE post_id IN (SELECT id FROM posts WHERE content LIKE '答辩演示%');
DELETE FROM likes
 WHERE target_type = 'post' AND target_id IN (SELECT id FROM posts WHERE content LIKE '答辩演示%');
DELETE FROM favorites
 WHERE target_type = 'post' AND target_id IN (SELECT id FROM posts WHERE content LIKE '答辩演示%');
DELETE FROM likes
 WHERE target_type = 'activity' AND target_id IN (SELECT id FROM activities WHERE title LIKE '答辩演示·%');
DELETE FROM posts WHERE content LIKE '答辩演示%';
DELETE FROM activities WHERE title LIKE '答辩演示·%';

-- ---------- 1. 进行中活动：社团开放日（答辩演示签到 + 评价） ----------
INSERT INTO activities
  (category, content, cover, create_time, creator_id, end_time, guide_name, intro, level,
   location, max_participants, need_signin, organizer, points, publisher,
   signin_code, signup_deadline, start_time, status, title, view_count)
VALUES
  ('社团风采',
   '社团开放日现场展示学术科技、文艺体育、志愿公益等社团，可现场体验并报名加入。\n签到后获得 10 积分，活动结束后欢迎留下评价。',
   '/uploads/cover-07.jpg', @now, 2, @now + INTERVAL 7 DAY, '陈思远',
   '总有一个社团适合你，欢迎现场体验',
   'school', '大学生活动中心 报告厅', 50, 1, '社团联合会', 10, '校团委',
   '1234', @now + INTERVAL 6 DAY, @now - INTERVAL 10 MINUTE, 'published',
   '答辩演示·社团开放日', 0);
SET @aidA := LAST_INSERT_ID();

-- ---------- 2. 报名中活动：志愿服务报名（答辩演示报名） ----------
INSERT INTO activities
  (category, content, cover, create_time, creator_id, end_time, guide_name, intro, level,
   location, max_participants, need_signin, organizer, points, publisher,
   signin_code, signup_deadline, start_time, status, title, view_count)
VALUES
  ('志愿服务',
   '协助图书馆整理书架、引导读者，服务时长计入志愿时长。\n报名后可在活动详情页查看报名状态。',
   '/uploads/cover-01.jpg', @now, 2, @now + INTERVAL 2 DAY + INTERVAL 2 HOUR, '陈思远',
   '一起做有温度的事，欢迎报名',
   'school', '图书馆一楼大厅', 30, 1, '青年志愿者协会', 15, '校团委',
   '5678', @now + INTERVAL 3 DAY, @now + INTERVAL 2 DAY, 'published',
   '答辩演示·志愿服务报名', 0);
SET @aidB := LAST_INSERT_ID();

-- ---------- 3. 学生报名「进行中活动」（用于现场签到演示） ----------
INSERT INTO enrollments (activity_id, create_time, remark, signin_time, status, user_id)
VALUES (@aidA, @now, '答辩演示：学生已报名，现场演示签到', NULL, 'enrolled', 3);

-- 学生点赞「答辩演示·社团开放日」（演示活动点赞与卡片/详情点赞数）
INSERT INTO likes (create_time, target_id, target_type, user_id)
VALUES (@now, @aidA, 'activity', 3);

-- 报名成功通知（学生端消息中心可看到，用于演示未读/通知跳转）
INSERT INTO notifications (content, create_time, is_read, ref_id, ref_type, title, type, user_id)
VALUES (CONCAT('你已成功报名「答辩演示·社团开放日」，活动时间：',
               DATE_FORMAT(@now - INTERVAL 10 MINUTE, '%Y-%m-%d %H:%i'),
               '，地点：大学生活动中心 报告厅，请准时参加。'),
        @now, 0, @aidA, 'activity', '报名成功', 'activity', 3);

-- ---------- 4. 待审核动态（管理员审核闭环演示） ----------
INSERT INTO posts
  (comment_count, content, create_time, favorite_count, images, like_count,
   status, topic, type, user_id, view_count)
VALUES
  (0, '答辩演示：今天参加了社团开放日，现场氛围很好，认识了很多新同学！#校园日常',
   @now, 0, NULL, 0, 'pending', '校园日常', 'normal', 3, 0);

-- ---------- 5. 结果确认 ----------
SELECT id, title, start_time, end_time, signin_code, need_signin, points
  FROM activities WHERE id IN (@aidA, @aidB);
SELECT id, activity_id, user_id, status FROM enrollments WHERE activity_id = @aidA;
SELECT id, title, type, is_read FROM notifications WHERE ref_id = @aidA AND ref_type = 'activity';
SELECT id, LEFT(content, 40) AS content, status FROM posts WHERE content LIKE '答辩演示%';

-- v1.9.0 多对多关联（按分类名/话题名补齐演示数据的关联表记录）
INSERT IGNORE INTO post_topics (post_id, topic_id)
  SELECT p.id, t.id FROM posts p JOIN topics t ON t.name = p.topic
  WHERE p.content LIKE '答辩演示%';
INSERT IGNORE INTO activity_category_rel (activity_id, category_id)
  SELECT a.id, c.id FROM activities a JOIN activity_categories c ON c.name = a.category
  WHERE a.title LIKE '答辩演示·%';
