Hệ Thống Quản Lý Tổ Dân Phố và Giao Tiếp Cộng Đồng (Neighborhood Management System)Ứng dụng mạng đa luồng xây dựng trên nền tảng Java 17 theo kiến trúc Client – Server, kết hợp giao thức TCP (quản lý dữ liệu hành chính, xác thực, nhắn tin văn bản và tin nhắn thoại) cùng giao thức UDP (truyền phát âm thanh và hình ảnh trực tuyến thời gian thực).1. Kiến trúc và Công nghệ sử dụngNgôn ngữ & Nền tảng: Java Development Kit (JDK) 17 (LTS)Quản lý dự án & Thư viện: Apache Maven (pom.xml)Lập trình mạng:TCP Socket (java.net.ServerSocket, java.net.Socket): Cổng mặc định 8888, xử lý đa tuyến (Multi-threading) qua lớp ClientHandler kế thừa Thread.UDP Datagram (java.net.DatagramSocket, java.net.DatagramPacket): Cổng mặc định 9999, trung chuyển luồng Video/Audio thời gian thực cho phòng họp trực tuyến.Cơ sở dữ liệu: MySQL 8.0 kết nối qua chuẩn JDBC (mysql-connector-j).Đa phương tiện & Giao diện:Java Sound API (javax.sound.sampled): Thu và phát tin nhắn thoại (Voice Message) và âm thanh phòng họp.Webcam Capture API (sarxos/webcam-capture): Thu nhận khung hình camera cho tính năng Video Call.Java Swing + FlatLaf: Xây dựng giao diện đồ họa người dùng hiện đại.2. Cấu trúc thư mục dự ánNeighborhoodManagementSystem/
├── pom.xml                                 # Cấu hình thư viện phụ thuộc Maven
├── README.md                               # Tài liệu hướng dẫn cài đặt và sử dụng
├── database/
│   └── quan_ly_to_dan_pho.sql              # Kịch bản khởi tạo CSDL MySQL & dữ liệu mẫu
└── src/main/java/com/neighborhood/
├── common/                             # Gói dùng chung (Model & Giao thức gói tin TCP)
│   ├── PacketProtocol.java
│   ├── User.java
│   ├── Household.java
│   ├── Citizen.java
│   ├── AccessLog.java
│   └── ChatMessage.java
├── server/                             # Phân hệ Máy chủ (Server Admin)
│   ├── MainServer.java                 # Điểm khởi chạy ứng dụng Server
│   ├── config/
│   │   └── DatabaseConnection.java     # Cấu hình chuỗi kết nối JDBC MySQL
│   ├── dao/                            # Tầng truy xuất cơ sở dữ liệu (DAO)
│   ├── network/                        # Lõi xử lý mạng đa luồng TCP & UDP Relay
│   └── ui/
│       └── ServerAdminFrame.java       # Giao diện giám sát Online, Access Logs, Ban/Unban
└── client/                             # Phân hệ Máy khách (Người dùng cuối)
├── MainClient.java                 # Điểm khởi chạy ứng dụng Client
├── network/                        # Quản lý kết nối Socket, thu/phát Audio & Video
└── ui/                             # Giao diện Đăng nhập, Thôn trưởng, Người dân, Chat & Họp
3. Tính năng chính của hệ thốngPhân hệ Máy chủ (Server Admin)Khởi động / Dừng dịch vụ mạng đồng thời trên cổng TCP 8888 và UDP 9999.Giám sát danh sách các Client đang trực tuyến (tài khoản, vai trò, mã hộ khẩu, địa chỉ IP, cổng kết nối).Lưu trữ và tra cứu nhật ký thời gian đăng nhập (Login Time) và đăng xuất (Logout Time).Khóa (Ban) / Mở khóa (Unban) tài khoản vi phạm: tự động ngắt kết nối Socket tức thời nếu người dùng đang trực tuyến.Phân hệ Máy khách (Client)Phân quyền tự động theo vai trò:Thôn trưởng / Tổ trưởng (LEADER): Tra cứu toàn bộ sổ hộ khẩu và nhân khẩu; lọc thống kê tự động danh sách thanh niên độ tuổi Nghĩa vụ quân sự, công dân đến tuổi Nghỉ hưu và Hộ nghèo / Cận nghèo; khởi tạo phòng họp tổ dân phố trực tuyến.Người dân (RESIDENT): Xem chi tiết sổ hộ khẩu của gia đình mình; bổ sung hoặc cập nhật thông tin nhân khẩu trong hộ.Giao tiếp cộng đồng trực tuyến:Nhắn tin riêng tư 1-1 (Private Chat) và nhắn tin nhóm chung (Group Chat) qua TCP.Thu âm và gửi tin nhắn thoại (Voice Message).Tham gia phòng họp trực tuyến đa điểm truyền tải đồng thời giọng nói và hình ảnh webcam (Voice & Video Call) qua UDP.4. Hướng dẫn cài đặt và chạy chương trìnhBước 1: Khởi tạo Cơ sở dữ liệu MySQLKhởi động dịch vụ MySQL Server trên máy tính (cổng 3306).Mở MySQL Workbench (hoặc phpMyAdmin), mở tệp database/quan_ly_to_dan_pho.sql và thực thi toàn bộ kịch bản để tạo cơ sở dữ liệu quan_ly_to_dan_pho cùng dữ liệu mẫu.Kiểm tra và cập nhật thông tin tài khoản MySQL trong tệp src/main/java/com/neighborhood/server/config/DatabaseConnection.java:private static final String URL = "jdbc:mysql://localhost:3306/quan_ly_to_dan_pho?useSSL=false&serverTimezone=Asia/Ho_Chi_Minh&characterEncoding=UTF-8";
   private static final String USER = "root";
   private static final String PASSWORD = ""; // Nhập mật khẩu MySQL của máy bạn
   Bước 2: Nạp thư viện MavenMở thư mục dự án NeighborhoodManagementSystem bằng IntelliJ IDEA.Mở tệp pom.xml và nhấn biểu tượng Load Maven Changes (Ctrl + Shift + O) để tự động tải về đầy đủ các thư viện phụ thuộc.Bước 3: Chạy chương trìnhKhởi chạy Server: Chạy tệp src/main/java/com/neighborhood/server/MainServer.java, sau đó nhấn nút Khởi động Server (8888/9999) trên giao diện quản trị.Khởi chạy Client: Chạy tệp src/main/java/com/neighborhood/client/MainClient.java (có thể bật tùy chọn Allow multiple instances trên IntelliJ IDEA để mở nhiều cửa sổ Client cùng lúc).Nhập địa chỉ IP máy chủ (127.0.0.1 nếu chạy trên cùng máy hoặc IP LAN nội bộ) và sử dụng tài khoản mẫu để trải nghiệm.5. Tài khoản mẫu kiểm thử (Mật khẩu mặc định: 123456)Tên đăng nhậpMật khẩuVai tròMã hộ khẩuGhi chúthontruong123456LEADERHK001Quyền Thôn trưởng (Quản lý & Thống kê toàn tổ)hodan1123456RESIDENTHK001Quyền Người dân thuộc hộ HK001hodan2123456RESIDENTHK002Quyền Người dân thuộc hộ HK002