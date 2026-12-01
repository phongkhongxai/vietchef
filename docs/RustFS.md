# RustFS cho VietChef

Compose local chạy RustFS 1.0.6 với volume `rustfs-local-data`. Spring dùng MinIO Java SDK để gọi S3 và giữ bucket mặc định `vietchefs-media`. Cổng S3 `9000` và console `9001` chỉ mở cho máy chạy Docker. App và web tải ảnh qua API VietChef.

## Chạy local trên Windows

Từ thư mục chứa `docker-compose.local.yml`, tạo `.env` từ `.env.example` theo [hướng dẫn backend](../README.md). Đặt `RUSTFS_ACCESS_KEY` và `RUSTFS_SECRET_KEY` cho môi trường local. Compose và Spring dùng chung cặp khóa này.

```powershell
docker compose -f docker-compose.local.yml up -d --wait
Invoke-RestMethod http://localhost:9000/health/ready
```

Mở `http://localhost:9001` để xem bucket. Docker Compose và Spring đọc `.env` trong thư mục backend. Ghi khóa theo dạng `KEY=value`. Trong IntelliJ, đặt **Working directory** vào thư mục có `pom.xml`. Khi chạy từ PowerShell, dùng `./mvnw.cmd spring-boot:run` trong thư mục đó.

SDK mặc định dùng `http://localhost:9000` khi Spring chạy trên máy host. Có thể đặt `RUSTFS_ENDPOINT` và `RUSTFS_BUCKET` khi cần. Compose đầy đủ dùng `http://rustfs:9000` trong mạng nội bộ Docker.

`GET /api/v1/media/download/{objectName}` trả ảnh qua backend. Đặt `MEDIA_PUBLIC_ORIGIN` khi cần URL tuyệt đối. Mặc định dùng URL tương đối với API. Presigned URL dùng địa chỉ của S3 endpoint trong cấu hình JVM. Client ngoài máy host dùng API download để tải ảnh.

Ảnh món, menu, avatar và review thuộc danh mục công khai. Ảnh hoàn thành buổi nấu dành cho khách và chef của booking hoặc admin. Khi upload với `folder=chat`, truyền thêm `recipient` là username người nhận. Ảnh chat dành cho hai người tham gia và admin. Upload `folder=media` thuộc tài khoản upload. Danh sách object dành cho admin.

## Khi có dữ liệu MinIO cần chuyển

1. Kiểm kê nguồn MinIO còn đọc được hoặc bản sao lưu. Ghi lại bucket, key, số lượng object, kích thước và các URL đang được tham chiếu từ MySQL hoặc MongoDB.
2. Khởi động RustFS với volume mới. Dùng sao chép qua S3 và giữ nguyên bucket/key. Nếu nguồn đang hoạt động, tạm dừng ghi media ở nguồn trước lần đồng bộ cuối để tránh bỏ sót object.
3. Đối chiếu key và dung lượng, kiểm tra ảnh mẫu bằng tài khoản đúng quyền, và chạy lại kiểm thử upload/download sau khi khởi động lại RustFS. Backend nhận diện key từ đường dẫn storage cũ của ảnh booking và chat. Hai frontend local cũng nhận URL MinIO cũ trên cổng `9000`. Nếu dữ liệu cũ dùng host khác, kiểm kê URL và cấu hình chuyển hướng hoặc cập nhật nguồn URL trước khi cắt chuyển.
4. Chuyển Compose triển khai trong một đợt riêng sau khi staging đạt. Ra bản app/web hỗ trợ tải ảnh có xác thực và chuyển URL media trước khi đổi endpoint production. Rà lại network và endpoint Redis, MongoDB, Kafka của Spring chạy trong container. Giữ bản sao nguồn để khôi phục nếu đối chiếu sai. Nếu đã ghi object mới ở RustFS, lập danh sách các object đó trước khi quay lại nguồn cũ.

Tham khảo [cài RustFS bằng Docker](https://docs.rustfs.com/en/installation/container/docker) và [di chuyển dữ liệu từ MinIO sang RustFS](https://docs.rustfs.com/en/administration/data/bucket/on-demand-migration).
