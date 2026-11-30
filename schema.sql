CREATE DATABASE IF NOT EXISTS lancord;
USE lancord;

-- 1. Cấu trúc bảng (Schema Definitions)

CREATE TABLE IF NOT EXISTS users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    display_name VARCHAR(64) NULL,
    avatar_path VARCHAR(255) NULL,
    email VARCHAR(190) NULL,
    email_verified TINYINT(1) NOT NULL DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uq_users_email (email)
);

CREATE TABLE IF NOT EXISTS chat_groups (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(200) NULL,
    avatar_path VARCHAR(255) NULL,
    join_policy ENUM('OPEN', 'APPROVAL', 'INVITE_ONLY') NOT NULL DEFAULT 'OPEN',
    is_public TINYINT(1) NOT NULL DEFAULT 1,
    created_by INT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS group_members (
    group_id INT,
    user_id INT,
    role ENUM('OWNER', 'ADMIN', 'MEMBER') NOT NULL DEFAULT 'MEMBER',
    status ENUM('ACTIVE', 'PENDING', 'BANNED') NOT NULL DEFAULT 'ACTIVE',
    joined_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (group_id, user_id),
    FOREIGN KEY (group_id) REFERENCES chat_groups(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS channels (
    id INT AUTO_INCREMENT PRIMARY KEY,
    group_id INT,
    name VARCHAR(100) NOT NULL,
    kind ENUM('TEXT', 'ROOM') NOT NULL DEFAULT 'TEXT',
    is_private TINYINT(1) NOT NULL DEFAULT 0,
    topic VARCHAR(255) NULL,
    position INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (group_id) REFERENCES chat_groups(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS messages (
    id INT AUTO_INCREMENT PRIMARY KEY,
    sender_id INT,
    type ENUM('DM', 'GROUP') NOT NULL,
    kind ENUM('TEXT', 'STICKER') NOT NULL DEFAULT 'TEXT',
    receiver_id INT NOT NULL, -- user_id if DM, channel_id if GROUP
    content TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (sender_id) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_messages_type_receiver_time (type, receiver_id, created_at),
    INDEX idx_messages_unread (type, receiver_id, sender_id, id)
);

CREATE TABLE IF NOT EXISTS files (
    id INT AUTO_INCREMENT PRIMARY KEY,
    uploader_id INT,
    context_type ENUM('DM', 'GROUP') NOT NULL,
    context_id INT NOT NULL, -- user_id if DM, channel_id if GROUP
    original_name VARCHAR(255) NOT NULL,
    stored_name VARCHAR(255) NOT NULL,
    file_size BIGINT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (uploader_id) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_files_context_time (context_type, context_id, created_at)
);

CREATE TABLE IF NOT EXISTS verification_codes (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    purpose ENUM('EMAIL', 'PASSWORD_CHANGE', 'PASSWORD_RESET') NOT NULL,
    target VARCHAR(190) NOT NULL,
    code_hash VARCHAR(255) NOT NULL,
    attempts INT NOT NULL DEFAULT 0,
    expires_at TIMESTAMP NOT NULL,
    consumed_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_vc_user_purpose (user_id, purpose, created_at),
    CONSTRAINT fk_vc_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS friendships (
    id INT AUTO_INCREMENT PRIMARY KEY,
    requester_id INT NOT NULL,
    addressee_id INT NOT NULL,
    status ENUM('PENDING', 'ACCEPTED', 'BLOCKED') NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uq_friend_pair (requester_id, addressee_id),
    KEY idx_fr_addressee (addressee_id, status),
    CONSTRAINT fk_fr_requester FOREIGN KEY (requester_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_fr_addressee FOREIGN KEY (addressee_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS conversation_reads (
    user_id INT NOT NULL,
    context_type ENUM('DM', 'GROUP') NOT NULL,
    context_id INT NOT NULL,
    last_read_message_id INT NOT NULL DEFAULT 0,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, context_type, context_id),
    CONSTRAINT fk_cr_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS message_reactions (
    id INT AUTO_INCREMENT PRIMARY KEY,
    message_id INT NOT NULL,
    user_id INT NOT NULL,
    reaction VARCHAR(16) NOT NULL, -- HEART, HAHA, ANGRY, SAD
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_msg_user_reaction (message_id, user_id),
    KEY idx_mr_message (message_id),
    CONSTRAINT fk_mr_message FOREIGN KEY (message_id) REFERENCES messages(id) ON DELETE CASCADE,
    CONSTRAINT fk_mr_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- ========================================================
-- 2. Dữ liệu mẫu khởi tạo (Initial Seed Data)
-- Tích hợp toàn bộ dữ liệu lịch sử chat, người dùng & tệp server_storage
-- ========================================================

-- 2.1 Người dùng (Users: bảo lưu hash mật khẩu BCrypt cũ + gán display_name & email)
INSERT INTO `users` (`id`, `username`, `password_hash`, `display_name`, `email`, `email_verified`, `created_at`) VALUES
	(1, '1', '$2a$10$k5kCpS0a67ti2CoelqzxyuFewN6wZyEornHlNYOYHQIiEWFQ6hBDO', 'User 1', 'user1@vku.udn.vn', 1, '2026-09-25 04:22:01'),
	(2, '2', '$2a$10$BLwhF/HhyFuL7d3w.vJ19OrQ0SX9BT5DD1RA61aN8lUVE8EZdHmjC', 'User 2', 'user2@vku.udn.vn', 1, '2026-09-25 04:22:29'),
	(3, '3', '$2a$10$kPj/cr99q0A5rrw4.ITY3eyCiIzOJtWmx7hfBC8SG/OvQXku0kMCO', 'User 3', 'user3@vku.udn.vn', 0, '2026-09-25 04:22:42'),
	(4, 'Khang', '$2a$10$kaOyXeWY12TlqUjUOjvcMe4MEe19SvHRTbwqw2eSoptL9ml62sAxy', 'Võ Quốc Khang', 'khangvq.23itb@vku.udn.vn', 1, '2026-09-25 04:22:50'),
	(5, 'MinhNhat', '$2a$10$OOonhljd9M.T8X3CC.CBo.fsuLCtzasL0G.6HIXygANXxExPX86TC', 'Phạm Minh Nhật', 'minhnhat@vku.udn.vn', 1, '2026-09-25 06:20:44'),
	(6, '22', '$2a$10$W.CriP1EnyspGGixaDSY7ePqM.kxSOQwxfx6eNt/zu7vuVmL5mI3y', 'User 22', 'user22@vku.udn.vn', 0, '2026-09-25 06:25:06'),
	(7, 'Anh', '$2a$10$Bu7UVy6LSMyCF0GlhQaCT.ASDz5LsnYyAqHlRcdato36GM1HqikfW', 'Phương Anh', 'anh@vku.udn.vn', 1, '2026-09-25 06:36:55'),
	(8, 'Anh2', '$2a$10$8LuqDxeDi20euwxV/TKU1u5oVyXfdB3bdNvx1GaYuwgIahceto916', 'Hoàng Anh', 'anh2@vku.udn.vn', 0, '2026-09-25 07:38:48')
ON DUPLICATE KEY UPDATE
    display_name = VALUES(display_name),
    email = VALUES(email),
    email_verified = VALUES(email_verified);

-- 2.2 Nhóm & Kênh (Chat Group 1 + Kênh chat text & Kênh phòng thoại Room)
INSERT INTO `chat_groups` (`id`, `name`, `description`, `join_policy`, `is_public`, `created_by`, `created_at`) VALUES
	(1, 'LANCord Community', 'Kênh thảo luận chung của cộng đồng LANCord', 'OPEN', 1, 4, '2026-09-25 04:30:00')
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    description = VALUES(description);

INSERT INTO `channels` (`id`, `group_id`, `name`, `kind`, `is_private`, `topic`, `position`, `created_at`) VALUES
	(1, 1, 'general', 'TEXT', 0, 'Kênh thảo luận chung văn bản', 0, '2026-09-25 04:30:00'),
	(2, 1, 'Voice Lounge', 'ROOM', 0, 'Phòng thoại và phòng xem livestream', 1, '2026-09-25 04:30:00')
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    kind = VALUES(kind);

-- 2.3 Thành viên nhóm
INSERT IGNORE INTO `group_members` (`group_id`, `user_id`, `role`, `status`, `joined_at`) VALUES
	(1, 4, 'OWNER', 'ACTIVE', '2026-09-25 04:30:00'),
	(1, 5, 'ADMIN', 'ACTIVE', '2026-09-25 06:20:44'),
	(1, 1, 'MEMBER', 'ACTIVE', '2026-09-25 04:31:00'),
	(1, 2, 'MEMBER', 'ACTIVE', '2026-09-25 04:31:00'),
	(1, 3, 'MEMBER', 'ACTIVE', '2026-09-25 04:31:00'),
	(1, 6, 'MEMBER', 'ACTIVE', '2026-09-25 06:26:00'),
	(1, 7, 'MEMBER', 'ACTIVE', '2026-09-25 06:37:00'),
	(1, 8, 'MEMBER', 'ACTIVE', '2026-09-25 07:39:00');

-- 2.4 Quan hệ bạn bè (Friendships cho UI v2)
INSERT IGNORE INTO `friendships` (`requester_id`, `addressee_id`, `status`, `created_at`) VALUES
	(4, 5, 'ACCEPTED', '2026-09-25 06:21:00'),
	(4, 1, 'ACCEPTED', '2026-09-25 04:25:00'),
	(4, 2, 'ACCEPTED', '2026-09-25 04:26:00'),
	(4, 7, 'ACCEPTED', '2026-09-25 06:38:00'),
	(1, 2, 'ACCEPTED', '2026-09-25 04:30:00'),
	(5, 2, 'ACCEPTED', '2026-09-25 06:45:00'),
	(8, 4, 'PENDING',  '2026-11-18 10:00:00');

-- 2.5 Danh mục tệp đã tải lên (khớp 100% với các file nhị phân trong thư mục server_storage/)
INSERT IGNORE INTO `files` (`id`, `uploader_id`, `context_type`, `context_id`, `original_name`, `stored_name`, `file_size`, `created_at`) VALUES
	(1, 1, 'DM', 2, '20260909_100714_lmc_8.4.jpg', '15830e10-2949-47b3-ab4e-53354fea3692_20260909_100714_lmc_8.4.jpg', 4812725, '2026-09-25 04:35:54'),
	(2, 1, 'DM', 2, 'rainyday.mp3', '3081e34a-c102-472a-9675-7e0acfafee7c_rainyday.mp3', 6284536, '2026-09-25 04:38:44'),
	(3, 1, 'DM', 2, 'Cruel-Angel\'s Thesis.m4a', 'db0802a0-38f3-44dd-be2d-9a9d9b646064_Cruel-Angel\'s Thesis.m4a', 3948132, '2026-09-25 04:39:26'),
	(4, 2, 'DM', 1, 'sample.mp4', '437704d2-1e42-45e2-9902-10321cf2ebcc_sample.mp4', 5248936, '2026-09-25 04:49:33'),
	(5, 1, 'DM', 2, 'sample-10s-360p.webm', 'dbddde1c-33c9-4410-9a88-ceb9a1beb673_sample-10s-360p.webm', 3280414, '2026-09-25 04:59:05'),
	(6, 4, 'DM', 6, 'Screenshot_2026-09-17-18-43-34-35_ae1f93045b87aacac90efbb155289789.jpg', '3608caca-b49d-41c7-b791-9dc031eb67ee_Screenshot_2026-09-17-18-43-34-35_ae1f93045b87aacac90efbb155289789.jpg', 206387, '2026-09-25 06:33:30'),
	(7, 4, 'DM', 6, 'sample.mp4', '960b982d-87a4-4769-a019-4c0906d55c3c_sample.mp4', 5248936, '2026-09-25 06:33:41'),
	(8, 7, 'DM', 4, '3.jpg', '9d3d3089-590d-47b2-985f-be441377582a_3.jpg', 175034, '2026-09-25 06:38:10'),
	(9, 2, 'DM', 5, 'sample-10s-360p.webm', '9e6a1959-a566-4dcc-8f22-64ab52b5b13c_sample-10s-360p.webm', 3280414, '2026-09-25 06:48:01'),
	(10, 2, 'DM', 5, 'base-voice.mp3', '0aa2c100-deb3-4b9a-a57e-5bb0c0a8c4d7_base-voice.mp3', 370944, '2026-09-25 06:48:21'),
	(11, 5, 'DM', 2, 'TEST 8+TOPIC mp3.mp3', 'f17a8eb6-eb74-4790-bab3-58a7532cb42d_TEST 8+TOPIC mp3.mp3', 5610389, '2026-09-25 06:48:27'),
	(12, 2, 'DM', 5, 'pic_20260911000822_0.jpg', '0173d179-fcbe-4eda-a10b-29cb39419765_pic_20260911000822_0.jpg', 8357397, '2026-09-25 06:48:33'),
	(13, 1, 'DM', 5, 'Screenshot_2026-09-17-18-43-34-35_ae1f93045b87aacac90efbb155289789.jpg', '2fb99dc3-b4d7-40ce-9975-196571282278_Screenshot_2026-09-17-18-43-34-35_ae1f93045b87aacac90efbb155289789.jpg', 206387, '2026-09-25 07:06:02'),
	(14, 5, 'DM', 1, 'README.md', 'c379238e-48cf-4c19-92ca-c4ba157ce29b_README.md', 3446, '2026-09-25 07:06:05'),
	(15, 1, 'GROUP', 1, 'pic_20260911000822_0.jpg', 'a0bbb711-8954-4d77-852b-cae6f1e7039f_pic_20260911000822_0.jpg', 8357397, '2026-09-25 07:20:23'),
	(16, 4, 'DM', 5, 'Screenshot_2026-09-17-18-43-34-35_ae1f93045b87aacac90efbb155289789.jpg', '80a5c441-7146-46bd-ae67-f6519b84f37e_Screenshot_2026-09-17-18-43-34-35_ae1f93045b87aacac90efbb155289789.jpg', 206387, '2026-09-25 07:28:43'),
	(17, 5, 'DM', 4, 'PhamMinhNhat_23IT.B152_thiết kế calculator.docx', '3308bb03-04e0-4fe8-b119-49d8fe450310_PhamMinhNhat_23IT.B152_thiết kế calculator.docx', 12405, '2026-09-25 07:40:14'),
	(18, 5, 'DM', 4, 'TEST 8+TOPIC mp3.mp3', '287e18e5-461e-4b85-a5d4-76a11cbf4193_TEST 8+TOPIC mp3.mp3', 5610389, '2026-09-25 07:40:37'),
	(19, 5, 'DM', 8, '3.jpg', '2ddd4782-8ce1-4bdc-8fd7-42b10b5138da_3.jpg', 175034, '2026-09-25 07:42:20'),
	(20, 1, 'GROUP', 1, '20260909_100714_lmc_8.4.jpg', 'b390d647-0d67-4a16-af26-b27b3c4b904b_20260909_100714_lmc_8.4.jpg', 4812725, '2026-09-25 07:43:24'),
	(21, 1, 'DM', 2, 'IMG_20260909_095551.jpg', 'f5fb3eda-c2a2-482b-ad77-f9826edc0f88_IMG_20260909_095551.jpg', 233400, '2026-09-25 07:44:10'),
	(22, 1, 'GROUP', 1, 'Screenshot_2026-09-17-18-43-29-68_ae1f93045b87aacac90efbb155289789.jpg', '3c7746eb-6e36-427f-b502-bd4e4521d8d3_Screenshot_2026-09-17-18-43-29-68_ae1f93045b87aacac90efbb155289789.jpg', 368223, '2026-09-25 07:44:44'),
	(23, 1, 'GROUP', 1, 'IMG20260909100803.jpg', 'e3f63c4f-79f4-43ad-b3fd-e8a3d3090b15_IMG20260909100803.jpg', 2914117, '2026-09-25 07:50:02'),
	(24, 2, 'GROUP', 1, 'sample.mp4', '55482db9-ee68-413b-a583-509beab58c9b_sample.mp4', 5248936, '2026-09-25 08:02:16'),
	(25, 5, 'DM', 1, 'PhamMinhNhat_23IT.B152_thiết kế calculator.docx', '661fcd2a-150c-485a-acb7-870658640950_PhamMinhNhat_23IT.B152_thiết kế calculator.docx', 12405, '2026-09-25 08:05:21'),
	(26, 5, 'GROUP', 1, 'PhamMinhNhat_23IT.B152_thiết kế calculator.docx', '63da8c8a-bc6c-4c63-9420-a88de88a1e89_PhamMinhNhat_23IT.B152_thiết kế calculator.docx', 12405, '2026-09-25 08:18:12'),
	(27, 1, 'DM', 2, '23IT.B093-Võ Quốc Khang.jpg', 'fa5e7cff-5458-4d6f-a4fa-3918e5704ec6_23IT.B093-Võ Quốc Khang.jpg', 753459, '2026-11-06 08:14:42'),
	(28, 1, 'GROUP', 1, '23IT.B093-Võ Quốc Khang.jpg', 'fb173765-43b9-4a5c-9867-2f3038e2b668_23IT.B093-Võ Quốc Khang.jpg', 753459, '2026-11-18 09:42:13'),
	(29, 1, 'DM', 2, 'audio.mp3', 'de801dc2-0ec4-4fcc-b3a3-df6108de4780_audio.mp3', 1738604, '2026-11-18 09:43:03');

-- 2.6 Toàn bộ tin nhắn lịch sử (Messages)
INSERT IGNORE INTO `messages` (`id`, `sender_id`, `type`, `receiver_id`, `content`, `kind`, `created_at`) VALUES
	(1, 1, 'DM', 2, '123123', 'TEXT', '2026-09-25 04:34:27'),
	(2, 2, 'DM', 1, '3123', 'TEXT', '2026-09-25 04:34:30'),
	(3, 2, 'DM', 1, '123', 'TEXT', '2026-09-25 04:34:31'),
	(4, 2, 'DM', 1, '123', 'TEXT', '2026-09-25 04:34:32'),
	(5, 2, 'DM', 1, '123', 'TEXT', '2026-09-25 04:34:32'),
	(6, 2, 'DM', 1, '12', 'TEXT', '2026-09-25 04:34:32'),
	(7, 1, 'GROUP', 1, 'hello', 'TEXT', '2026-09-25 04:34:43'),
	(8, 2, 'GROUP', 1, 'gif', 'TEXT', '2026-09-25 04:34:46'),
	(9, 5, 'DM', 1, 'hi', 'TEXT', '2026-09-25 06:27:57'),
	(10, 6, 'DM', 2, 'hi', 'TEXT', '2026-09-25 06:28:47'),
	(11, 4, 'GROUP', 1, 'hello', 'TEXT', '2026-09-25 06:28:52'),
	(12, 4, 'DM', 6, 'hello', 'TEXT', '2026-09-25 06:33:16'),
	(13, 4, 'DM', 7, 'hello', 'TEXT', '2026-09-25 06:37:23'),
	(14, 7, 'DM', 4, 'hi', 'TEXT', '2026-09-25 06:38:05'),
	(15, 2, 'DM', 5, '12312', 'TEXT', '2026-09-25 06:47:54'),
	(16, 2, 'DM', 5, '312', 'TEXT', '2026-09-25 06:47:54'),
	(17, 5, 'GROUP', 1, 'hi', 'TEXT', '2026-09-25 06:54:42'),
	(18, 1, 'GROUP', 1, '789', 'TEXT', '2026-09-25 06:54:44'),
	(19, 1, 'GROUP', 1, '123123', 'TEXT', '2026-09-25 07:05:20'),
	(20, 5, 'GROUP', 1, '566565', 'TEXT', '2026-09-25 07:05:25'),
	(21, 5, 'DM', 1, 'adsfaf', 'TEXT', '2026-09-25 07:05:43'),
	(22, 1, 'GROUP', 1, '1111111111111111111', 'TEXT', '2026-09-25 07:20:08'),
	(23, 1, 'DM', 5, '234', 'TEXT', '2026-09-25 07:21:11'),
	(24, 1, 'GROUP', 1, 'wsdf', 'TEXT', '2026-09-25 07:22:43'),
	(25, 4, 'DM', 5, '123123', 'TEXT', '2026-09-25 07:28:31'),
	(26, 4, 'DM', 5, 'alo', 'TEXT', '2026-09-25 07:36:23'),
	(27, 4, 'DM', 5, 'áđá', 'TEXT', '2026-09-25 07:36:32'),
	(28, 4, 'DM', 5, 'ads', 'TEXT', '2026-09-25 07:36:33'),
	(29, 4, 'DM', 5, 'sad', 'TEXT', '2026-09-25 07:36:34'),
	(30, 5, 'DM', 4, 'hihii', 'TEXT', '2026-09-25 07:37:02'),
	(31, 8, 'GROUP', 1, 'afsajdfa', 'TEXT', '2026-09-25 07:39:03'),
	(32, 8, 'GROUP', 1, 'afsjsadf', 'TEXT', '2026-09-25 07:39:04'),
	(33, 4, 'GROUP', 1, '@@@@@@@@@@@@@', 'TEXT', '2026-09-25 07:39:10'),
	(34, 1, 'DM', 2, 'ádhadhs', 'TEXT', '2026-09-25 07:43:58'),
	(35, 1, 'GROUP', 1, 'hel', 'TEXT', '2026-09-25 07:49:50'),
	(36, 1, 'DM', 2, 'ê chiều đi chơi đi', 'TEXT', '2026-09-25 07:50:48'),
	(37, 2, 'DM', 1, 'ok', 'TEXT', '2026-09-25 07:50:51'),
	(38, 2, 'GROUP', 1, '3123', 'TEXT', '2026-09-25 08:02:05'),
	(39, 1, 'GROUP', 1, 'hh', 'TEXT', '2026-09-25 08:02:08'),
	(40, 4, 'GROUP', 1, '2323', 'TEXT', '2026-09-25 08:19:03'),
	(41, 5, 'GROUP', 1, 'hi', 'TEXT', '2026-09-25 08:19:32'),
	(42, 5, 'DM', 4, 'hi', 'TEXT', '2026-09-25 08:24:24'),
	(43, 4, 'DM', 5, 'hrell', 'TEXT', '2026-09-25 08:24:26'),
	(44, 2, 'GROUP', 1, '123', 'TEXT', '2026-11-06 07:49:45'),
	(45, 1, 'DM', 2, 'đá', 'TEXT', '2026-11-06 07:49:51'),
	(46, 2, 'GROUP', 1, 'hhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhhh', 'TEXT', '2026-11-06 07:50:17'),
	(47, 2, 'DM', 1, 'hi', 'TEXT', '2026-11-06 08:13:56'),
	(48, 1, 'DM', 2, 'helo\\', 'TEXT', '2026-11-06 08:14:03'),
	(49, 1, 'DM', 2, '😃', 'TEXT', '2026-11-06 08:15:11');

-- 2.7 Khởi tạo trạng thái đã đọc tin nhắn (Conversation Reads)
INSERT IGNORE INTO `conversation_reads` (`user_id`, `context_type`, `context_id`, `last_read_message_id`) VALUES
	(4, 'GROUP', 1, 49),
	(4, 'DM', 5, 43),
	(5, 'GROUP', 1, 49),
	(5, 'DM', 4, 43),
	(1, 'DM', 2, 49),
	(2, 'DM', 1, 49);
