# Chạy chatbot FAQ VietChef

Chatbot cần một project Gemini Developer API, Redis đang hoạt động và tài khoản VietChef vai trò customer hoặc chef chưa bị khóa hoặc xóa. Hai model là `gemini-embedding-2` và `gemini-3.5-flash-lite`. Chỉ đưa nội dung công khai vào kho FAQ khi dùng Free Tier. [Điều khoản Gemini Free Tier](https://aistudio.google.com/docs/terms#unpaid-services)

## Tạo và nạp chỉ mục

1. Thêm `GEMINI_API_KEY` vào biến môi trường của terminal build và tiến trình Spring. Đặt `CHATBOT_INDEX_PATH` giống nhau ở cả hai môi trường nếu đổi đường dẫn mặc định `data/chatbot-index.json`. Đường dẫn tương đối tính từ thư mục làm việc của từng tiến trình. Nếu IntelliJ chạy từ thư mục khác terminal build, dùng đường dẫn tuyệt đối. Chuẩn bị thư mục ghi được cho tác vụ tạo chỉ mục và đọc được cho tiến trình Spring.
2. Từ thư mục backend chạy các lệnh bên dưới. Lệnh `--reindex-chatbot` đọc FAQ trong JAR, gọi embedding cho từng mục rồi ghi và thay thế chỉ mục trong một thao tác. Chỉ mục của bản trước tiếp tục nằm trên đĩa nếu tạo chỉ mục mới thất bại.

   ```powershell
   .\mvnw.cmd -DskipTests clean package
   java -jar .\target\vietchefs-0.0.1-SNAPSHOT.jar --reindex-chatbot
   ```

3. Đặt `CHATBOT_ENABLED=true` cho backend sau khi đã chuẩn bị chỉ mục. Khởi động backend từ thư mục cấu hình đã chọn và dùng bản app gửi JSON. Backend kiểm tra trạng thái tài khoản trong cơ sở dữ liệu ở mỗi yêu cầu.
4. Thử một câu có trong gợi ý và một câu ngoài kho. Câu ngoài kho hiển thị lời từ chối và nút **Liên hệ hỗ trợ**. Để dừng tính năng, đặt `CHATBOT_ENABLED=false` và khởi động lại backend.

## Thay đổi FAQ và quota

Sửa `src/main/resources/docs/chatbot-faq.json` theo quy trình review. Câu hỏi chính và biến thể phải duy nhất trong từng ngôn ngữ. Giữ ID khi sửa câu chữ, xác minh câu trả lời về tiền và lịch với code đang phát hành rồi tạo lại chỉ mục từ cùng bản JAR sẽ triển khai. Khi bản FAQ hoặc model embedding thay đổi, chỉ mục cũ bị từ chối.

Mỗi tài khoản có 5 yêu cầu/phút. Mặc định cả project có 30 câu hỏi được phép gọi Gemini mỗi ngày theo giờ Pacific, tương đương tối đa 30 lượt embedding câu hỏi và 30 lượt chọn FAQ. Có thể hạ `CHATBOT_DAILY_LIMIT` về 1–30 theo quota thực tế. Tác vụ tạo chỉ mục dùng thêm một lượt embedding cho mỗi mục FAQ. Các tiến trình của cùng project cần dùng chung Redis để chia sẻ hạn mức.

Theo dõi mã kết quả trong log `chatbot`. `403` cho biết tài khoản hoặc vai trò thiếu quyền truy cập, `429` cho biết đã tới giới hạn và `503` cho biết tính năng, chỉ mục, Redis hoặc Gemini chưa sẵn sàng. Endpoint nhận câu hỏi trong JSON và kết quả do backend lấy từ kho FAQ. Khi cấu hình ghi log hoặc proxy, để nội dung body và header xác thực ở ngoài log.
