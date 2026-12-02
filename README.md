# Bunary Backend – Nền tảng học tiếng Anh qua Flashcard & Cộng đồng học tập

[![Java](https://img.shields.io/badge/Java-21-blue.svg)](https://www.java.com)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4.3-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![Maven](https://img.shields.io/badge/Maven-3.9+-red.svg)](https://maven.apache.org/)

## 📝 Giới thiệu

**Bunary** là nền tảng học tiếng Anh thông minh, kết hợp việc học từ vựng qua **wordset** & **flashcard** với các yếu tố **gamification**, **lộ trình học thích ứng (adaptive learning)**, **AI hỗ trợ học tập** và **tương tác cộng đồng thời gian thực**.

## 🏗️ Kiến trúc dự án – Feature-based Architecture

Dự án đã hoàn tất chuẩn hóa sang kiến trúc **Feature-based Package Structure** dưới `com.bunary.vocab`:

- **Các module tính năng (`features`)**:
  - `admin`: Quản trị hệ thống và quản lý người dùng.
  - `ai`: Tích hợp AI (Gemini, Groq, Cloudflare Workers AI) và hàng đợi xử lý AI.
  - `auth`: Đăng ký, đăng nhập, làm mới token, OAuth2 Google.
  - `badge`: Quản lý huy hiệu chuỗi ngày học (Streak Badge).
  - `batchapi`: Xử lý tác vụ tổng hợp khi hoàn thành bộ từ vựng.
  - `bunsnap`: Chia sẻ khoảnh khắc học tập kèm hình ảnh.
  - `chat`: Nhắn tin thời gian thực giữa người dùng.
  - `collection`: Quản lý bộ sưu tập từ vựng cá nhân.
  - `leaderboard`: Bảng xếp hạng, giải đấu tuần (Weekly League) và phần thưởng.
  - `learning`: Lộ trình học thích ứng (Adaptive Learning) và lịch sử học gần đây.
  - `media`: Upload, chuyển đổi định dạng ảnh (WebP/JPEG) và lưu trữ media.
  - `notification`: Thông báo người dùng.
  - `payment`: Thanh toán qua VNPay Sandbox và quản lý ví Crystal.
  - `post`: Quản lý bài viết cộng đồng.
  - `profile`: Hồ sơ người dùng và tùy chỉnh hiển thị.
  - `quest`: Điểm danh hàng ngày (Daily Check-in) và nhiệm vụ (Quests).
  - `search`: Tìm kiếm bộ từ vựng và người dùng.
  - `setting`: Cài đặt cá nhân hóa của người dùng.
  - `shop`: Cửa hàng vật phẩm, mua và trang bị vật phẩm.
  - `user`: Quản lý người dùng, kết bạn, theo dõi và thống kê học tập hàng ngày.
  - `word` & `wordset`: Quản lý từ vựng, tài nguyên từ, bộ từ, đánh giá và chế độ học.
- **Các package nền tảng**: `common`, `config`, `converter`, `exception`, `observer`, `security`, `util`, `websocket`, `code`.

Mỗi module tính năng thường bao gồm đầy đủ `controller`, `service`, `repository`, `entity`/`model`, `dto` và `mapper` (MapStruct).

## ✨ Tính năng chính

- **Xác thực & Phân quyền (RBAC)**:
  - Spring Security với **JWT** (`nimbus-jose-jwt`), hỗ trợ Access Token & Refresh Token.
  - Đăng nhập qua **Google OAuth2**.
  - Phân quyền theo vai trò cho người dùng và quản trị viên (`/admin`).
- **Học từ vựng & Lộ trình thích ứng**:
  - Quản lý `WordSet`, `Word`, `Collection`, đánh giá sao và thống kê bộ từ.
  - **Adaptive Learning**: Tạo lộ trình học thích ứng dựa trên tiến độ và khả năng ghi nhớ.
- **Gamification & Động lực học tập**:
  - **Daily Check-in & Quests**: Điểm danh hàng ngày, hoàn thành nhiệm vụ nhận thưởng.
  - **Leaderboard**: Giải đấu tuần (Weekly League), tính điểm xếp hạng và trao thưởng.
  - **Shop & Crystal**: Mua, trang bị vật phẩm trong cửa hàng bằng Crystal; nạp Crystal qua **VNPay**.
  - **Streak & Daily Stats**: Theo dõi chuỗi ngày học, huy hiệu và thống kê chi tiết mỗi ngày.
- **Tích hợp AI**:
  - Hỗ trợ **Gemini AI**, **Groq AI** và **Cloudflare Workers AI** với cơ chế hàng đợi (`AiQueueController`).
- **Cộng đồng & Thời gian thực**:
  - **BunSnap**: Đăng và tương tác ảnh khoảnh khắc học tập.
  - **Chat & Notification**: Giao tiếp thời gian thực qua **WebSocket** (STOMP).
  - Kết bạn, theo dõi (`Follow`, `Friendship`) và bài viết cộng đồng (`Post`).
- **Lưu trữ Media**:
  - Tích hợp **Cloudflare R2** (qua AWS SDK S3 v2) và **Cloudinary**, hỗ trợ xử lý ảnh WebP/JPEG.
- **Tìm kiếm & Lọc dữ liệu**:
  - Hỗ trợ lọc động với `spring-filter` và các API tìm kiếm chuyên biệt.

## 🛠️ Công nghệ sử dụng

- **Core**: Java 21, Spring Boot 3.4.3, Maven
- **Bảo mật**: Spring Security, OAuth2 Client & Resource Server, Nimbus JOSE JWT
- **Cơ sở dữ liệu & Cache**:
  - MySQL (Spring Data JPA / Hibernate)
  - MongoDB (Spring Data MongoDB)
  - Redis (Spring Data Redis)
- **API & Realtime**: Spring Web, WebSocket, Spring Validation, Spring Actuator, Thymeleaf
- **Mapping & Utilities**: MapStruct 1.5.5, Lombok, Spring Filter 3.1.7, `dotenv-java`
- **Lưu trữ & Media**: Cloudflare R2 (AWS SDK S3), Cloudinary, WebP ImageIO, TwelveMonkeys JPEG
- **Email**: Spring Boot Starter Mail (SMTP)
- **Thanh toán**: VNPay Sandbox (v2.1.0)

## 🚀 Bắt đầu

### Yêu cầu hệ thống

- **JDK 21**
- **Maven 3.9+** (hoặc dùng `./mvnw` có sẵn)
- **MySQL Server**
- **MongoDB Server**
- **Redis Server**
- Tài khoản dịch vụ ngoài (tùy tính năng sử dụng): Google OAuth2, SMTP, Cloudflare R2 / Cloudinary, Gemini / Groq / Cloudflare AI, VNPay Sandbox.

### Cài đặt và Chạy dự án

1. **Clone repository:**

   ```bash
   git clone <your-repository-url>
   cd Bunary-Backend
   ```

2. **Tạo file `.env` ở thư mục gốc của `Bunary-Backend`:**

   ```properties
   # MySQL
   MYSQL_URL=jdbc:mysql://localhost:3306/bunary_db
   MYSQL_USERNAME=root
   MYSQL_PASSWORD=your_password

   # MongoDB
   MONGO_URI=mongodb://localhost:27017/bunary_mongo
   MONGO_DATABASE=bunary_mongo

   # Redis
   REDIS_HOST=localhost
   REDIS_PORT=6379

   # JWT
   JWT_SECRET=your_super_secret_key_for_jwt
   JWT_ACCESS_VALIDITY=3600000
   JWT_REFRESH_VALIDITY=604800000

   # Google OAuth2
   GOOGLE_CLIENT_ID=your_google_client_id
   GOOGLE_CLIENT_SECRET=your_google_client_secret
   GOOGLE_REDIRECT_URI=http://localhost:8080/login/oauth2/code/google
   GOOGLE_TOKEN_URI=https://oauth2.googleapis.com/token
   GOOGLE_USER_INFO_URI=https://www.googleapis.com/oauth2/v3/userinfo
   GOOGLE_USER_NAME_ATTRIBUTE=sub

   # Mail (SMTP)
   MAIL_HOST=smtp.gmail.com
   MAIL_PORT=587
   MAIL_USERNAME=your_email@gmail.com
   MAIL_PASSWORD=your_app_password

   # Frontend URL
   FRONTEND_URL=http://localhost:3000

   # Cloudflare R2 / Cloudinary
   R2_ENDPOINT=https://<account_id>.r2.cloudflarestorage.com
   R2_ACCESS_KEY=your_r2_access_key
   R2_SECRET_KEY=your_r2_secret_key
   R2_BUCKET=bunary
   R2_PUBLIC_URL=https://your-public-r2-domain
   CLOUDINARY_CLOUD_NAME=your_cloud_name
   CLOUDINARY_API_KEY=your_api_key
   CLOUDINARY_API_SECRET=your_api_secret

   # AI Providers
   GEMINI_API_KEY=your_gemini_api_key
   GROQ_API_KEY=your_groq_api_key
   CLOUDFLARE_ACCOUNT_ID=your_cloudflare_account_id
   CLOUDFLARE_API_TOKEN=your_cloudflare_api_token

   # VNPay Sandbox
   VNPAY_TMN_CODE=your_tmn_code
   VNPAY_HASH_SECRET=your_hash_secret
   VNPAY_PAY_URL=https://sandbox.vnpayment.vn/paymentv2/vpcpay.html
   VNPAY_RETURN_URL=http://localhost:8080/api/v1/payment/vnpay-return
   VNPAY_FRONTEND_RETURN_URL=http://localhost:3000/payment/result
   ```

3. **Build và chạy ứng dụng với Maven Wrapper:**

   ```bash
   ./mvnw clean install
   ./mvnw spring-boot:run
   ```

   Hoặc khởi chạy bằng Docker:

   ```bash
   docker-compose up --build
   ```

   Ứng dụng mặc định chạy tại `http://localhost:8080`.
