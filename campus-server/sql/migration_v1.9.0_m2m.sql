-- 校园圈 v1.9.0：动态↔话题、活动↔活动分类 多对多迁移（旧库一次性执行；新库可直接导入 init.sql）
SET NAMES utf8mb4;
CREATE TABLE `topics` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(64) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_topics_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `post_topics` (
  `post_id` bigint NOT NULL,
  `topic_id` bigint NOT NULL,
  PRIMARY KEY (`post_id`,`topic_id`),
  KEY `idx_post_topics_topic` (`topic_id`),
  CONSTRAINT `fk_post_topics_post` FOREIGN KEY (`post_id`) REFERENCES `posts` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_post_topics_topic` FOREIGN KEY (`topic_id`) REFERENCES `topics` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `activity_categories` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(64) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_activity_categories_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `activity_category_rel` (
  `activity_id` bigint NOT NULL,
  `category_id` bigint NOT NULL,
  PRIMARY KEY (`activity_id`,`category_id`),
  KEY `idx_activity_category_category` (`category_id`),
  CONSTRAINT `fk_activity_category_activity` FOREIGN KEY (`activity_id`) REFERENCES `activities` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_activity_category_category` FOREIGN KEY (`category_id`) REFERENCES `activity_categories` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT IGNORE INTO `topics` (`name`) VALUES
 ('校园日常'),('学习打卡'),('社团招新'),('美食推荐'),('运动打卡'),('考研上岸'),('求职实习'),('校园活动'),('摄影日常'),('失物招领');
INSERT IGNORE INTO `topics` (`name`) SELECT DISTINCT `topic` FROM `posts` WHERE `topic` IS NOT NULL AND `topic` <> '';
INSERT IGNORE INTO `post_topics` (`post_id`,`topic_id`)
  SELECT `p`.`id`, `t`.`id` FROM `posts` `p` JOIN `topics` `t` ON `t`.`name` = `p`.`topic`
  WHERE `p`.`topic` IS NOT NULL AND `p`.`topic` <> '';
INSERT IGNORE INTO `activity_categories` (`name`) VALUES
 ('思想引领'),('志愿服务'),('文体活动'),('学术讲座'),('实践实习'),('社团风采'),('心理健康'),('劳动教育');
INSERT IGNORE INTO `activity_categories` (`name`) SELECT DISTINCT `category` FROM `activities` WHERE `category` IS NOT NULL AND `category` <> '';
INSERT IGNORE INTO `activity_category_rel` (`activity_id`,`category_id`)
  SELECT `a`.`id`, `c`.`id` FROM `activities` `a` JOIN `activity_categories` `c` ON `c`.`name` = `a`.`category`
  WHERE `a`.`category` IS NOT NULL AND `a`.`category` <> '';
-- 给部分种子活动补充第二个分类，体现多对多（与 DataInitializer 一致）
INSERT IGNORE INTO `activity_category_rel` (`activity_id`,`category_id`)
 SELECT `a`.`id`, `c`.`id` FROM `activities` `a` JOIN `activity_categories` `c`
 WHERE (`a`.`title`='校园歌手大赛' AND `c`.`name`='社团风采')
    OR (`a`.`title`='程序设计竞赛校赛' AND `c`.`name`='实践实习')
    OR (`a`.`title`='社团招新嘉年华' AND `c`.`name`='文体活动')
    OR (`a`.`title`='乡村支教志愿服务' AND `c`.`name`='实践实习')
    OR (`a`.`title`='职业规划与求职沙龙' AND `c`.`name`='学术讲座')
    OR (`a`.`title`='春季校园植树劳动实践' AND `c`.`name`='志愿服务');
