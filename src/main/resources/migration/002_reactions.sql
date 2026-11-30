-- Migration 002_reactions.sql
-- Bổ sung bảng lưu cảm xúc (HEART, HAHA, ANGRY, SAD) cho tin nhắn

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
