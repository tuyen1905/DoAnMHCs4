CREATE DATABASE IF NOT EXISTS quan_ly_to_dan_pho
CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE quan_ly_to_dan_pho;

-- 1. Bảng Hộ gia đình
CREATE TABLE households (
    household_id VARCHAR(20) PRIMARY KEY,
    head_name VARCHAR(100) NOT NULL,
    address VARCHAR(255) NOT NULL,
    economic_status ENUM('Bình thường', 'Cận nghèo', 'Nghèo') DEFAULT 'Bình thường',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS meeting_schedules (
    schedule_id INT AUTO_INCREMENT PRIMARY KEY,
    meeting_date DATE NOT NULL,
    start_time VARCHAR(20) NOT NULL,
    meeting_format VARCHAR(100) NOT NULL,
    title VARCHAR(255) NOT NULL,
    agenda TEXT,
    created_by VARCHAR(100),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);
-- 2. Bảng Nhân khẩu
CREATE TABLE citizens (
    citizen_id VARCHAR(20) PRIMARY KEY,
    household_id VARCHAR(20) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    dob DATE NOT NULL,
    gender ENUM('Nam', 'Nữ') NOT NULL,
    relationship VARCHAR(50) NOT NULL,
    education_level VARCHAR(50),
    occupation VARCHAR(100),
    FOREIGN KEY (household_id) REFERENCES households(household_id) ON DELETE CASCADE
);

-- 3. Bảng Tài khoản hệ thống
CREATE TABLE users (
    user_id INT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role ENUM('LEADER', 'RESIDENT') NOT NULL,
    household_id VARCHAR(20),
    is_banned TINYINT(1) DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (household_id) REFERENCES households(household_id) ON DELETE SET NULL
);
CREATE TABLE IF NOT EXISTS meeting_rooms (
    room_id INT AUTO_INCREMENT PRIMARY KEY,
    room_name VARCHAR(255) NOT NULL,
    host_username VARCHAR(100) NOT NULL,
    status ENUM('ACTIVE', 'ENDED') NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    ended_at DATETIME NULL
);
-- 4. Bảng Nhật ký đăng nhập / đăng xuất
CREATE TABLE access_logs (
    log_id INT PRIMARY KEY AUTO_INCREMENT,
    user_id INT NOT NULL,
    ip_address VARCHAR(45) NOT NULL,
    client_port INT NOT NULL,
    login_time DATETIME NOT NULL,
    logout_time DATETIME NULL,
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

-- 5. Bảng Lịch sử tin nhắn
CREATE TABLE messages (
    msg_id INT PRIMARY KEY AUTO_INCREMENT,
    sender_id INT NOT NULL,
    receiver_id INT NULL,
    msg_type ENUM('PRIVATE', 'GROUP', 'VOICE') NOT NULL,
    content LONGTEXT NOT NULL,
    sent_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (sender_id) REFERENCES users(user_id) ON DELETE CASCADE,
    FOREIGN KEY (receiver_id) REFERENCES users(user_id) ON DELETE SET NULL
);
-- 1. Bảng lưu hồ sơ đăng ký Tạm trú / Tạm vắng
CREATE TABLE IF NOT EXISTS residence_registrations (
    reg_id INT AUTO_INCREMENT PRIMARY KEY,
    household_id VARCHAR(20) NOT NULL,
    reg_type ENUM('TAM_TRU', 'TAM_VANG') NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    citizen_id VARCHAR(20) NOT NULL,
    dob VARCHAR(20) NOT NULL,
    from_date VARCHAR(20) NOT NULL,
    to_date VARCHAR(20) NOT NULL,
    address_detail VARCHAR(255) NOT NULL,
    reason TEXT,
    status ENUM('PENDING', 'APPROVED', 'REJECTED') NOT NULL DEFAULT 'PENDING',
    leader_note VARCHAR(255) NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

-- 2. Bảng lưu tin nhắn ghim quan trọng trong Nhóm chung
CREATE TABLE IF NOT EXISTS pinned_messages (
    pin_id INT AUTO_INCREMENT PRIMARY KEY,
    pinned_by VARCHAR(100) NOT NULL,
    content TEXT NOT NULL,
    pinned_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

-- 3. Bảng Khảo sát & Biểu quyết ý kiến
CREATE TABLE IF NOT EXISTS community_polls (
    poll_id INT AUTO_INCREMENT PRIMARY KEY,
    question VARCHAR(255) NOT NULL,
    created_by VARCHAR(100) NOT NULL,
    status ENUM('OPEN', 'CLOSED') NOT NULL DEFAULT 'OPEN',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS poll_options (
    option_id INT AUTO_INCREMENT PRIMARY KEY,
    poll_id INT NOT NULL,
    option_text VARCHAR(255) NOT NULL,
    FOREIGN KEY (poll_id) REFERENCES community_polls(poll_id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS poll_votes (
    vote_id INT AUTO_INCREMENT PRIMARY KEY,
    poll_id INT NOT NULL,
    option_id INT NOT NULL,
    username VARCHAR(100) NOT NULL,
    voted_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_user_poll (poll_id, username),
    FOREIGN KEY (poll_id) REFERENCES community_polls(poll_id) ON DELETE CASCADE,
    FOREIGN KEY (option_id) REFERENCES poll_options(option_id) ON DELETE CASCADE
);
-- DỮ LIỆU MẪU KIỂM THỬ
INSERT INTO households (household_id, head_name, address, economic_status) VALUES
('HK001', 'Nguyễn Văn Hùng', 'Số 12, Tổ 5, Phường Hòa Cường', 'Bình thường'),
('HK002', 'Trần Thị Mai', 'Số 24, Tổ 5, Phường Hòa Cường', 'Nghèo'),
('HK003', 'Lê Minh Tuấn', 'Số 36, Tổ 5, Phường Hòa Cường', 'Cận nghèo');

INSERT INTO citizens (citizen_id, household_id, full_name, dob, gender, relationship, education_level, occupation) VALUES
('048065001111', 'HK001', 'Nguyễn Văn Hùng', '1965-04-10', 'Nam', 'Chủ hộ', 'Đại học', 'Cán bộ nghỉ hưu'),
('048204002222', 'HK001', 'Nguyễn Hoàng Nam', '2004-08-15', 'Nam', 'Con', 'Đại học', 'Sinh viên'),
('048170003333', 'HK002', 'Trần Thị Mai', '1970-02-20', 'Nữ', 'Chủ hộ', '12/12', 'Buôn bán nhỏ'),
('048206004444', 'HK002', 'Phạm Quốc Bảo', '2006-11-05', 'Nam', 'Con', '12/12', 'Lao động tự do'),
('048080005555', 'HK003', 'Lê Minh Tuấn', '1980-09-12', 'Nam', 'Chủ hộ', 'Cao đẳng', 'Công nhân');

-- Tài khoản mẫu (Mật khẩu mặc định: 123456)
INSERT INTO users (username, password_hash, role, household_id, is_banned) VALUES
('thontruong', '123456', 'LEADER', 'HK001', 0),
('hodan1', '123456', 'RESIDENT', 'HK001', 0),
('hodan2', '123456', 'RESIDENT', 'HK002', 0);

ALTER TABLE messages
ADD COLUMN file_name VARCHAR(255) NULL,
ADD COLUMN file_data LONGTEXT NULL,
ADD COLUMN sent_time VARCHAR(20) NULL;

ALTER TABLE messages
MODIFY COLUMN msg_type ENUM('PRIVATE','GROUP','VOICE','IMAGE','FILE','TEXT') NOT NULL DEFAULT 'PRIVATE';

⚑♪