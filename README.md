# VietChef Backend

Spring Boot cần JDK 17 trở lên và MySQL, MongoDB, Redis, Kafka, RustFS. Dùng Docker Compose 2.20 trở lên cho cấu hình gồm cả backend. Maven Wrapper đã có trong repo.

## Chuẩn bị cấu hình

Các lệnh dưới đây chạy trong thư mục có `pom.xml`. Với môi trường đã sử dụng, giữ file `.env` hiện có rồi bổ sung các biến còn thiếu từ mẫu.

```powershell
Copy-Item .env.example .env
New-Item -ItemType Directory -Force secrets
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out secrets/jwt-private.pem
openssl pkey -in secrets/jwt-private.pem -pubout -out secrets/jwt-public.pem
```

Chỉ chạy lệnh chép và tạo khóa khi thiết lập mới. Nếu PowerShell chưa có OpenSSL, có thể chạy hai lệnh OpenSSL trong Git Bash. Khi chạy Compose trên Linux, cấp quyền đọc các file được mount cho UID `10001` của container và bảo vệ private key khỏi các tài khoản khác.

Thay mật khẩu mẫu cho MySQL, MongoDB và RustFS. Dùng giá trị ngẫu nhiên dạng chữ và số nếu cho cả Spring và Compose đọc chung `.env`. Mật khẩu Mongo được đưa vào URI nên ký tự đặc biệt cần được mã hóa phù hợp.

`src/main/resources/application.properties` chứa cấu hình chung. Spring đọc `.env` và tùy chọn đọc `config/application-private.properties` khi chạy từ IDE hoặc JAR. Dùng `application-example.properties` làm mẫu nếu cần override thuộc tính Spring. Profile `local` cũng đọc `config/application-private-local.properties` nếu có. Compose truyền cấu hình từ `.env` và mount `secrets/` khi chạy container.

## Chạy local

Chọn một trong hai cách chạy để tránh trùng cổng.

- **Hạ tầng qua Compose, backend qua IntelliJ hoặc Maven.** Chạy `docker compose -f docker-compose.local.yml up -d --wait`. Đặt **Working directory** của IntelliJ vào thư mục có `pom.xml`, hoặc chạy `./mvnw.cmd spring-boot:run` trong PowerShell.
- **Toàn bộ qua Compose.** Chạy `docker compose up -d --build` rồi xem `docker compose logs -f backend`. Backend kết nối dịch vụ qua mạng Compose.

Mở [Swagger UI local](http://localhost:8080/swagger-ui/index.html) hoặc kiểm tra `GET /v3/api-docs`. MySQL dùng cổng host `3307`, MongoDB `27018`, Redis `6379`, Kafka `9094`, RustFS API và console `9000` và `9001`. Các cổng Compose mặc định chỉ bind vào loopback. Muốn điện thoại cùng Wi-Fi gọi backend trong Docker, có thể đặt `BACKEND_BIND_IP` bằng IP LAN của máy rồi trỏ app đến IP và cổng backend. App và web tải ảnh qua API backend. Xem [cấu hình RustFS](docs/RustFS.md).

MySQL và MongoDB dùng biến khởi tạo tài khoản khi volume còn trống. Nếu giữ volume cũ, dùng thông tin đăng nhập đã cấp hoặc tạo user ứng dụng trong cơ sở dữ liệu hiện có. Compose có thể tạo lại container khi đổi cấu hình. Chọn project Compose mới nếu muốn thử bộ dữ liệu mới song song, và đổi các cổng host để tránh xung đột.

## Bật chức năng cần cấu hình riêng

| Chức năng | Cấu hình |
| --- | --- |
| Admin đầu tiên | Bật `APP_BOOTSTRAP_ADMIN_ENABLED` và đặt username, email, mật khẩu từ 12 ký tự. Tắt cờ và bỏ mật khẩu khỏi cấu hình sau khi tạo. Backend giữ tài khoản đã có. |
| Đăng ký và đặt lại mật khẩu | `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD` và cài đặt TLS của nhà cung cấp. |
| Vị trí và tuyến đường | `GEOAPIFY_API_KEY`. |
| Google login trên app | `GOOGLE_WEB_CLIENT_ID`, `GOOGLE_WEB_CLIENT_SECRET`, `GOOGLE_WEB_CALLBACK_URI`. Đăng ký đúng URI HTTPS có đuôi `/no-auth/google/callback` với Google. |
| Ví PayPal sandbox | `PAYPAL_CLIENT_ID`, `PAYPAL_CLIENT_SECRET`, `PAYPAL_MODE=sandbox`, `PAYPAL_CALLBACK_ORIGIN` trỏ tới backend mà trình duyệt thanh toán truy cập được. |
| Firebase push | Đặt service account trong `secrets/` và cấu hình `FIREBASE_CREDENTIALS_LOCATION` theo đường dẫn host hoặc container. Lịch sử thông báo trong app vẫn hoạt động khi bỏ trống biến này. |
| Chatbot | `GEMINI_API_KEY`, `CHATBOT_ENABLED`, chỉ mục FAQ đã tạo. Xem [hướng dẫn chatbot](docs/Chatbot.md). |
| Trung tâm hỗ trợ | Tùy chọn `APP_SUPPORT_USERNAME` để chỉ định tài khoản admin đang hoạt động. |

## Phát hành mã nguồn

- Chỉ đưa cấu hình mẫu và mã nguồn đã rà vào bản public. Giữ `.env`, `config/application-private*.properties`, `secrets/`, SQL dump, upload và dữ liệu local ngoài Git.
- Nếu lịch sử đã chứa khóa riêng, JSON Firebase hoặc cấu hình thật, thu hồi hoặc thay khóa trước khi công bố. Có thể mở repo public mới từ mã nguồn đã rà. Nếu cần giữ lịch sử cũ, làm sạch và quét toàn bộ refs trước khi đổi quyền truy cập. [Hướng dẫn xử lý dữ liệu nhạy cảm trên GitHub](https://docs.github.com/en/authentication/keeping-your-account-and-data-secure/removing-sensitive-data-from-a-repository)
- Workflow GitHub chạy unit test và đóng gói JAR. Cấu hình Compose ở đây dành cho môi trường phát triển và demo trên máy cá nhân. Triển khai trên Internet cần cấu hình riêng cho TLS, secret, quyền truy cập và sao lưu.
