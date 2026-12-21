
/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;
DROP TABLE IF EXISTS `activities`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `activities` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `category` varchar(64) DEFAULT NULL,
  `content` varchar(5000) DEFAULT NULL,
  `cover` varchar(300) DEFAULT NULL,
  `create_time` datetime(6) DEFAULT NULL,
  `creator_id` bigint DEFAULT NULL,
  `end_time` datetime(6) DEFAULT NULL,
  `guide_name` varchar(100) DEFAULT NULL,
  `intro` varchar(1000) DEFAULT NULL,
  `level` varchar(32) DEFAULT NULL,
  `location` varchar(200) DEFAULT NULL,
  `max_participants` int NOT NULL,
  `need_signin` bit(1) NOT NULL,
  `organizer` varchar(200) DEFAULT NULL,
  `points` int NOT NULL,
  `publisher` varchar(200) DEFAULT NULL,
  `signin_code` varchar(16) DEFAULT NULL,
  `signin_type` varchar(16) DEFAULT 'code',
  `signup_deadline` datetime(6) DEFAULT NULL,
  `start_time` datetime(6) DEFAULT NULL,
  `status` varchar(16) DEFAULT NULL,
  `title` varchar(200) NOT NULL,
  `view_count` int NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_activities_status_time` (`status`,`start_time`),
  KEY `idx_activities_creator` (`creator_id`),
  KEY `idx_activities_category` (`category`)
) ENGINE=InnoDB AUTO_INCREMENT=17 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `announcements`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `announcements` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `content` varchar(5000) DEFAULT NULL,
  `create_time` datetime(6) DEFAULT NULL,
  `image` varchar(300) DEFAULT NULL,
  `status` varchar(16) DEFAULT NULL,
  `title` varchar(200) NOT NULL,
  `type` varchar(16) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_announcements_type` (`type`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `comments`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `comments` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `content` varchar(1000) NOT NULL,
  `create_time` datetime(6) DEFAULT NULL,
  `like_count` int NOT NULL,
  `parent_id` bigint DEFAULT NULL,
  `post_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_comments_post` (`post_id`),
  KEY `idx_comments_user` (`user_id`)
) ENGINE=InnoDB AUTO_INCREMENT=128 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `conversations`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `conversations` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `last_message` varchar(1000) DEFAULT NULL,
  `last_time` datetime(6) DEFAULT NULL,
  `unread_a` int NOT NULL,
  `unread_b` int NOT NULL,
  `user_a` bigint NOT NULL,
  `user_b` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_conversations_pair` (`user_a`,`user_b`),
  KEY `idx_conversations_last_time` (`last_time`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `enrollments`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `enrollments` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `activity_id` bigint NOT NULL,
  `create_time` datetime(6) DEFAULT NULL,
  `remark` varchar(500) DEFAULT NULL,
  `signin_time` datetime(6) DEFAULT NULL,
  `makeup_status` varchar(16) DEFAULT NULL,
  `makeup_reason` varchar(500) DEFAULT NULL,
  `makeup_image` varchar(500) DEFAULT NULL,
  `makeup_time` datetime(6) DEFAULT NULL,
  `makeup_review_time` datetime(6) DEFAULT NULL,
  `makeup_reviewer_id` bigint DEFAULT NULL,
  `status` varchar(16) DEFAULT NULL,
  `user_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_enrollments_activity_user` (`activity_id`,`user_id`),
  KEY `idx_enrollments_user` (`user_id`)
) ENGINE=InnoDB AUTO_INCREMENT=280 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `evaluations`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `evaluations` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `activity_id` bigint NOT NULL,
  `content` varchar(1000) DEFAULT NULL,
  `create_time` datetime(6) DEFAULT NULL,
  `score` int NOT NULL,
  `user_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_evaluations_activity_user` (`activity_id`,`user_id`),
  KEY `idx_evaluations_activity` (`activity_id`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `favorites`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `favorites` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `create_time` datetime(6) DEFAULT NULL,
  `target_id` bigint NOT NULL,
  `target_type` varchar(16) NOT NULL,
  `user_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_favorites_target_user` (`target_type`,`target_id`,`user_id`),
  KEY `idx_favorites_user` (`user_id`,`target_type`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `likes`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `likes` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `create_time` datetime(6) DEFAULT NULL,
  `target_id` bigint NOT NULL,
  `target_type` varchar(16) NOT NULL,
  `user_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_likes_target_user` (`target_type`,`target_id`,`user_id`),
  KEY `idx_likes_target` (`target_type`,`target_id`)
) ENGINE=InnoDB AUTO_INCREMENT=923 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `messages`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `messages` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `content` varchar(2000) DEFAULT NULL,
  `conversation_id` bigint NOT NULL,
  `create_time` datetime(6) DEFAULT NULL,
  `extra` varchar(300) DEFAULT NULL,
  `from_user_id` bigint NOT NULL,
  `is_read` bit(1) NOT NULL,
  `to_user_id` bigint NOT NULL,
  `type` varchar(16) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_messages_conversation` (`conversation_id`,`create_time`),
  KEY `idx_messages_to_read` (`to_user_id`,`is_read`)
) ENGINE=InnoDB AUTO_INCREMENT=14 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `notifications`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `notifications` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `content` varchar(1000) DEFAULT NULL,
  `create_time` datetime(6) DEFAULT NULL,
  `is_read` bit(1) NOT NULL,
  `ref_id` bigint DEFAULT NULL,
  `ref_type` varchar(16) DEFAULT NULL,
  `title` varchar(200) DEFAULT NULL,
  `type` varchar(16) DEFAULT NULL,
  `user_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_notifications_user_time` (`user_id`,`create_time`),
  KEY `idx_notifications_user_read` (`user_id`,`is_read`)
) ENGINE=InnoDB AUTO_INCREMENT=33 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `posts`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `posts` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `comment_count` int NOT NULL,
  `content` varchar(2000) DEFAULT NULL,
  `create_time` datetime(6) DEFAULT NULL,
  `favorite_count` int NOT NULL,
  `images` varchar(1000) DEFAULT NULL,
  `like_count` int NOT NULL,
  `status` varchar(16) DEFAULT NULL,
  `topic` varchar(64) DEFAULT NULL,
  `type` varchar(16) DEFAULT NULL,
  `user_id` bigint NOT NULL,
  `view_count` int NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_posts_status_time` (`status`,`create_time`),
  KEY `idx_posts_user` (`user_id`),
  KEY `idx_posts_topic` (`topic`)
) ENGINE=InnoDB AUTO_INCREMENT=37 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `users`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `users` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `account` varchar(64) NOT NULL,
  `avatar_color` varchar(16) DEFAULT NULL,
  `bio` varchar(500) DEFAULT NULL,
  `class_name` varchar(100) DEFAULT NULL,
  `college` varchar(100) DEFAULT NULL,
  `create_time` datetime(6) DEFAULT NULL,
  `name` varchar(64) NOT NULL,
  `password` varchar(100) NOT NULL,
  `points` int NOT NULL,
  `role` varchar(16) NOT NULL,
  `status` int NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_users_account` (`account`)
) ENGINE=InnoDB AUTO_INCREMENT=24 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- v1.9.0 多对多关联表
DROP TABLE IF EXISTS `activity_category_rel`;
DROP TABLE IF EXISTS `activity_categories`;
DROP TABLE IF EXISTS `post_topics`;
DROP TABLE IF EXISTS `topics`;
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

-- v1.10.0 用户黑名单表
DROP TABLE IF EXISTS `user_blocks`;
CREATE TABLE `user_blocks` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `blocked_user_id` bigint NOT NULL,
  `create_time` datetime(6) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_blocks_user_blocked` (`user_id`,`blocked_user_id`),
  KEY `idx_user_blocks_user` (`user_id`),
  KEY `idx_user_blocks_blocked` (`blocked_user_id`),
  CONSTRAINT `fk_user_blocks_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_user_blocks_blocked` FOREIGN KEY (`blocked_user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
